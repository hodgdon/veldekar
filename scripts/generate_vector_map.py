import datetime
import json
import math
import os
import re
import subprocess
import xml.etree.ElementTree as ET

import cv2
import numpy as np


def slugify(text):
    slug = re.sub(r"[^a-z0-9]+", "-", text.lower()).strip("-")
    return slug or "unnamed"


def remove_small_artifacts(mask, min_area=50):
    """
    Finds all connected components in the mask and removes those
    with an area smaller than min_area pixels.
    """
    num_labels, labels, stats, _ = cv2.connectedComponentsWithStats(mask, connectivity=8)
    new_mask = np.zeros_like(mask)
    for i in range(1, num_labels):
        if stats[i, cv2.CC_STAT_AREA] >= min_area:
            new_mask[labels == i] = 255
    return new_mask


def bridge_open_coastline_tips(barrier, max_gap=65):
    """
    Finds dead-end stroke tips (180-degree contour U-turns) on coastline
    contours and bridges pairs of tips within max_gap pixels across empty space.
    """
    contours, _ = cv2.findContours(barrier, cv2.RETR_LIST, cv2.CHAIN_APPROX_NONE)
    tips = []
    k = 20
    for cnt in contours:
        n = len(cnt)
        if n < 500:
            continue
        pts = cnt[:, 0, :]
        prev_pts = np.roll(pts, k, axis=0)
        next_pts = np.roll(pts, -k, axis=0)
        chord = np.linalg.norm(next_pts - prev_pts, axis=1)
        mids = ((prev_pts + next_pts) // 2).astype(int)
        inside = barrier[mids[:, 1], mids[:, 0]] > 0
        is_tip = (chord <= 14.0) & inside
        for i in np.where(is_tip)[0]:
            window = chord[np.arange(i - 10, i + 11) % n]
            if chord[i] == np.min(window):
                tips.append((int(pts[i][0]), int(pts[i][1])))

    unique_tips = []
    for t in tips:
        if all(np.hypot(t[0] - u[0], t[1] - u[1]) > 10 for u in unique_tips):
            unique_tips.append(t)

    bridged = barrier.copy()
    for i in range(len(unique_tips)):
        for j in range(i + 1, len(unique_tips)):
            t1, t2 = unique_tips[i], unique_tips[j]
            d = np.hypot(t1[0] - t2[0], t1[1] - t2[1])
            if 4 <= d <= max_gap:
                mx, my = (t1[0] + t2[0]) // 2, (t1[1] + t2[1]) // 2
                if barrier[my, mx] == 0:
                    cv2.line(bridged, t1, t2, 255, 7)
    return bridged


def zhang_suen_thinning(binary_mask):
    """
    Topology-preserving Zhang-Suen thinning returning a 1px 8-connected medial
    centerline skeleton (uint8 0/255).
    """
    img = (binary_mask > 0).astype(np.uint8)
    img = np.pad(img, 1, mode="constant")
    while True:
        changed = False
        for step in (0, 1):
            p2, p3, p4, p5 = img[:-2, 1:-1], img[:-2, 2:], img[1:-1, 2:], img[2:, 2:]
            p6, p7, p8, p9 = img[2:, 1:-1], img[2:, :-2], img[1:-1, :-2], img[:-2, :-2]
            b_sum = p2 + p3 + p4 + p5 + p6 + p7 + p8 + p9
            transitions = (
                ((p2 == 0) & (p3 == 1)).astype(np.uint8)
                + ((p3 == 0) & (p4 == 1)).astype(np.uint8)
                + ((p4 == 0) & (p5 == 1)).astype(np.uint8)
                + ((p5 == 0) & (p6 == 1)).astype(np.uint8)
                + ((p6 == 0) & (p7 == 1)).astype(np.uint8)
                + ((p7 == 0) & (p8 == 1)).astype(np.uint8)
                + ((p8 == 0) & (p9 == 1)).astype(np.uint8)
                + ((p9 == 0) & (p2 == 1)).astype(np.uint8)
            )
            m1 = p2 * p4 * p6 if step == 0 else p2 * p4 * p8
            m2 = p4 * p6 * p8 if step == 0 else p2 * p6 * p8
            cond = (img[1:-1, 1:-1] == 1) & (b_sum >= 2) & (b_sum <= 6) & (transitions == 1) & (m1 == 0) & (m2 == 0)
            if np.any(cond):
                img[1:-1, 1:-1][cond] = 0
                changed = True
        if not changed:
            break
    return (img[1:-1, 1:-1] * 255).astype(np.uint8)


def fill_centerline_outlines(mask, min_area=40):
    """
    Fills closed outline strokes up to their 1px medial centerline using
    topology-preserving Zhang-Suen thinning + 4-connected exterior flood-fill,
    while preserving small solid-filled blobs (eroded by 1px half-stroke).
    Returns (filled_centerline, filled_outer).
    """
    h, w = mask.shape
    ff_outer_m = np.zeros((h + 2, w + 2), dtype=np.uint8)
    ff_outer = cv2.bitwise_not(mask)
    cv2.floodFill(ff_outer, ff_outer_m, (0, 0), 128, flags=4)
    filled_outer = (ff_outer != 128).astype(np.uint8) * 255

    thin = zhang_suen_thinning(mask)
    ff_cl_m = np.zeros((h + 2, w + 2), dtype=np.uint8)
    ff_cl = cv2.bitwise_not(thin)
    cv2.floodFill(ff_cl, ff_cl_m, (0, 0), 128, flags=4)
    filled_cl = (ff_cl != 128).astype(np.uint8) * 255
    filled_cl = cv2.morphologyEx(filled_cl, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8))

    num_c, lbl_c, st_c, _ = cv2.connectedComponentsWithStats(filled_outer, connectivity=8)
    k3 = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (3, 3))
    for i in range(1, num_c):
        if st_c[i, cv2.CC_STAT_AREA] < min_area:
            continue
        x0, y0, cw, ch = st_c[i, 0], st_c[i, 1], st_c[i, 2], st_c[i, 3]
        sub_comp = lbl_c[y0:y0 + ch, x0:x0 + cw] == i
        sub_mask = mask[y0:y0 + ch, x0:x0 + cw]
        if not np.any(sub_mask[sub_comp] == 0):
            padded = np.pad(sub_comp.astype(np.uint8) * 255, 1, mode="constant")
            eroded = cv2.erode(padded, k3)[1:-1, 1:-1]
            if np.count_nonzero(eroded) < min_area // 2:
                eroded = sub_comp.astype(np.uint8) * 255
            filled_cl[y0:y0 + ch, x0:x0 + cw] = cv2.bitwise_or(filled_cl[y0:y0 + ch, x0:x0 + cw], eroded)

    return (
        remove_small_artifacts(filled_cl, min_area=min_area),
        remove_small_artifacts(filled_outer, min_area=min_area),
    )


