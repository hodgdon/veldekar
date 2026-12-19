#!/usr/bin/env python3
"""Generate faded-grayscale map overlays with pink markers highlighting GIMP cleanup issues."""

from __future__ import annotations

import argparse
import json
import os
import shutil
import subprocess
import sys
from collections import deque
from pathlib import Path

import cv2
import numpy as np

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

import generate_vector_map as gvm  # noqa: E402

NEIGHBOR_KERNEL = np.array([[1, 1, 1], [1, 0, 1], [1, 1, 1]], dtype=np.uint8)
ACTIVE_INK_BGR = (145, 85, 20)
PINK_FILL_BGR = (170, 40, 255)
PINK_RING_BGR = (140, 10, 255)
HOT_MAGENTA_BGR = (180, 0, 255)


def extract_alpha_mask(img_path: str, alpha_threshold: int = 1) -> np.ndarray | None:
    img = cv2.imread(img_path, cv2.IMREAD_UNCHANGED)
    if img is None:
        return None
    if img.ndim == 3 and img.shape[2] == 4:
        _, mask = cv2.threshold(img[:, :, 3], alpha_threshold, 255, cv2.THRESH_BINARY)
        return mask
    gray = cv2.cvtColor(img, cv2.COLOR_BGR2GRAY)
    _, mask = cv2.threshold(gray, 240, 255, cv2.THRESH_BINARY)
    return cv2.bitwise_not(mask)


def load_settlements(geojson_path: str) -> tuple[list[tuple[str, float, float]], list[tuple[str, float, float]]]:
    with open(geojson_path, encoding="utf-8") as f:
        gj = json.load(f)
    capitals: list[tuple[str, float, float]] = []
    cities: list[tuple[str, float, float]] = []
    for feat in gj.get("features", []):
        props = feat.get("properties", {})
        cat = props.get("category")
        geom = feat.get("geometry", {})
        if geom.get("type") != "Point":
            continue
        coords = geom.get("coordinates", [])
        if len(coords) < 2:
            continue
        name = props.get("name") or props.get("text") or feat.get("id", "")
        entry = (name, float(coords[0]), float(coords[1]))
        if cat == "capital":
            capitals.append(entry)
            cities.append(entry)
        elif cat in ("city", "free_city"):
            cities.append(entry)
    return capitals, cities


def make_faded_base(base_img_path: str) -> np.ndarray:
    base = cv2.imread(base_img_path, cv2.IMREAD_UNCHANGED)
    if base is None:
        raise FileNotFoundError(f"Could not read base layer: {base_img_path}")
    if base.ndim == 3 and base.shape[2] == 4:
        base = base[:, :, :3]
    gray = cv2.cvtColor(base, cv2.COLOR_BGR2GRAY)
    faded = (gray.astype(np.float32) * 0.42 + 255.0 * 0.58).astype(np.uint8)
    return cv2.cvtColor(faded, cv2.COLOR_GRAY2BGR)


def cluster_issues(issue_boxes: list[tuple[float, float, float, str]], merge_dist: float = 55.0) -> list[list]:
    clusters: list[list] = []
    for cx, cy, r, kind in issue_boxes:
        merged = False
        for cl in clusters:
            dist = float(np.hypot(cx - cl[0], cy - cl[1]))
            if dist <= max(merge_dist, r + cl[2] + 20.0):
                cl[0] = (cl[0] + cx) / 2.0
                cl[1] = (cl[1] + cy) / 2.0
                cl[2] = min(max(cl[2], r) + dist / 2.0, 120.0)
                cl[3].add(kind)
                merged = True
                break
        if not merged:
            clusters.append([cx, cy, r, {kind}])
    return clusters


def render_issue_overlay(
    faded_base: np.ndarray,
    active_mask: np.ndarray,
    issue_px: np.ndarray,
    issue_boxes: list[tuple[float, float, float, str]],
    out_path: str,
) -> int:
    canvas = faded_base.copy()
    canvas[active_mask > 0] = ACTIVE_INK_BGR

    clusters = cluster_issues(issue_boxes)
    if clusters:
        overlay = canvas.copy()
        for cx, cy, r, _ in clusters:
            rad = int(round(max(48.0, r + 28.0)))
            cv2.circle(overlay, (int(round(cx)), int(round(cy))), rad, PINK_FILL_BGR, -1, lineType=cv2.LINE_AA)
        canvas = cv2.addWeighted(overlay, 0.30, canvas, 0.70, 0)
        canvas[issue_px > 0] = HOT_MAGENTA_BGR
        for cx, cy, r, _ in clusters:
            rad = int(round(max(48.0, r + 28.0)))
            cv2.circle(canvas, (int(round(cx)), int(round(cy))), rad, PINK_RING_BGR, 7, lineType=cv2.LINE_AA)

    cv2.imwrite(out_path, canvas)
    return len(clusters)


def skeleton_endpoints(skeleton: np.ndarray) -> tuple[np.ndarray, list[tuple[int, int]]]:
    neighbors = cv2.filter2D((skeleton > 0).astype(np.uint8), -1, NEIGHBOR_KERNEL)
    ey, ex = np.where((skeleton > 0) & (neighbors == 1))
    return neighbors, list(zip(ex.tolist(), ey.tolist()))


def detect_land_issues(
    raw_land_mask: np.ndarray,
    filled_land_outer: np.ndarray,
    min_speckle: int = 25,
) -> tuple[np.ndarray, list[tuple[float, float, float, str]]]:
    issue_px = np.zeros_like(raw_land_mask)
    issue_boxes: list[tuple[float, float, float, str]] = []

    # 1. Tiny offshore speckles (< 40px, >= min_speckle) outside filled_land_outer
    offshore = cv2.bitwise_and(raw_land_mask, cv2.bitwise_not(filled_land_outer))
    num_off, lbl_off, st_off, _ = cv2.connectedComponentsWithStats(offshore, connectivity=8)
    for i in range(1, num_off):
        area = int(st_off[i, cv2.CC_STAT_AREA])
        if min_speckle <= area < 40:
            x0, y0, w, h = st_off[i, 0], st_off[i, 1], st_off[i, 2], st_off[i, 3]
            issue_boxes.append((x0 + w / 2.0, y0 + h / 2.0, max(w, h) / 2.0, "offshore-speckle"))
            sub = lbl_off[y0:y0 + h, x0:x0 + w] == i
            issue_px[y0:y0 + h, x0:x0 + w][sub] = 255

    # 2. Disconnected interior marks strictly inside eroded land whose full component
    # does not touch the outer coastline band (avoids flagging deep narrow bays).
    k19 = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (19, 19))
    k7 = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7))
    deep_in = cv2.erode(filled_land_outer, k19)
    inner_band = cv2.erode(filled_land_outer, k7)
    coast_ring = cv2.bitwise_and(raw_land_mask, cv2.bitwise_not(inner_band))

    num_all, lbl_all, st_all, _ = cv2.connectedComponentsWithStats(raw_land_mask, connectivity=8)
    touching_labels = set(np.unique(lbl_all[coast_ring > 0]).tolist())
    touching_labels.discard(0)

    deep_labels = set(np.unique(lbl_all[deep_in > 0]).tolist())
    deep_labels.discard(0)
    for lbl in sorted(deep_labels - touching_labels):
        if int(st_all[lbl, cv2.CC_STAT_AREA]) < min_speckle:
            continue
        x0, y0, w, h = st_all[lbl, 0], st_all[lbl, 1], st_all[lbl, 2], st_all[lbl, 3]
        issue_boxes.append((x0 + w / 2.0, y0 + h / 2.0, max(w, h) / 2.0, "interior-mark"))
        sub = lbl_all[y0:y0 + h, x0:x0 + w] == lbl
        issue_px[y0:y0 + h, x0:x0 + w][sub] = 255

    return issue_px, issue_boxes