def fill_continent_outlines(mask, max_gap=65):
    """
    Converts a nearly-closed outline mask (currently used for coastal_shelf while
    its remaining gaps are open in water_extracted.png) into solid filled shapes
    by closing gaps, flood-filling the exterior ocean from (0, 0), and inverting.
    """
    k7 = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7))
    barrier = cv2.dilate(mask, k7)
    barrier = bridge_open_coastline_tips(barrier, max_gap=max_gap)

    h, w = barrier.shape
    inv = cv2.bitwise_not(barrier)
    ff_mask = np.zeros((h + 2, w + 2), dtype=np.uint8)
    ff = inv.copy()
    cv2.floodFill(ff, ff_mask, (0, 0), 128)

    ocean = (ff == 128).astype(np.uint8) * 255
    true_ocean = cv2.dilate(ocean, k7)
    filled = cv2.bitwise_not(true_ocean)
    filled = cv2.morphologyEx(filled, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8))
    return remove_small_artifacts(filled, min_area=100)


def fill_lake_outlines(mask):
    """
    Converts closed lake outlines into solid filled lake shapes by closing
    any micro-gaps, flood-filling the exterior from (0, 0), and inverting.
    """
    k5 = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (5, 5))
    closed = cv2.morphologyEx(mask, cv2.MORPH_CLOSE, k5)
    h, w = closed.shape
    inv = cv2.bitwise_not(closed)
    ff_mask = np.zeros((h + 2, w + 2), dtype=np.uint8)
    ff = inv.copy()
    cv2.floodFill(ff, ff_mask, (0, 0), 128)
    filled = (ff != 128).astype(np.uint8) * 255
    return remove_small_artifacts(filled, min_area=100)


def extract_deep_sea_mask(stroke_mask):
    """
    Converts closed deep-sea contour strokes (such as inner_sea and brij_deep)
    into a filled deep-sea binary mask (255 = deep sea, 0 = shallow shelf / land),
    while preserving any interior island shallow-shelf rings (such as Jobu Isles).
    """
    k3 = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (3, 3))
    closed = cv2.morphologyEx(stroke_mask, cv2.MORPH_CLOSE, k3)
    contours, hier = cv2.findContours(closed, cv2.RETR_TREE, cv2.CHAIN_APPROX_NONE)
    if hier is None:
        return np.zeros_like(stroke_mask)

    depths = {}
    for i, h in enumerate(hier[0]):
        d = 0
        p = h[3]
        while p != -1:
            d += 1
            p = hier[0][p][3]
        depths[i] = d

    deep_mask = np.zeros_like(stroke_mask)
    for i, cnt in enumerate(contours):
        if depths[i] == 1 and cv2.contourArea(cnt) >= 100:
            cv2.drawContours(deep_mask, [cnt], -1, 255, thickness=cv2.FILLED)
    for i, cnt in enumerate(contours):
        if depths[i] == 2 and cv2.contourArea(cnt) >= 100:
            cv2.drawContours(deep_mask, [cnt], -1, 0, thickness=cv2.FILLED)

    k5 = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (5, 5))
    return cv2.dilate(deep_mask, k5)


def extract_binary_mask(img_path, min_area=50, alpha_threshold=96):
    """
    Reads an image and extracts a cleaned white-on-black (255 = foreground) binary mask.
    """
    img = cv2.imread(img_path, cv2.IMREAD_UNCHANGED)
    if img is None:
        return None
    if img.shape[2] == 4:
        alpha = img[:, :, 3]
        _, mask = cv2.threshold(alpha, alpha_threshold, 255, cv2.THRESH_BINARY)
        return remove_small_artifacts(mask, min_area=min_area)
    gray = cv2.cvtColor(img, cv2.COLOR_BGR2GRAY)
    _, mask = cv2.threshold(gray, 240, 255, cv2.THRESH_BINARY)
    mask_inv = cv2.bitwise_not(mask)
    return remove_small_artifacts(mask_inv, min_area=min_area)


def point_in_poly(x, y, poly):
    inside = False
    n = len(poly)
    j = n - 1
    for i in range(n):
        xi, yi = poly[i]
        xj, yj = poly[j]
        if ((yi > y) != (yj > y)) and (x < (xj - xi) * (y - yi) / ((yj - yi) or 1e-12) + xi):
            inside = not inside
        j = i
    return inside