def horizontal_run_extends_east(mask: np.ndarray, x_start: int, y_mid: int, x_limit: int) -> bool:
    """Returns True if a connected stroke continues eastward past x_limit."""
    h, w = mask.shape
    end_x = min(w, x_limit + 12)
    if end_x <= x_start:
        return False
    cur_y = y_mid
    gap = 0
    for x in range(x_start, end_x):
        y_lo = max(0, cur_y - 6)
        y_hi = min(h, cur_y + 7)
        ys = np.where(mask[y_lo:y_hi, x] > 0)[0]
        if len(ys) > 0:
            cur_y = y_lo + int(np.median(ys))
            gap = 0
            if x >= x_limit:
                return True
        else:
            gap += 1
            if gap > 3:
                return False
    return False


def detect_water_issues(
    water_mask: np.ndarray,
    filled_land_mask: np.ndarray,
    filled_land_outer: np.ndarray,
    raw_lakes: np.ndarray,
    filled_lakes_mask: np.ndarray,
    capitals: list[tuple[str, float, float]],
    min_speckle: int = 50,
) -> tuple[np.ndarray, list[tuple[float, float, float, str]]]:
    issue_px = np.zeros_like(water_mask)
    issue_boxes: list[tuple[float, float, float, str]] = []

    # 1. Small disconnected components (< 250px, >= min_speckle)
    num_w, lbl_w, st_w, _ = cv2.connectedComponentsWithStats(water_mask, connectivity=8)
    for i in range(1, num_w):
        area = int(st_w[i, cv2.CC_STAT_AREA])
        if min_speckle <= area < 250:
            x0, y0, w, h = st_w[i, 0], st_w[i, 1], st_w[i, 2], st_w[i, 3]
            issue_boxes.append((x0 + w / 2.0, y0 + h / 2.0, max(w, h) / 2.0, "speckle"))
            sub = lbl_w[y0:y0 + h, x0:x0 + w] == i
            issue_px[y0:y0 + h, x0:x0 + w][sub] = 255

    # 2. Open coastal-shelf contour gaps
    in_ocean = cv2.bitwise_and(water_mask, cv2.bitwise_not(filled_land_outer))
    combined_shelf = cv2.bitwise_or(filled_land_outer, in_ocean)
    fs_bridged = gvm.fill_continent_outlines(combined_shelf, max_gap=95)
    h, w = combined_shelf.shape
    ff_ms = np.zeros((h + 2, w + 2), dtype=np.uint8)
    ffs = cv2.bitwise_not(combined_shelf)
    cv2.floodFill(ffs, ff_ms, (0, 0), 128, flags=4)
    fs_0 = (ffs != 128).astype(np.uint8) * 255
    leaked_shelf = ((fs_bridged > 0) & (fs_0 == 0)).astype(np.uint8) * 255
    num_ls, lbl_ls, st_ls, _ = cv2.connectedComponentsWithStats(leaked_shelf, connectivity=8)
    big_ls = np.zeros_like(leaked_shelf)
    for i in range(1, num_ls):
        if st_ls[i, cv2.CC_STAT_AREA] >= 300:
            big_ls[lbl_ls == i] = 255
    if np.any(big_ls > 0):
        k7 = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7))
        shelf_post = gvm.bridge_open_coastline_tips(cv2.dilate(combined_shelf, k7), max_gap=95)
        true_ext = (fs_bridged == 0).astype(np.uint8) * 255
        k5 = np.ones((5, 5), dtype=np.uint8)
        gaps = (
            (shelf_post > 0)
            & (combined_shelf == 0)
            & (cv2.dilate(big_ls, k5) > 0)
            & (cv2.dilate(true_ext, k5) > 0)
        ).astype(np.uint8) * 255
        num_g, lbl_g, st_g, _ = cv2.connectedComponentsWithStats(gaps, connectivity=8)
        for i in range(1, num_g):
            gx, gy, gw, gh = st_g[i, 0], st_g[i, 1], st_g[i, 2], st_g[i, 3]
            issue_boxes.append((gx + gw / 2.0, gy + gh / 2.0, max(gw, gh) / 2.0, "shelf-gap"))
            sub = lbl_g[gy:gy + gh, gx:gx + gw] == i
            issue_px[gy:gy + gh, gx:gx + gw][sub] = 255

    # 3. Disconnected river mouths (6..40px from ocean or lake)
    k3 = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (3, 3))
    lake_cutout = cv2.bitwise_or(filled_lakes_mask, cv2.dilate(raw_lakes, k3))
    rivers = cv2.bitwise_and(water_mask, filled_land_mask)
    rivers = cv2.bitwise_and(rivers, cv2.bitwise_not(lake_cutout))
    rivers_50 = gvm.remove_small_artifacts(rivers, min_area=50)
    thin_rv = gvm.zhang_suen_thinning(rivers_50)
    _, endpoints = skeleton_endpoints(thin_rv)
    dist_sink = cv2.distanceTransform(((filled_land_mask > 0) & (lake_cutout == 0)).astype(np.uint8), cv2.DIST_L2, 5)
    for x, y in endpoints:
        ds = float(dist_sink[y, x])
        if 6.0 <= ds <= 40.0:
            issue_boxes.append((float(x), float(y), ds / 2.0, "river-mouth"))
            cv2.circle(issue_px, (x, y), 4, 255, -1)

    # 4. Capital label underline bleeds (finite horizontal runs inside capital label box).
    # Skip runs belonging to major (>= 5000px) offshore coastal-shelf contours (e.g. Adom/Joral capes).
    num_oc, lbl_oc, st_oc, _ = cv2.connectedComponentsWithStats(in_ocean, connectivity=8)
    major_shelf = np.zeros_like(in_ocean)
    for i in range(1, num_oc):
        if st_oc[i, cv2.CC_STAT_AREA] >= 5000:
            major_shelf[lbl_oc == i] = 255

    v_close = cv2.morphologyEx(water_mask, cv2.MORPH_CLOSE, cv2.getStructuringElement(cv2.MORPH_RECT, (3, 3)))
    horiz = cv2.morphologyEx(v_close, cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_RECT, (45, 1)))
    num_u, _, st_u, _ = cv2.connectedComponentsWithStats(horiz, connectivity=8)
    for i in range(1, num_u):
        x0, y0, uw, uh = int(st_u[i, 0]), int(st_u[i, 1]), int(st_u[i, 2]), int(st_u[i, 3])
        x1, y1 = x0 + uw, y0 + uh
        ym = (y0 + y1) // 2
        if np.any(major_shelf[y0:y1, x0:x1] > 0) and not np.any(filled_land_outer[y0:y1, x0:x1] > 0):
            continue
        for _, cx, cy in capitals:
            # Does this horizontal run intersect the capital underline zone?
            bx0, bx1 = cx - 10.0, cx + 220.0
            by0, by1 = cy - 32.0, cy + 12.0
            if not (x1 >= bx0 and x0 <= bx1 and y1 >= by0 and y0 <= by1):
                continue
            # Finite underline check: skip real rivers that keep flowing east past cx + 240
            x_limit = int(round(cx + 240.0))
            if x1 > x_limit or horizontal_run_extends_east(water_mask, max(x0, int(cx)), ym, x_limit):
                continue
            issue_boxes.append((x0 + uw / 2.0, y0 + uh / 2.0, max(uw, uh) / 2.0, "underline-bleed"))
            py0, py1 = max(0, y0 - 2), min(h, y1 + 2)
            issue_px[py0:py1, x0:x1] = cv2.bitwise_or(issue_px[py0:py1, x0:x1], water_mask[py0:py1, x0:x1])
            break

    return issue_px, issue_boxes