def parse_transform_attr(transform_str):
    """
    Parses translate(tx[, ty]) and scale(sx[, sy]) components from an SVG transform
    attribute string (applying them in outer-to-inner order as Potrace writes them).
    """
    tx = ty = 0.0
    sx = sy = 1.0
    if not transform_str:
        return tx, ty, sx, sy
    for func, args_str in re.findall(r"(translate|scale)\s*\(([^)]*)\)", transform_str):
        nums = [float(v) for v in re.findall(r"[+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?", args_str)]
        if func == "translate" and nums:
            dx = nums[0]
            dy = nums[1] if len(nums) > 1 else 0.0
            tx += sx * dx
            ty += sy * dy
        elif func == "scale" and nums:
            nsx = nums[0]
            nsy = nums[1] if len(nums) > 1 else nsx
            sx *= nsx
            sy *= nsy
    return tx, ty, sx, sy


def parse_subpaths(d_str, tx=0.0, ty=0.0, sx=1.0, sy=1.0):
    """
    Splits a compound SVG path string into standalone absolute-M subpath objects:
    { "d": "M...", "pts": [(x, y), ...], "bbox": (minx, miny, maxx, maxy) }
    while flattening an optional translate/scale transform (tx + sx*x, ty + sy*y)
    in a single pass.
    """
    tokens = re.findall(r"[A-Za-z]|[+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?", d_str)
    i = 0
    cmd = None
    cx = cy = 0.0
    sub_start = (0.0, 0.0)
    subpaths = []
    cur_tokens = []
    cur_pts = []
    flip_sweep = (sx * sy) < 0

    def tx_pt(x, y):
        return (tx + sx * x, ty + sy * y)

    def fmt(val):
        s = f"{val:.2f}".rstrip("0").rstrip(".")
        return "0" if s == "-0" or s == "" else s

    def flush():
        nonlocal cur_tokens, cur_pts
        if cur_tokens and cur_pts:
            xs = [p[0] for p in cur_pts]
            ys = [p[1] for p in cur_pts]
            subpaths.append({
                "d": " ".join(cur_tokens),
                "pts": cur_pts,
                "bbox": (min(xs), min(ys), max(xs), max(ys)),
            })
        cur_tokens = []
        cur_pts = []

    while i < len(tokens):
        t = tokens[i]
        if t.isalpha():
            cmd = t
            i += 1
            if cmd in ("Z", "z"):
                cur_tokens.append("Z")
                cx, cy = sub_start
            continue

        if cmd in ("M", "m"):
            if cur_tokens:
                flush()
            dx, dy = float(tokens[i]), float(tokens[i + 1])
            i += 2
            if cmd == "m":
                cx += dx
                cy += dy
                cmd = "l"
            else:
                cx, cy = dx, dy
                cmd = "L"
            sub_start = (cx, cy)
            px, py = tx_pt(cx, cy)
            cur_tokens.append(f"M{fmt(px)} {fmt(py)}")
            cur_pts.append((px, py))
        elif cmd in ("L", "l"):
            dx, dy = float(tokens[i]), float(tokens[i + 1])
            i += 2
            if cmd == "l":
                cur_tokens.append(f"l{fmt(sx * dx)} {fmt(sy * dy)}")
                cx += dx
                cy += dy
            else:
                px, py = tx_pt(dx, dy)
                cur_tokens.append(f"L{fmt(px)} {fmt(py)}")
                cx, cy = dx, dy
            cur_pts.append(tx_pt(cx, cy))
        elif cmd in ("H", "h"):
            dx = float(tokens[i])
            i += 1
            if cmd == "h":
                cur_tokens.append(f"h{fmt(sx * dx)}")
                cx += dx
            else:
                cur_tokens.append(f"H{fmt(tx + sx * dx)}")
                cx = dx
            cur_pts.append(tx_pt(cx, cy))
        elif cmd in ("V", "v"):
            dy = float(tokens[i])
            i += 1
            if cmd == "v":
                cur_tokens.append(f"v{fmt(sy * dy)}")
                cy += dy
            else:
                cur_tokens.append(f"V{fmt(ty + sy * dy)}")
                cy = dy
            cur_pts.append(tx_pt(cx, cy))
        elif cmd in ("C", "c"):
            v = [float(tokens[i + k]) for k in range(6)]
            i += 6
            if cmd == "c":
                cur_tokens.append(
                    f"c{fmt(sx * v[0])} {fmt(sy * v[1])} {fmt(sx * v[2])} {fmt(sy * v[3])} {fmt(sx * v[4])} {fmt(sy * v[5])}"
                )
                cur_pts.extend([
                    tx_pt(cx + v[0], cy + v[1]),
                    tx_pt(cx + v[2], cy + v[3]),
                    tx_pt(cx + v[4], cy + v[5]),
                ])
                cx += v[4]
                cy += v[5]
            else:
                p1, p2, p3 = tx_pt(v[0], v[1]), tx_pt(v[2], v[3]), tx_pt(v[4], v[5])
                cur_tokens.append(f"C{fmt(p1[0])} {fmt(p1[1])} {fmt(p2[0])} {fmt(p2[1])} {fmt(p3[0])} {fmt(p3[1])}")
                cur_pts.extend([p1, p2, p3])
                cx, cy = v[4], v[5]
        elif cmd in ("S", "s", "Q", "q"):
            v = [float(tokens[i + k]) for k in range(4)]
            i += 4
            if cmd in ("s", "q"):
                cur_tokens.append(f"{cmd}{fmt(sx * v[0])} {fmt(sy * v[1])} {fmt(sx * v[2])} {fmt(sy * v[3])}")
                cur_pts.extend([tx_pt(cx + v[0], cy + v[1]), tx_pt(cx + v[2], cy + v[3])])
                cx += v[2]
                cy += v[3]
            else:
                p1, p2 = tx_pt(v[0], v[1]), tx_pt(v[2], v[3])
                cur_tokens.append(f"{cmd}{fmt(p1[0])} {fmt(p1[1])} {fmt(p2[0])} {fmt(p2[1])}")
                cur_pts.extend([p1, p2])
                cx, cy = v[2], v[3]
        elif cmd in ("T", "t"):
            dx, dy = float(tokens[i]), float(tokens[i + 1])
            i += 2
            if cmd == "t":
                cur_tokens.append(f"t{fmt(sx * dx)} {fmt(sy * dy)}")
                cx += dx
                cy += dy
            else:
                px, py = tx_pt(dx, dy)
                cur_tokens.append(f"T{fmt(px)} {fmt(py)}")
                cx, cy = dx, dy
            cur_pts.append(tx_pt(cx, cy))
        elif cmd in ("A", "a"):
            v = [float(tokens[i + k]) for k in range(7)]
            i += 7
            rx, ry = abs(sx) * v[0], abs(sy) * v[1]
            rot = v[2]
            large_arc = int(v[3])
            sweep = (1 - int(v[4])) if flip_sweep else int(v[4])
            if cmd == "a":
                dx, dy = sx * v[5], sy * v[6]
                cur_tokens.append(f"a{fmt(rx)} {fmt(ry)} {fmt(rot)} {large_arc} {sweep} {fmt(dx)} {fmt(dy)}")
                cx += v[5]
                cy += v[6]
            else:
                px, py = tx_pt(v[5], v[6])
                cur_tokens.append(f"A{fmt(rx)} {fmt(ry)} {fmt(rot)} {large_arc} {sweep} {fmt(px)} {fmt(py)}")
                cx, cy = v[5], v[6]
            cur_pts.append(tx_pt(cx, cy))
        else:
            i += 1
    flush()
    return subpaths


def merge_hole_subpaths(subpaths):
    """
    Groups odd-depth interior hole subpaths with their immediate enclosing
    even-depth polygon subpath so fill-rule='evenodd' preserves holes while
    keeping positive islands (including islands inside holes) as separate paths.
    """
    def bbox_area(b):
        return max(0.0, b[2] - b[0]) * max(0.0, b[3] - b[1])

    indexed = [dict(sp) for _, sp in sorted(enumerate(subpaths), key=lambda item: bbox_area(item[1]["bbox"]), reverse=True)]
    roots = []
    processed = []

    for sp in indexed:
        bx0, by0, bx1, by1 = sp["bbox"]
        pt = sp["pts"][0]
        ancestors = []
        for anc in processed:
            ax0, ay0, ax1, ay1 = anc["bbox"]
            if bx0 > ax0 and by0 > ay0 and bx1 < ax1 and by1 < ay1:
                if point_in_poly(pt[0], pt[1], anc["pts"]):
                    ancestors.append(anc)
        depth = len(ancestors)
        sp["depth"] = depth
        if depth % 2 == 0:
            root_entry = dict(sp)
            roots.append(root_entry)
            sp["root_ref"] = root_entry
        else:
            even_ancs = [a for a in ancestors if a["depth"] % 2 == 0]
            if even_ancs:
                parent_root = even_ancs[-1]["root_ref"]
                parent_root["d"] = parent_root["d"] + " " + sp["d"]
            else:
                root_entry = dict(sp)
                roots.append(root_entry)
                sp["root_ref"] = root_entry
        processed.append(sp)

    for r in roots:
        r.pop("depth", None)
        r.pop("root_ref", None)
    return roots


def load_geojson_lookup(geojson_path="site/src/json/veldekar.geojson"):
    with open(geojson_path) as f:
        gj = json.load(f)

    lookup = {
        "countries": [],
        "terrain": [],
        "lakes": [],
        "rivers": [],
        "islands": [],
    }
    for feat in gj.get("features", []):
        props = feat.get("properties", {})
        cat = props.get("category")
        geom = feat.get("geometry", {})
        if cat == "country" and geom.get("type") == "Polygon":
            ring = [(c[0], c[1]) for c in geom["coordinates"][0]]
            xs = [p[0] for p in ring]
            ys = [p[1] for p in ring]
            lookup["countries"].append({
                "name": props.get("name", ""),
                "ring": ring,
                "bbox": (min(xs), min(ys), max(xs), max(ys)),
            })
        elif geom.get("type") == "Point":
            coords = geom["coordinates"]
            name = props.get("name") or props.get("text") or feat.get("id", "")
            entry = {"name": name, "x": coords[0], "y": coords[1]}
            if cat == "terrain":
                lookup["terrain"].append(entry)
            elif cat == "lake":
                lookup["lakes"].append(entry)
            elif cat == "river":
                lookup["rivers"].append(entry)
            elif cat == "island":
                lookup["islands"].append(entry)
    return lookup


def dist_to_pts(x, y, pts):
    return min(math.hypot(x - px, y - py) for px, py in pts)


def bbox_contains_pt(bbox, x, y, pad=35.0):
    return (bbox[0] - pad) <= x <= (bbox[2] + pad) and (bbox[1] - pad) <= y <= (bbox[3] + pad)


def find_containing_countries(x, y, countries):
    hits = []
    for c in countries:
        bx0, by0, bx1, by1 = c["bbox"]
        if bx0 <= x <= bx1 and by0 <= y <= by1 and point_in_poly(x, y, c["ring"]):
            hits.append(c["name"])
    return hits