def trace_short_junction_spur(
    skeleton: np.ndarray,
    neighbors: np.ndarray,
    start: tuple[int, int],
    max_steps: int = 24,
) -> list[tuple[int, int]] | None:
    h, w = skeleton.shape
    queue: deque[tuple[int, int, int]] = deque([(start[0], start[1], 0)])
    parent: dict[tuple[int, int], tuple[int, int] | None] = {start: None}
    while queue:
        x, y, depth = queue.popleft()
        if depth > 0 and neighbors[y, x] >= 3:
            path = []
            cur: tuple[int, int] | None = (x, y)
            while cur is not None:
                path.append(cur)
                cur = parent[cur]
            return path
        if depth >= max_steps:
            continue
        for dy in (-1, 0, 1):
            ny = y + dy
            if ny < 0 or ny >= h:
                continue
            for dx in (-1, 0, 1):
                if dx == 0 and dy == 0:
                    continue
                nx = x + dx
                if nx < 0 or nx >= w:
                    continue
                if skeleton[ny, nx] > 0 and (nx, ny) not in parent:
                    parent[(nx, ny)] = (x, y)
                    queue.append((nx, ny, depth + 1))
    return None


def detect_border_issues(
    borders_mask: np.ndarray,
    filled_land_mask: np.ndarray,
    cities: list[tuple[str, float, float]],
    min_speckle: int = 50,
    include_overhangs: bool = False,
) -> tuple[np.ndarray, list[tuple[float, float, float, str]]]:
    issue_px = np.zeros_like(borders_mask)
    issue_boxes: list[tuple[float, float, float, str]] = []

    # 1. Small disconnected components (< 300px, >= min_speckle)
    num_b, lbl_b, st_b, _ = cv2.connectedComponentsWithStats(borders_mask, connectivity=8)
    for i in range(1, num_b):
        area = int(st_b[i, cv2.CC_STAT_AREA])
        if min_speckle <= area < 300:
            x0, y0, w, h = st_b[i, 0], st_b[i, 1], st_b[i, 2], st_b[i, 3]
            issue_boxes.append((x0 + w / 2.0, y0 + h / 2.0, max(w, h) / 2.0, "speckle"))
            sub = lbl_b[y0:y0 + h, x0:x0 + w] == i
            issue_px[y0:y0 + h, x0:x0 + w][sub] = 255

    # 2. Ocean overhangs outside filled_land_mask (optional; auto-clipped by pipeline)
    if include_overhangs:
        overhang = cv2.bitwise_and(borders_mask, cv2.bitwise_not(filled_land_mask))
        num_o, lbl_o, st_o, _ = cv2.connectedComponentsWithStats(overhang, connectivity=8)
        for i in range(1, num_o):
            if st_o[i, cv2.CC_STAT_AREA] >= 5:
                x0, y0, w, h = st_o[i, 0], st_o[i, 1], st_o[i, 2], st_o[i, 3]
                issue_boxes.append((x0 + w / 2.0, y0 + h / 2.0, max(w, h) / 2.0, "ocean-overhang"))
                sub = lbl_o[y0:y0 + h, x0:x0 + w] == i
                issue_px[y0:y0 + h, x0:x0 + w][sub] = 255

    # 3. Broken border gaps (endpoint pairs within 55px where at least one endpoint is > 8px inland)
    borders_50 = gvm.remove_small_artifacts(borders_mask, min_area=50)
    thin_b = gvm.zhang_suen_thinning(borders_50)
    neighbors, endpoints = skeleton_endpoints(thin_b)
    dist_coast = cv2.distanceTransform((filled_land_mask > 0).astype(np.uint8), cv2.DIST_L2, 5)
    for i in range(len(endpoints)):
        x1, y1 = endpoints[i]
        for j in range(i + 1, len(endpoints)):
            x2, y2 = endpoints[j]
            if dist_coast[y1, x1] <= 8.0 and dist_coast[y2, x2] <= 8.0:
                continue
            d = float(np.hypot(x1 - x2, y1 - y2))
            if d <= 55.0:
                issue_boxes.append(((x1 + x2) / 2.0, (y1 + y2) / 2.0, d / 2.0, "border-gap"))
                cv2.line(issue_px, (x1, y1), (x2, y2), 255, 3)

    # 4. Short junction spurs (<= 24px) near city/capital icons (e.g. star crosshairs)
    for x, y in endpoints:
        if any(np.hypot(x - cx, y - cy) <= 35.0 for _, cx, cy in cities):
            spur = trace_short_junction_spur(thin_b, neighbors, (x, y), max_steps=24)
            if spur:
                sx_vals = [p[0] for p in spur]
                sy_vals = [p[1] for p in spur]
                issue_boxes.append((
                    (min(sx_vals) + max(sx_vals)) / 2.0,
                    (min(sy_vals) + max(sy_vals)) / 2.0,
                    max(max(sx_vals) - min(sx_vals), max(sy_vals) - min(sy_vals)) / 2.0,
                    "icon-spur",
                ))
                for px, py in spur:
                    cv2.circle(issue_px, (px, py), 2, 255, -1)

    return issue_px, issue_boxes