def name_feature(layer_id, sp, lookup, used_counts):
    bbox = sp["bbox"]
    pts = sp["pts"]
    cx = (bbox[0] + bbox[2]) / 2.0
    cy = (bbox[1] + bbox[3]) / 2.0
    w = bbox[2] - bbox[0]
    h = bbox[3] - bbox[1]
    area = w * h

    base_id = None

    if layer_id in ("forest", "marsh", "desert", "mountains"):
        candidates = []
        for t in lookup["terrain"]:
            tname_l = t["name"].lower()
            if layer_id == "forest" and not any(k in tname_l for k in ("forest", "wood")):
                continue
            if layer_id == "marsh" and "marsh" not in tname_l:
                continue
            if layer_id == "desert" and "desert" not in tname_l:
                continue
            if layer_id == "mountains" and "range" not in tname_l:
                continue
            if bbox_contains_pt(bbox, t["x"], t["y"], pad=80.0):
                d = dist_to_pts(t["x"], t["y"], pts)
                if d <= 160.0 or point_in_poly(t["x"], t["y"], pts):
                    candidates.append((d, t))
        if candidates:
            candidates.sort(key=lambda item: item[0])
            best = candidates[0][1]
            base_id = f"{layer_id}-{slugify(best['name'])}"
        else:
            countries = find_containing_countries(cx, cy, lookup["countries"])
            if not countries:
                for px, py in pts[::max(1, len(pts) // 8)]:
                    countries = find_containing_countries(px, py, lookup["countries"])
                    if countries:
                        break
            region = countries[0] if countries else "Veldekar"
            base_id = f"{layer_id}-{slugify(region)}"

    elif layer_id in ("continents", "coastal-shelf"):
        prefix = "shelf" if layer_id == "coastal-shelf" else "island"
        main_prefix = "shelf" if layer_id == "coastal-shelf" else "continent"
        if area > 4_000_000:
            base_id = f"{main_prefix}-mainland"
        else:
            matched_islands = [
                (dist_to_pts(isl["x"], isl["y"], pts), isl)
                for isl in lookup["islands"]
                if bbox_contains_pt(bbox, isl["x"], isl["y"], pad=220.0)
            ]
            matched_islands = [m for m in matched_islands if m[0] <= 240.0]
            if matched_islands:
                matched_islands.sort(key=lambda m: m[0])
                base_id = f"{prefix}-{slugify(matched_islands[0][1]['name'])}"
            else:
                countries = find_containing_countries(cx, cy, lookup["countries"])
                if not countries:
                    for px, py in pts[::max(1, len(pts) // 8)]:
                        countries = find_containing_countries(px, py, lookup["countries"])
                        if countries:
                            break
                if countries:
                    base_id = f"{prefix}-{slugify(countries[0])}"
                else:
                    base_id = f"{prefix}-veldekar"

    elif layer_id == "lakes":
        best = min(
            lookup["lakes"],
            key=lambda lk: dist_to_pts(lk["x"], lk["y"], pts) if bbox_contains_pt(bbox, lk["x"], lk["y"], pad=160.0) else 1e9,
        )
        d = dist_to_pts(best["x"], best["y"], pts)
        if d <= 200.0:
            base_id = f"lake-{slugify(best['name'])}"
        else:
            countries = find_containing_countries(cx, cy, lookup["countries"])
            region = countries[0] if countries else "Veldekar"
            base_id = f"lake-{slugify(region)}"

    elif layer_id == "rivers":
        best = min(lookup["rivers"], key=lambda rv: dist_to_pts(rv["x"], rv["y"], pts))
        d = dist_to_pts(best["x"], best["y"], pts)
        if d <= 220.0:
            base_id = f"river-{slugify(best['name'])}"
        else:
            countries = find_containing_countries(cx, cy, lookup["countries"])
            region = countries[0] if countries else "Veldekar"
            base_id = f"river-{slugify(region)}"

    elif layer_id == "borders":
        mid = pts[len(pts) // 2]
        start = pts[0]
        end = pts[-1]
        found = []
        for px, py in (start, mid, end):
            for ox, oy in ((0, 0), (25, 0), (-25, 0), (0, 25), (0, -25)):
                for c_name in find_containing_countries(px + ox, py + oy, lookup["countries"]):
                    if c_name not in found:
                        found.append(c_name)
        if len(found) >= 2:
            pair = sorted(found[:2])
            base_id = f"border-{slugify(pair[0])}-{slugify(pair[1])}"
        elif len(found) == 1:
            base_id = f"border-{slugify(found[0])}"
        else:
            base_id = "border-veldekar"

    else:
        base_id = slugify(layer_id)

    count = used_counts.get(base_id, 0) + 1
    used_counts[base_id] = count
    return base_id if count == 1 else f"{base_id}-{count}"


def run_svgo(svg_file, config_file=None):
    cmd = ["svgo", svg_file]
    if config_file:
        cmd.extend(["--config", config_file])
    try:
        subprocess.run(cmd, check=True, capture_output=True)
    except (subprocess.CalledProcessError, FileNotFoundError) as exc:
        print(f"Warning: svgo failed or unavailable ({exc}).")


def get_layer_paths(img_path, name, color, trace_mode, min_area, precomputed_mask, lookup, used_counts):
    """
    Vectorizes a layer with potrace or autotrace, flattens parent <g> transforms
    directly into 7200x4861 pixel space, splits disconnected subpaths, and assigns
    semantic IDs.
    """
    print(f"Processing {name} layer (mode={trace_mode}, filtering components < {min_area}px)...")

    if precomputed_mask is not None:
        mask_fg = precomputed_mask
    else:
        mask_fg = extract_binary_mask(img_path, min_area=min_area)
        if mask_fg is None:
            return None

    mask = cv2.bitwise_not(mask_fg)
    if cv2.countNonZero(cv2.bitwise_not(mask)) == 0:
        return None

    temp_dir = "build/map-temp"
    os.makedirs(temp_dir, exist_ok=True)
    bmp_path = os.path.join(temp_dir, f"temp_{name}.bmp")
    svg_path = os.path.join(temp_dir, f"temp_{name}.svg")
    cv2.imwrite(bmp_path, mask)

    if trace_mode == "centerline":
        subprocess.run(
            [
                "autotrace", "-centerline", "-color-count", "2",
                "-error-threshold", "0.8", "-filter-iterations", "2", "-line-threshold", "0.4",
                "-output-format", "svg", "-output-file", svg_path, bmp_path,
            ],
            check=True,
        )
    else:
        subprocess.run(
            ["potrace", "-s", "-O", "0.08", "-a", "1.0", "-u", "20", "-o", svg_path, bmp_path],
            check=True,
        )

    tree = ET.parse(svg_path)
    root = tree.getroot()
    parent_map = {child: parent for parent in root.iter() for child in parent}

    raw_subpaths = []
    for el in root.findall(".//{http://www.w3.org/2000/svg}path"):
        d_str = el.attrib.get("d", "")
        if not d_str.strip():
            continue
        ancestors = []
        node = el
        while node is not None:
            t_attr = node.attrib.get("transform", "")
            if t_attr:
                ancestors.append(t_attr)
            node = parent_map.get(node)
        combined_transform = " ".join(reversed(ancestors))
        tx, ty, sx, sy = parse_transform_attr(combined_transform)
        raw_subpaths.extend(parse_subpaths(d_str, tx=tx, ty=ty, sx=sx, sy=sy))

    if os.path.exists(bmp_path):
        os.remove(bmp_path)
    if os.path.exists(svg_path):
        os.remove(svg_path)

    if trace_mode != "centerline":
        raw_subpaths = merge_hole_subpaths(raw_subpaths)

    canonical_id_map = {
        "coastal_shelf": "coastal-shelf",
        "land": "continents",
        "water": "rivers",
        "lakes": "lakes",
        "borders": "borders",
        "forest": "forest",
        "marsh": "marsh",
        "desert": "desert",
        "mountains": "mountains",
    }
    group_id = next((v for k, v in canonical_id_map.items() if k in name), slugify(name))

    named_elements = []
    for sp in raw_subpaths:
        feat_id = name_feature(group_id, sp, lookup, used_counts)
        named_elements.append({
            "id": feat_id,
            "d": sp["d"],
        })

    return {
        "id": group_id,
        "elements": named_elements,
        "color": color,
    }


def land_cover_defs_xml():
    return """  <defs>
    <pattern id="pattern-forest" width="96" height="96" patternUnits="userSpaceOnUse">
      <rect width="96" height="96" fill="#2e7d32" fill-opacity="0.12"/>
      <path d="M16 32c-4 0-7-3-7-7 0-3 2-6 5-7 0-5 4-9 9-9 4 0 7 2 8 6 2-1 4-1 5 0 4 0 7 3 7 7 0 4-3 7-6 8 0 3-3 6-7 6-3 0-6-1-7-4-2 2-5 0-7 0z" fill="#4caf50" fill-opacity="0.16" stroke="#1b6e24" stroke-width="2.4" stroke-linejoin="round"/>
      <path d="M64 80c-4 0-7-3-7-7 0-3 2-6 5-7 0-5 4-9 9-9 4 0 7 2 8 6 2-1 4-1 5 0 4 0 7 3 7 7 0 4-3 7-6 8 0 3-3 6-7 6-3 0-6-1-7-4-2 2-5 0-7 0z" fill="#4caf50" fill-opacity="0.16" stroke="#1b6e24" stroke-width="2.4" stroke-linejoin="round"/>
    </pattern>
    <pattern id="pattern-marsh" width="90" height="90" patternUnits="userSpaceOnUse">
      <rect width="90" height="90" fill="#008080" fill-opacity="0.12"/>
      <path d="M23 36V12M23 36L12 19M23 36L34 19M68 81V57M68 81L57 64M68 81L79 64" fill="none" stroke="#006b54" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/>
    </pattern>
    <pattern id="pattern-desert" width="90" height="90" patternUnits="userSpaceOnUse">
      <rect width="90" height="90" fill="#daa520" fill-opacity="0.18"/>
      <g fill="#7a5620" fill-opacity="0.72">
        <circle cx="14" cy="18" r="2.1"/>
        <circle cx="23" cy="22" r="2.1"/>
        <circle cx="18" cy="29" r="2.1"/>
        <circle cx="58" cy="14" r="2.1"/>
        <circle cx="67" cy="19" r="2.1"/>
        <circle cx="61" cy="26" r="2.1"/>
        <circle cx="38" cy="52" r="2.1"/>
        <circle cx="47" cy="48" r="2.1"/>
        <circle cx="44" cy="59" r="2.1"/>
        <circle cx="74" cy="64" r="2.1"/>
        <circle cx="82" cy="70" r="2.1"/>
        <circle cx="72" cy="75" r="2.1"/>
        <circle cx="12" cy="72" r="2.1"/>
        <circle cx="20" cy="78" r="2.1"/>
      </g>
    </pattern>
    <pattern id="pattern-mountains" width="96" height="84" patternUnits="userSpaceOnUse">
      <rect width="96" height="84" fill="#6e685f" fill-opacity="0.14"/>
      <path d="M6 34L26 10L48 37M26 10L31 24M52 74L72 50L94 77M72 50L77 64" fill="none" stroke="#3a3530" stroke-width="2.8" stroke-linecap="round" stroke-linejoin="round"/>
    </pattern>
  </defs>"""


def log_svg_size(file_path, label):
    if not os.path.exists(file_path):
        return

    size_bytes = os.path.getsize(file_path)
    size_kb = size_bytes / 1024
    now = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")

    history_file = "docs/map_svg_size_history.md"
    os.makedirs(os.path.dirname(history_file), exist_ok=True)

    if not os.path.exists(history_file):
        with open(history_file, "w") as f:
            f.write("# SVG Size History\n\n")
            f.write("| Date | File | File Size (Bytes) | File Size (KB) | Notes |\n")
            f.write("|------|------|-------------------|----------------|-------|\n")

    with open(history_file, "a") as f:
        f.write(f"| {now} | {label} | {size_bytes} | {size_kb:.2f} | Generated |\n")


def generate_svg(input_xcf, output_svg_outline, output_svg_land_cover):
    print(f"Extracting layers from {input_xcf}...")
    result = subprocess.run(["magick", "identify", "-format", "%l\n", input_xcf], capture_output=True, text=True, check=True)
    layer_names = [line.strip() for line in result.stdout.split("\n") if line.strip()]

    temp_dir = "build/map-temp"
    os.makedirs(temp_dir, exist_ok=True)
    subprocess.run(["magick", input_xcf, os.path.join(temp_dir, "temp_layer_%d.png")], check=True)

    svgo_preserve_cfg = os.path.join(temp_dir, "svgo.preserve.mjs")
    with open(svgo_preserve_cfg, "w") as f:
        f.write(
            "export default {\n"
            "  plugins: [{\n"
            "    name: 'preset-default',\n"
            "    params: {\n"
            "      overrides: {\n"
            "        mergePaths: false,\n"
            "        cleanupIds: false,\n"
            "        collapseGroups: false,\n"
            "        removeEmptyAttrs: false,\n"
            "        removeUselessDefs: false,\n"
            "        removeUselessStrokeAndFill: false,\n"
            "        removeHiddenElems: false,\n"
            "        removeUnknownsAndDefaults: false,\n"
            "      },\n"
            "    },\n"
            "  }],\n"
            "};\n"
        )

    special_layers_config = {
        "forest": ("#1b6e24", "filled_shape", "land_cover"),
        "marsh": ("#006b54", "filled_shape", "land_cover"),
        "desert": ("#b8860b", "filled_shape", "land_cover"),
        "mountains": ("#3a3530", "filled_shape", "land_cover"),
        "lakes": ("#00f", "lake_shape", "outline"),
        "water": ("#00f", "centerline", "outline"),
        "borders": ("red", "centerline", "outline"),
        "land": ("#000", "continent_shape", "outline"),
    }

    lookup = load_geojson_lookup()
    used_counts = {}

    outline_layers = []
    land_cover_layers = []
    raw_land_mask = None
    filled_land_mask = None
    filled_land_outer_mask = None
    raw_lakes_mask = None
    filled_lakes_mask = None
    inner_deep_sea_mask = None

    extracted_layers = [
        (i, layer_names[i].lower(), os.path.join(temp_dir, f"temp_layer_{i}.png"))
        for i in reversed(range(len(layer_names)))
    ]

    try:
        # Phase 1: Build base land, lake, and deep-sea masks regardless of XCF stack order.
        for _, name, png_path in extracted_layers:
            if "inner_sea" in name or "brij_deep" in name:
                raw_deep = extract_binary_mask(png_path, min_area=50)
                if raw_deep is not None:
                    deep_mask = extract_deep_sea_mask(raw_deep)
                    if inner_deep_sea_mask is None:
                        inner_deep_sea_mask = deep_mask
                    else:
                        inner_deep_sea_mask = cv2.bitwise_or(inner_deep_sea_mask, deep_mask)
            elif "land" in name:
                raw_land_mask = extract_binary_mask(png_path, min_area=25)
                if raw_land_mask is not None:
                    filled_land_mask, filled_land_outer_mask = fill_centerline_outlines(raw_land_mask, min_area=40)
            elif "lakes" in name:
                raw_lakes_mask = extract_binary_mask(png_path, min_area=50)
                if raw_lakes_mask is not None:
                    filled_lakes_mask, _ = fill_centerline_outlines(raw_lakes_mask, min_area=60)

        k3 = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (3, 3))
        lake_cutout = None
        if filled_lakes_mask is not None:
            lake_cutout = (
                cv2.bitwise_or(filled_lakes_mask, cv2.dilate(raw_lakes_mask, k3))
                if raw_lakes_mask is not None
                else filled_lakes_mask
            )

        # Phase 2: Vectorize all layers with consistent land/lake clipping.
        for _, name, png_path in extracted_layers:
            if "inner_sea" in name or "brij_deep" in name:
                continue

            config = next((special_layers_config[k] for k in special_layers_config if k in name), None)
            if not config:
                continue

            color, trace_mode, layer_type = config
            precomputed_mask = None

            if trace_mode == "continent_shape":
                precomputed_mask = filled_land_mask
                if precomputed_mask is None:
                    continue
            elif trace_mode == "lake_shape":
                precomputed_mask = filled_lakes_mask
                if precomputed_mask is None:
                    continue
            elif "water" in name:
                raw_water = extract_binary_mask(png_path, min_area=1)
                if raw_water is not None:
                    if filled_land_outer_mask is not None and filled_land_mask is not None and raw_land_mask is not None:
                        # Extract shallow coastal shelf contour from the ocean portion of water_extracted.png
                        in_ocean = cv2.bitwise_and(raw_water, cv2.bitwise_not(filled_land_outer_mask))
                        k5 = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (5, 5))
                        shelf_strokes = cv2.morphologyEx(cv2.bitwise_or(raw_land_mask, in_ocean), cv2.MORPH_CLOSE, k5)
                        filled_shelf_mask, _ = fill_centerline_outlines(shelf_strokes, min_area=100)
                        filled_shelf_mask = cv2.bitwise_or(filled_shelf_mask, filled_land_mask)
                        if inner_deep_sea_mask is not None:
                            deep_cutout = cv2.bitwise_and(inner_deep_sea_mask, cv2.bitwise_not(filled_land_mask))
                            filled_shelf_mask = cv2.bitwise_and(filled_shelf_mask, cv2.bitwise_not(deep_cutout))
                        filled_shelf_mask = remove_small_artifacts(filled_shelf_mask, min_area=150)
                        shelf_layer = get_layer_paths(
                            png_path,
                            "coastal_shelf",
                            "#3b82f6",
                            trace_mode="coastal_shelf_shape",
                            min_area=50,
                            precomputed_mask=filled_shelf_mask,
                            lookup=lookup,
                            used_counts=used_counts,
                        )
                        if shelf_layer:
                            outline_layers.append(shelf_layer)
                        # Clip rivers strictly inside centerline land mask
                        raw_water = cv2.bitwise_and(raw_water, filled_land_mask)
                    if lake_cutout is not None:
                        raw_water = cv2.bitwise_and(raw_water, cv2.bitwise_not(lake_cutout))
                    precomputed_mask = remove_small_artifacts(raw_water, min_area=50)
            elif "borders" in name:
                raw_borders = extract_binary_mask(png_path, min_area=50)
                if raw_borders is None:
                    continue
                if filled_land_mask is not None:
                    raw_borders = cv2.bitwise_and(raw_borders, filled_land_mask)
                precomputed_mask = remove_small_artifacts(raw_borders, min_area=50)
            elif layer_type == "land_cover":
                raw_cover = extract_binary_mask(png_path, min_area=50)
                if raw_cover is None:
                    continue
                if filled_land_mask is not None:
                    raw_cover = cv2.bitwise_and(raw_cover, filled_land_mask)
                precomputed_mask = remove_small_artifacts(raw_cover, min_area=50)

            layer_data = get_layer_paths(
                png_path,
                name,
                color,
                trace_mode=trace_mode,
                min_area=50,
                precomputed_mask=precomputed_mask,
                lookup=lookup,
                used_counts=used_counts,
            )
            if layer_data:
                if layer_type == "outline":
                    outline_layers.append(layer_data)
                else:
                    land_cover_layers.append(layer_data)
    finally:
        for _, _, png_path in extracted_layers:
            if os.path.exists(png_path):
                os.remove(png_path)

    def layer_z_order(layer):
        lid = layer["id"]
        if lid == "coastal-shelf":
            return -1
        if lid == "continents":
            return 0
        if lid == "rivers":
            return 1
        if lid == "lakes":
            return 2
        return 3

    outline_layers.sort(key=layer_z_order)

    dim_res = subprocess.run(["magick", "identify", "-format", "%w %h", f"{input_xcf}[0]"], capture_output=True, text=True, check=True)
    width, height = map(int, dim_res.stdout.split())

    def write_outline_svg(layers, output_file):
        print(f"Combining {len(layers)} outline groups into {output_file}...")
        with open(output_file, "w") as f:
            f.write('<?xml version="1.0" encoding="UTF-8" standalone="no"?>\n')
            f.write(f'<svg width="{width}" height="{height}" viewBox="0 0 {width} {height}" xmlns="http://www.w3.org/2000/svg">\n')
            f.write('  <rect id="ocean-background" width="100%" height="100%" fill="#c2e0ff" />\n')
            for layer in layers:
                lid = layer["id"]
                if lid == "coastal-shelf":
                    attrs = 'fill="#dff0ff" fill-opacity="1" stroke="#3b82f6" stroke-width="1.8" stroke-opacity="0.7" fill-rule="evenodd"'
                elif lid == "continents":
                    attrs = 'fill="#f4ebd0" fill-opacity="1" stroke="#000" stroke-width="2" fill-rule="evenodd"'
                elif lid == "lakes":
                    attrs = 'fill="#a6d8ff" fill-opacity="0.65" stroke="#00f" stroke-width="2" fill-rule="evenodd"'
                elif lid == "rivers":
                    attrs = 'fill="none" stroke="#00f" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"'
                else:
                    attrs = 'fill="none" stroke="red" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"'

                f.write(f'  <g id="{lid}" {attrs}>\n')
                for el in layer["elements"]:
                    f.write(f'    <path id="{el["id"]}" d="{el["d"]}"/>\n')
                f.write("  </g>\n")
            f.write("</svg>\n")

        run_svgo(output_file, svgo_preserve_cfg)
        subprocess.run(["python3", "scripts/check_svgs.py", "--fix", output_file], check=True)
        log_svg_size(output_file, "Outline")

    def write_land_cover_svg(layers, output_file):
        print(f"Combining {len(layers)} land cover groups into {output_file}...")
        with open(output_file, "w") as f:
            f.write('<?xml version="1.0" encoding="UTF-8" standalone="no"?>\n')
            f.write(f'<svg width="{width}" height="{height}" viewBox="0 0 {width} {height}" xmlns="http://www.w3.org/2000/svg">\n')
            f.write(land_cover_defs_xml() + "\n")
            f.write('  <rect id="land-cover-background" width="100%" height="100%" fill="none" />\n')
            for layer in layers:
                lid = layer["id"]
                stroke_col = layer["color"]
                attrs = (
                    f'fill="url(#pattern-{lid})" stroke="{stroke_col}" '
                    f'stroke-width="2" stroke-opacity="0.35" fill-rule="evenodd"'
                )
                f.write(f'  <g id="{lid}" {attrs}>\n')
                for el in layer["elements"]:
                    f.write(f'    <path id="{el["id"]}" d="{el["d"]}"/>\n')
                f.write("  </g>\n")
            f.write("</svg>\n")

        run_svgo(output_file, svgo_preserve_cfg)
        subprocess.run(["python3", "scripts/check_svgs.py", "--fix", output_file], check=True)
        log_svg_size(output_file, "Land Cover")

    write_outline_svg(outline_layers, output_svg_outline)
    write_land_cover_svg(land_cover_layers, output_svg_land_cover)
    print("Note: run `./gradlew :site:generateMapPreview` to regenerate veldekar-map-preview.webp")


if __name__ == "__main__":
    generate_svg(
        "images/veldekar-layers.xcf",
        "site/src/svg/veldekar-outline.svg",
        "site/src/svg/veldekar-land-cover.svg",
    )