def detect_lake_issues(
    lakes_mask: np.ndarray,
    min_speckle: int = 50,
) -> tuple[np.ndarray, list[tuple[float, float, float, str]]]:
    issue_px = np.zeros_like(lakes_mask)
    issue_boxes: list[tuple[float, float, float, str]] = []
    num_l, lbl_l, st_l, _ = cv2.connectedComponentsWithStats(lakes_mask, connectivity=8)
    for i in range(1, num_l):
        area = int(st_l[i, cv2.CC_STAT_AREA])
        x0, y0, w, h = st_l[i, 0], st_l[i, 1], st_l[i, 2], st_l[i, 3]
        sub = lbl_l[y0:y0 + h, x0:x0 + w] == i
        if min_speckle <= area < 150:
            issue_boxes.append((x0 + w / 2.0, y0 + h / 2.0, max(w, h) / 2.0, "speckle"))
            issue_px[y0:y0 + h, x0:x0 + w][sub] = 255
        elif area >= 150:
            comp = np.pad(sub.astype(np.uint8) * 255, 2, mode="constant")
            filled = gvm.fill_lake_outlines(comp)
            if np.count_nonzero(filled) < area * 1.15:
                issue_boxes.append((x0 + w / 2.0, y0 + h / 2.0, max(w, h) / 2.0, "unclosed-lake"))
                issue_px[y0:y0 + h, x0:x0 + w][sub] = 255
    return issue_px, issue_boxes


def detect_simple_speckle_issues(
    mask: np.ndarray,
    min_area: int = 150,
    min_speckle: int = 50,
) -> tuple[np.ndarray, list[tuple[float, float, float, str]]]:
    issue_px = np.zeros_like(mask)
    issue_boxes: list[tuple[float, float, float, str]] = []
    num_c, lbl_c, st_c, _ = cv2.connectedComponentsWithStats(mask, connectivity=8)
    for i in range(1, num_c):
        area = int(st_c[i, cv2.CC_STAT_AREA])
        if min_speckle <= area < min_area:
            x0, y0, w, h = st_c[i, 0], st_c[i, 1], st_c[i, 2], st_c[i, 3]
            issue_boxes.append((x0 + w / 2.0, y0 + h / 2.0, max(w, h) / 2.0, "speckle"))
            sub = lbl_c[y0:y0 + h, x0:x0 + w] == i
            issue_px[y0:y0 + h, x0:x0 + w][sub] = 255
    return issue_px, issue_boxes


def detect_land_cover_issues(
    combined_cover: np.ndarray,
    filled_land_mask: np.ndarray,
    min_speckle: int = 50,
    include_overhangs: bool = False,
) -> tuple[np.ndarray, list[tuple[float, float, float, str]]]:
    issue_px, issue_boxes = detect_simple_speckle_issues(combined_cover, min_area=150, min_speckle=min_speckle)
    if include_overhangs:
        overhang = cv2.bitwise_and(combined_cover, cv2.bitwise_not(filled_land_mask))
        num_o, lbl_o, st_o, _ = cv2.connectedComponentsWithStats(overhang, connectivity=8)
        for i in range(1, num_o):
            if st_o[i, cv2.CC_STAT_AREA] >= 30:
                x0, y0, w, h = st_o[i, 0], st_o[i, 1], st_o[i, 2], st_o[i, 3]
                issue_boxes.append((x0 + w / 2.0, y0 + h / 2.0, max(w, h) / 2.0, "ocean-overhang"))
                sub = lbl_o[y0:y0 + h, x0:x0 + w] == i
                issue_px[y0:y0 + h, x0:x0 + w][sub] = 255
    return issue_px, issue_boxes


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--xcf", default="images/veldekar-layers.xcf", help="Path to source GIMP XCF file")
    parser.add_argument("--geojson", default="site/src/json/veldekar.geojson", help="Path to veldekar.geojson")
    parser.add_argument("--out-dir", default="build/gimp-cleanup", help="Output directory for issue PNGs")
    parser.add_argument(
        "--include-micro-dust",
        action="store_true",
        help="Include low-alpha (alpha > 1), sub-min_area dust, and auto-clipped ocean overhangs",
    )
    args = parser.parse_args()

    alpha_thresh = 1 if args.include_micro_dust else 96
    land_min_speckle = 1 if args.include_micro_dust else 25
    default_min_speckle = 1 if args.include_micro_dust else 50
    include_overhangs = bool(args.include_micro_dust)

    out_dir = Path(args.out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    temp_dir = Path("build/map-temp/gimp-issues")
    if temp_dir.exists():
        shutil.rmtree(temp_dir)
    temp_dir.mkdir(parents=True, exist_ok=True)

    try:
        print(f"Extracting layers from {args.xcf}...")
        id_res = subprocess.run(
            ["magick", "identify", "-format", "%l\n", args.xcf],
            capture_output=True,
            text=True,
            check=True,
        )
        layer_names = [line.strip() for line in id_res.stdout.splitlines() if line.strip()]
        subprocess.run(["magick", args.xcf, str(temp_dir / "layer_%d.png")], check=True)

        layer_paths: dict[str, str] = {
            name.lower(): str(temp_dir / f"layer_{i}.png")
            for i, name in enumerate(layer_names)
        }
        base_path = str(temp_dir / "layer_0.png")
        faded_base = make_faded_base(base_path)
        capitals, cities = load_settlements(args.geojson)

        def find_layer(keyword: str) -> str | None:
            for lname, lpath in layer_paths.items():
                if keyword in lname:
                    return lpath
            return None

        land_path = find_layer("land")
        water_path = find_layer("water")
        borders_path = find_layer("borders")
        lakes_path = find_layer("lakes")
        inner_sea_path = find_layer("inner_sea")
        brij_deep_path = find_layer("brij_deep")

        if not land_path:
            raise RuntimeError("Could not find 'land' layer in XCF")

        land_mask = extract_alpha_mask(land_path, alpha_threshold=alpha_thresh)
        raw_land = gvm.remove_small_artifacts(extract_alpha_mask(land_path, alpha_threshold=96), min_area=25)
        filled_land_mask, filled_land_outer = gvm.fill_centerline_outlines(raw_land, min_area=40)

        lakes_mask = extract_alpha_mask(lakes_path, alpha_threshold=alpha_thresh) if lakes_path else np.zeros_like(land_mask)
        raw_lakes = (
            gvm.remove_small_artifacts(extract_alpha_mask(lakes_path, alpha_threshold=96), min_area=50)
            if lakes_path
            else np.zeros_like(land_mask)
        )
        filled_lakes_mask, _ = gvm.fill_centerline_outlines(raw_lakes, min_area=60)

        summary: list[tuple[str, int]] = []

        # 1. land_extracted.png
        px, boxes = detect_land_issues(land_mask, filled_land_outer, min_speckle=land_min_speckle)
        out_file = str(out_dir / "land-extracted-issues.png")
        summary.append((out_file, render_issue_overlay(faded_base, land_mask, px, boxes, out_file)))

        # 2. water_extracted.png
        if water_path:
            water_mask = extract_alpha_mask(water_path, alpha_threshold=alpha_thresh)
            px, boxes = detect_water_issues(
                water_mask,
                filled_land_mask,
                filled_land_outer,
                raw_lakes,
                filled_lakes_mask,
                capitals,
                min_speckle=default_min_speckle,
            )
            out_file = str(out_dir / "water-extracted-issues.png")
            summary.append((out_file, render_issue_overlay(faded_base, water_mask, px, boxes, out_file)))

        # 3. borders_extracted.png
        if borders_path:
            borders_mask = extract_alpha_mask(borders_path, alpha_threshold=alpha_thresh)
            px, boxes = detect_border_issues(
                borders_mask,
                filled_land_mask,
                cities,
                min_speckle=default_min_speckle,
                include_overhangs=include_overhangs,
            )
            out_file = str(out_dir / "borders-extracted-issues.png")
            summary.append((out_file, render_issue_overlay(faded_base, borders_mask, px, boxes, out_file)))

        # 4. lakes
        if lakes_path:
            px, boxes = detect_lake_issues(lakes_mask, min_speckle=default_min_speckle)
            out_file = str(out_dir / "lakes-issues.png")
            summary.append((out_file, render_issue_overlay(faded_base, lakes_mask, px, boxes, out_file)))

        # 5. inner_sea + brij_deep
        deep_mask = np.zeros_like(land_mask)
        for dp in (inner_sea_path, brij_deep_path):
            if dp:
                dm = extract_alpha_mask(dp, alpha_threshold=alpha_thresh)
                if dm is not None:
                    deep_mask = cv2.bitwise_or(deep_mask, dm)
        if np.any(deep_mask > 0):
            px, boxes = detect_simple_speckle_issues(deep_mask, min_area=150, min_speckle=default_min_speckle)
            out_file = str(out_dir / "inner-sea-issues.png")
            summary.append((out_file, render_issue_overlay(faded_base, deep_mask, px, boxes, out_file)))

        # 6. Land cover (mountains, desert, marsh, forest)
        cover_mask = np.zeros_like(land_mask)
        cover_px = np.zeros_like(land_mask)
        cover_boxes: list[tuple[float, float, float, str]] = []
        for kw in ("mountains", "desert", "marsh", "forest"):
            cp = find_layer(kw)
            if not cp:
                continue
            cm = extract_alpha_mask(cp, alpha_threshold=alpha_thresh)
            if cm is None:
                continue
            cover_mask = cv2.bitwise_or(cover_mask, cm)
            l_px, l_boxes = detect_land_cover_issues(
                cm,
                filled_land_mask,
                min_speckle=default_min_speckle,
                include_overhangs=include_overhangs,
            )
            cover_px = cv2.bitwise_or(cover_px, l_px)
            cover_boxes.extend(l_boxes)
        if np.any(cover_mask > 0):
            out_file = str(out_dir / "land-cover-issues.png")
            summary.append((out_file, render_issue_overlay(faded_base, cover_mask, cover_px, cover_boxes, out_file)))

        print("\nGenerated GIMP cleanup guides:")
        print(f"{'Output File':46s}  {'Pink Markers':>12s}")
        print("-" * 60)
        for path_str, count in summary:
            print(f"{path_str:46s}  {count:12d}")
    finally:
        if temp_dir.exists():
            shutil.rmtree(temp_dir)

    return 0


if __name__ == "__main__":
    sys.exit(main())
