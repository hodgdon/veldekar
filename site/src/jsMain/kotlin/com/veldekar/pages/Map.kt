package com.veldekar.pages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.id
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.navigation.BasePath
import com.varabyte.kobweb.silk.style.toAttrs
import com.veldekar.components.layouts.VisuallyHiddenStyle
import com.veldekar.components.metadata.updateOpenGraphMetadata
import com.veldekar.data.LeafletConfig
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Main
import org.jetbrains.compose.web.dom.Text

@Page
@Composable
fun MapPage() {
    val ctx = rememberPageContext()

    // Inject minimal CSS to make the map truly fullscreen and bypass site layout paddings
    val existingElement = document.getElementById("map-fullscreen-style")
    if (existingElement == null) {
        val style = document.createElement("style")
        style.id = "map-fullscreen-style"
        // language=css
        style.textContent = """
            html, body { height: 100%; margin: 0; padding: 0; }
            #map { position: fixed; inset: 0; width: 100vw; height: 100vh; height: 100dvh; }
            .leaflet-top.leaflet-left .leaflet-control-place-search {
                z-index: 950;
            }
            .leaflet-top:has(.place-search-dropdown.show) {
                z-index: 1002;
            }
            .place-search-container {
                position: relative;
                display: block;
                box-sizing: border-box;
                color-scheme: light;
            }
            .map-search-bar {
                display: flex;
                align-items: center;
                height: 40px;
                width: 348px;
                max-width: calc(100vw - 76px);
                background: rgba(253, 250, 243, 0.92);
                backdrop-filter: blur(6px);
                -webkit-backdrop-filter: blur(6px);
                border: 1px solid rgba(60, 48, 36, 0.18);
                border-radius: 8px;
                box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12);
                box-sizing: border-box;
                overflow: hidden;
                color: #2c241b;
            }
            .map-home-link {
                display: flex;
                align-items: center;
                justify-content: center;
                gap: 5px;
                height: 100%;
                padding: 0 11px 0 10px;
                border-right: 1px solid rgba(60, 48, 36, 0.15);
                color: #2c241b;
                text-decoration: none;
                flex-shrink: 0;
                box-sizing: border-box;
                touch-action: manipulation;
                transition: background-color 0.15s ease;
            }
            .map-home-link:hover,
            .map-home-link:focus-visible,
            .map-home-link:active {
                background-color: rgba(60, 48, 36, 0.08);
                color: #2c241b;
                outline: none;
            }
            .map-home-link:focus-visible {
                box-shadow: inset 0 0 0 2px rgba(92, 61, 30, 0.45);
            }
            .map-home-emblem {
                width: 18px;
                height: 18px;
                display: block;
                flex-shrink: 0;
                pointer-events: none;
                user-select: none;
                -webkit-user-drag: none;
            }
            .place-search-input-wrap {
                display: flex;
                align-items: center;
                flex: 1;
                min-width: 0;
                height: 100%;
                gap: 6px;
                padding: 0 6px 0 10px;
                box-sizing: border-box;
            }
            .place-search-icon {
                display: flex;
                align-items: center;
                justify-content: center;
                color: rgba(60, 48, 36, 0.62);
                flex-shrink: 0;
                pointer-events: none;
            }
            .place-search-input {
                flex: 1;
                min-width: 0;
                border: none;
                outline: none;
                background: transparent;
                color: #2c241b;
                font-size: 14px;
                line-height: 1.2;
                padding: 4px 0;
                font-family: inherit;
            }
            .place-search-input::placeholder {
                color: rgba(60, 48, 36, 0.6);
            }
            .place-search-chevron,
            .place-search-clear {
                display: flex;
                align-items: center;
                justify-content: center;
                border: none;
                background: transparent;
                color: rgba(60, 48, 36, 0.62);
                cursor: pointer;
                width: 26px;
                height: 26px;
                border-radius: 5px;
                padding: 0;
                flex-shrink: 0;
                touch-action: manipulation;
                transition: background-color 0.15s ease, color 0.15s ease;
            }
            .place-search-chevron svg {
                transition: transform 0.15s ease;
            }
            .place-search-chevron.open svg {
                transform: rotate(180deg);
            }
            .place-search-chevron:hover,
            .place-search-chevron:focus-visible,
            .place-search-clear:hover,
            .place-search-clear:focus-visible {
                background-color: rgba(60, 48, 36, 0.08);
                color: #2c241b;
                outline: none;
            }
            .place-search-dropdown {
                position: absolute;
                top: calc(100% + 6px);
                left: 0;
                right: auto;
                width: 100%;
                max-width: calc(100vw - 20px);
                max-height: min(400px, calc(100dvh - 72px));
                overflow-y: auto;
                background: rgba(253, 250, 243, 0.96);
                backdrop-filter: blur(8px);
                -webkit-backdrop-filter: blur(8px);
                border: 1px solid rgba(60, 48, 36, 0.18);
                border-radius: 8px;
                display: none;
                z-index: 1001;
                box-shadow: 0 6px 20px rgba(36, 28, 18, 0.16);
                color: #2c241b;
                color-scheme: light;
                box-sizing: border-box;
            }
            .place-search-dropdown.is-zero-state {
                width: max(100%, 368px);
                max-width: calc(100vw - 20px);
            }
            .place-search-dropdown.show {
                display: block;
            }
            .place-search-section-header {
                font-size: 10px;
                font-weight: 700;
                text-transform: uppercase;
                letter-spacing: 0.07em;
                color: rgba(60, 48, 36, 0.6);
                padding: 9px 12px 5px;
            }
            .place-search-countries-grid {
                display: grid;
                grid-template-columns: repeat(2, minmax(0, 1fr));
                gap: 2px;
                padding: 2px 6px 6px;
            }
            @media (max-width: 340px) {
                .place-search-countries-grid {
                    grid-template-columns: minmax(0, 1fr);
                }
            }
            .place-search-option {
                display: flex;
                align-items: center;
                gap: 10px;
                padding: 8px 12px;
                cursor: pointer;
                border-bottom: 1px solid rgba(60, 48, 36, 0.08);
            }
            .place-search-option:last-child {
                border-bottom: none;
            }
            .place-search-option:hover,
            .place-search-option.active {
                background-color: rgba(60, 48, 36, 0.09);
            }
            .place-search-country-option {
                padding: 7px 8px;
                border-radius: 6px;
                border-bottom: none;
                gap: 8px;
                min-width: 0;
            }
            .place-search-country-option .place-search-option-name {
                font-size: 13px;
            }
            .country-option-flag {
                width: 24px;
                height: 17px;
                background-size: contain;
                background-repeat: no-repeat;
                background-position: left center;
                border-radius: 2px;
                flex-shrink: 0;
            }
            .place-search-badge {
                width: 24px;
                height: 17px;
                display: inline-flex;
                align-items: center;
                justify-content: center;
                flex-shrink: 0;
                line-height: 1;
            }
            .place-search-option-text {
                flex: 1;
                min-width: 0;
            }
            .place-search-option-name {
                font-size: 14px;
                font-weight: 500;
                color: #2c241b;
                white-space: nowrap;
                overflow: hidden;
                text-overflow: ellipsis;
            }
            .place-search-option-subtitle {
                font-size: 12px;
                color: rgba(60, 48, 36, 0.62);
                white-space: nowrap;
                overflow: hidden;
                text-overflow: ellipsis;
            }
            .place-search-type-badge {
                font-size: 11px;
                font-weight: 600;
                color: rgba(60, 48, 36, 0.7);
                background: rgba(60, 48, 36, 0.07);
                border: 1px solid rgba(60, 48, 36, 0.12);
                padding: 2px 7px;
                border-radius: 999px;
                flex-shrink: 0;
                white-space: nowrap;
            }
            .place-search-empty {
                padding: 10px 12px;
                font-size: 13px;
                color: rgba(60, 48, 36, 0.62);
            }
            @media (max-width: 767px), (pointer: coarse) {
                .place-search-input {
                    font-size: 16px;
                }
            }
            #map .leaflet-control-layers {
                position: relative;
                box-sizing: border-box;
                background: rgba(253, 250, 243, 0.92);
                backdrop-filter: blur(6px);
                -webkit-backdrop-filter: blur(6px);
                border: 1px solid rgba(60, 48, 36, 0.18);
                border-radius: 8px;
                box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12);
                color: #2c241b;
                color-scheme: light;
            }
            #map .leaflet-control-layers-toggle {
                width: 38px;
                height: 38px;
                background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='20' height='20' viewBox='0 0 24 24' fill='none' stroke='%232c241b' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpolygon points='12 2 2 7 12 12 22 7 12 2'/%3E%3Cpolyline points='2 17 12 22 22 17'/%3E%3Cpolyline points='2 12 12 17 22 12'/%3E%3C/svg%3E");
                background-size: 20px 20px;
                background-position: center;
                background-repeat: no-repeat;
                border-radius: 7px;
            }
            #map .leaflet-control-layers-toggle:hover,
            #map .leaflet-control-layers-toggle:focus-visible {
                background-color: rgba(60, 48, 36, 0.08);
            }
            .layers-active-badge {
                display: none;
                position: absolute;
                top: -5px;
                right: -5px;
                min-width: 18px;
                height: 18px;
                padding: 0 4px;
                box-sizing: border-box;
                border-radius: 999px;
                background: #7c4a1e;
                color: #fdfaf3;
                font-size: 10px;
                font-weight: 700;
                line-height: 18px;
                text-align: center;
                box-shadow: 0 1px 4px rgba(0, 0, 0, 0.28);
                pointer-events: none;
            }
            .layers-active-badge.has-active {
                display: block;
            }
            #map .leaflet-control-layers-expanded .layers-active-badge {
                display: none;
            }
            #map .leaflet-control-layers-expanded {
                background: rgba(253, 250, 243, 0.96);
                color: #2c241b;
                padding: 8px 12px 8px 10px;
                max-height: calc(100dvh - 110px);
                overflow-y: auto;
            }
            #map .leaflet-control-layers-separator {
                border-top: 1px solid rgba(60, 48, 36, 0.15);
            }
            .leaflet-control-layers-group-header {
                font-weight: 700;
                font-size: 11px;
                text-transform: uppercase;
                letter-spacing: 0.05em;
                color: rgba(60, 48, 36, 0.62);
                margin-top: 8px;
                margin-bottom: 3px;
                padding-top: 6px;
                border-top: 1px solid rgba(60, 48, 36, 0.15);
            }
            .leaflet-control-layers-group-header:first-child {
                margin-top: 0;
                padding-top: 0;
                border-top: none;
            }
            .leaflet-control-layers-overlays label.leaflet-control-layers-disabled {
                opacity: 0.45;
                cursor: not-allowed;
            }
            #map .leaflet-bar {
                background: rgba(253, 250, 243, 0.92);
                backdrop-filter: blur(6px);
                -webkit-backdrop-filter: blur(6px);
                border: 1px solid rgba(60, 48, 36, 0.18);
                border-radius: 8px;
                box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12);
                overflow: hidden;
            }
            #map .leaflet-control-zoom a,
            #map .leaflet-control-zoom a:first-child,
            #map .leaflet-control-zoom a:last-child {
                width: 36px;
                height: 36px;
                background: transparent;
                color: #2c241b;
                border-bottom: 1px solid rgba(60, 48, 36, 0.15);
                border-radius: 0;
                touch-action: manipulation;
            }
            #map .leaflet-control-zoom a:last-child {
                border-bottom: none;
            }
            #map .leaflet-control-zoom a:hover,
            #map .leaflet-control-zoom a:focus-visible {
                background: rgba(60, 48, 36, 0.08);
                color: #2c241b;
            }
            #map .leaflet-control-zoom a.leaflet-disabled {
                color: rgba(60, 48, 36, 0.35);
                background: rgba(60, 48, 36, 0.04);
            }
            #map .leaflet-control-attribution {
                background: rgba(253, 250, 243, 0.88);
                backdrop-filter: blur(4px);
                -webkit-backdrop-filter: blur(4px);
                color: #3c3024;
                border-top: 1px solid rgba(60, 48, 36, 0.15);
                border-left: 1px solid rgba(60, 48, 36, 0.15);
                border-top-left-radius: 6px;
                padding: 1px 7px;
            }
            #map .leaflet-control-attribution a {
                color: #5c3d1e;
            }
            .leaflet-overlay-pane svg path.leaflet-interactive {
                transition: opacity 0.5s ease, fill-opacity 0.5s ease, stroke-opacity 0.5s ease;
            }
            .veldekar-waypoint-icon {
                background: transparent;
                border: none;
            }
            .leaflet-control-mouseposition {
                background: rgba(253, 250, 243, 0.92);
                backdrop-filter: blur(6px);
                -webkit-backdrop-filter: blur(6px);
                border: 1px solid rgba(60, 48, 36, 0.18);
                color: #2c241b;
                padding: 3px 8px;
                border-radius: 6px;
                font: 12px/1.4 ui-monospace, SFMono-Regular, Menlo, monospace;
                box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12);
                pointer-events: auto;
                user-select: text;
            }
            .freeburg-modal-backdrop {
                position: fixed;
                inset: 0;
                background: rgba(0, 0, 0, 0.72);
                z-index: 2000;
                display: none;
                align-items: center;
                justify-content: center;
                padding: 16px;
                box-sizing: border-box;
            }
            .freeburg-modal-backdrop.open {
                display: flex;
            }
            .freeburg-modal {
                background: #f8f4ea;
                color: #1f1f1f;
                border-radius: 10px;
                box-shadow: 0 16px 48px rgba(0, 0, 0, 0.45);
                display: flex;
                flex-direction: column;
                max-width: 92vw;
                max-height: 92vh;
                width: min(92vw, calc(84vh * 576.3 / 933.0 + 32px));
                height: min(92vh, calc(92vw * 933.0 / 576.3 + 52px));
                overflow: hidden;
            }
            .freeburg-modal-header {
                display: flex;
                align-items: center;
                justify-content: space-between;
                padding: 10px 14px;
                border-bottom: 1px solid #dfd6c3;
                background: #efe8d8;
                flex-shrink: 0;
            }
            .freeburg-modal-title {
                font-family: Georgia, 'Times New Roman', serif;
                font-size: 18px;
                font-weight: 700;
                margin: 0;
            }
            .freeburg-modal-close {
                border: none;
                background: transparent;
                color: #333;
                font-size: 20px;
                line-height: 1;
                cursor: pointer;
                padding: 4px 8px;
                border-radius: 4px;
            }
            .freeburg-modal-close:hover {
                background: rgba(0, 0, 0, 0.08);
            }
            .freeburg-modal-body {
                flex: 1;
                min-height: 0;
                padding: 12px 16px 16px;
                display: flex;
                align-items: center;
                justify-content: center;
                box-sizing: border-box;
            }
            .freeburg-modal-body svg {
                width: 100%;
                height: 100%;
                max-width: 100%;
                max-height: 100%;
                display: block;
            }
            .freeburg-modal-loading {
                font-size: 14px;
                color: #555;
            }
            .freeburg-city-hotspot {
                cursor: pointer;
            }
        """.trimIndent()
        document.head?.appendChild(style)
    }

    Main {
        H1(VisuallyHiddenStyle.toAttrs()) {
            Text("Interactive World Map of Veldekar")
        }
        Div(Modifier.id("map").toAttrs())
    }

    LaunchedEffect(Unit) {
        document.title = "Veldekar - Map"
        updateOpenGraphMetadata(
            title = "Veldekar - Interactive World Map",
            description = "Explore the interactive hand-drawn world map of Veldekar, featuring regions, cities, waterways, and travel routes.",
            image = "images/veldekar-map-preview.webp",
            imageWidth = 1200,
            imageHeight = 630,
            imageAlt = "Hand-drawn fantasy world map of Veldekar"
        )
        loadLeafletAndInitializeMap()
    }

    DisposableEffect(ctx) {
        window.asDynamic().__veldekarNavigateHome = {
            ctx.router.navigateTo("/")
        }
        onDispose {
            js("if (window.__veldekarMapCleanup) { window.__veldekarMapCleanup(); delete window.__veldekarMapCleanup; }")
            js("delete window.__veldekarNavigateHome;")
            document.getElementById("map-fullscreen-style")?.remove()
        }
    }
}

private fun preloadResource(href: String, asType: String, crossOrigin: String? = null) {
    val head = document.head ?: return
    val link = document.createElement("link").unsafeCast<org.w3c.dom.HTMLLinkElement>()
    link.rel = "preload"
    link.href = href
    link.setAttribute("as", asType)
    if (crossOrigin != null) {
        link.setAttribute("crossorigin", crossOrigin)
    }
    head.appendChild(link)
}

private fun loadLeafletAndInitializeMap() {
    // Check if Leaflet and map data are already loaded
    val isLeafletReady = js(
        "Boolean(typeof window.L !== 'undefined' && window.L.CountrySelect " +
            "&& window.L.CountrySelect.countries && window.L.CountrySelect.overlays && window.L.CountrySelect.places)"
    ) as Boolean
    if (isLeafletReady) {
        initializeMap()
        return
    }

    val head = document.head ?: return

    // Preload map SVG overlays using fetch + anonymous CORS so they match fetch() in loadSvgIntoRoot().
    preloadResource(BasePath.prependTo("/veldekar-land-cover.svg"), "fetch", crossOrigin = "anonymous")
    preloadResource(BasePath.prependTo("/veldekar-outline.svg"), "fetch", crossOrigin = "anonymous")
    preloadResource(BasePath.prependTo("/veldekar-labels.svg"), "fetch", crossOrigin = "anonymous")

    // Load Leaflet CSS
    val leafletCssLink = document.createElement("link").unsafeCast<org.w3c.dom.HTMLLinkElement>()
    leafletCssLink.rel = "stylesheet"
    leafletCssLink.href = BasePath.prependTo(LeafletConfig.CSS_PATH)
    head.appendChild(leafletCssLink)

    // Download both scripts in parallel while executing strictly in insertion order (async = false):
    // leaflet-global.js -> countries.js -> initializeMap().
    val leafletScript = document.createElement("script").unsafeCast<org.w3c.dom.HTMLScriptElement>()
    leafletScript.async = false
    leafletScript.src = BasePath.prependTo(LeafletConfig.JS_PATH)

    val countriesScript = document.createElement("script").unsafeCast<org.w3c.dom.HTMLScriptElement>()
    countriesScript.async = false
    countriesScript.src = BasePath.prependTo("/leaflet/countries.js")
    countriesScript.onload = {
        initializeMap()
    }

    head.appendChild(leafletScript)
    head.appendChild(countriesScript)
}

@Suppress("LongMethod")
private fun initializeMap() {
    if (document.getElementById("map") == null) return
    val basePath = BasePath.value.dropLast(1) // Remove trailing slash for consistency
    // veldekar.geojson and veldekar-*.svg use [x, y] in 7200x4861 pixel space (top-left origin).
    // new L.GeoJSON(...) swaps GeoJSON [x, y] to Leaflet LatLng automatically, whereas direct Leaflet
    // calls (new L.Marker([y, x]), new L.CircleMarker([city.y, city.x]), bounds = [[y1, x1], [y2, x2]]) take [y, x].
    // language=javascript
    val initScript = """
        (function() {
        if (window.__veldekarMapCleanup) {
            window.__veldekarMapCleanup();
        }
        var basePath = '$basePath';
        var isDisposed = false;
        class CRSPixel extends L.SimpleCRS {
            static transformation = new L.Transformation(1, 0, 1, 0);
        }

        // Leaflet 2.0.0-beta.6 ImageOverlay._reset()/_animateZoom() assume negative-Y projection where
        // getNorthWest() maps to min.y; normalize bounds for positive-Y CRSPixel.
        function resetPixelOverlay() {
            var image = this._image;
            var clip = this._clip;
            var map = this._map;
            var p1 = map.latLngToLayerPoint(this._bounds.getNorthWest());
            var p2 = map.latLngToLayerPoint(this._bounds.getSouthEast());
            var snap = function(pt) {
                return map._snapLayerPoint ? map._snapLayerPoint(pt) : pt.round();
            };
            var bounds = new L.Bounds(snap(p1), snap(p2));
            var min = bounds.min;
            var max = bounds.max;
            var size = map.getSize();
            var padding = this.options.padding != null ? this.options.padding : 0.5;
            var viewMin = map.containerPointToLayerPoint(size.multiplyBy(-padding)).round();
            var viewMax = viewMin.add(size.multiplyBy(1 + 2 * padding)).round();
            var clipMin = new L.Point(Math.max(min.x, viewMin.x), Math.max(min.y, viewMin.y));
            var clipMax = new L.Point(Math.min(max.x, viewMax.x), Math.min(max.y, viewMax.y));

            L.DomUtil.setPosition(clip, clipMin);
            clip.style.width = Math.max(0, clipMax.x - clipMin.x) + 'px';
            clip.style.height = Math.max(0, clipMax.y - clipMin.y) + 'px';

            L.DomUtil.setPosition(image, min.subtract(clipMin), true);
            image.style.width = (max.x - min.x) + 'px';
            image.style.height = (max.y - min.y) + 'px';
        }

        function animateZoomPixelOverlay(e) {
            var scale = this._map.getZoomScale(e.zoom);
            var p1 = this._map._latLngToNewLayerPoint(this._bounds.getNorthWest(), e.zoom, e.center);
            var p2 = this._map._latLngToNewLayerPoint(this._bounds.getSouthEast(), e.zoom, e.center);
            var offset = new L.Bounds(p1, p2).min;

            L.DomUtil.setTransform(
                this._clip,
                offset.subtract(L.DomUtil.getPosition(this._image).multiplyBy(scale)),
                scale
            );
        }

        class PixelImageOverlay extends L.ImageOverlay {
            _reset() {
                if (!this._clip) {
                    return super._reset();
                }
                resetPixelOverlay.call(this);
            }

            _animateZoom(e) {
                if (!this._clip) {
                    return super._animateZoom(e);
                }
                animateZoomPixelOverlay.call(this, e);
            }
        }

        class PixelSVGOverlay extends L.SVGOverlay {
            _reset() {
                if (!this._clip) {
                    return super._reset();
                }
                resetPixelOverlay.call(this);
            }

            _animateZoom(e) {
                if (!this._clip) {
                    return super._animateZoom(e);
                }
                animateZoomPixelOverlay.call(this, e);
            }
        }

        var map = new L.LeafletMap('map', {
            crs: CRSPixel,
            center: [2300, 1700],
            zoom: -1,
            minZoom: -3,
            maxZoom: 4,
            maxBounds: [[6,309],[4860,6799]],
            zoomControl: false
        });
        new L.ZoomControl({ position: 'bottomright' }).addTo(map);
        if (map.attributionControl) {
            map.attributionControl.addAttribution('Veldekar');
        }

        var veldekarBounds = [[0,0],[4861,7200]];
        var veldekarTileLayer = new L.TileLayer(basePath + '/worldTiles/{z}/{x}/{y}.webp', {
            tileSize: 1200,
            minZoom: -3,
            maxNativeZoom: 0,
            maxZoom: 4,
            bounds: veldekarBounds
        });

        var outlineSvgRoot = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
        outlineSvgRoot.setAttribute('xmlns', 'http://www.w3.org/2000/svg');
        outlineSvgRoot.setAttribute('viewBox', '0 0 7200 4861');
        var worldOutlineLayer = new PixelSVGOverlay(outlineSvgRoot, veldekarBounds);

        var landCoverSvgRoot = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
        landCoverSvgRoot.setAttribute('xmlns', 'http://www.w3.org/2000/svg');
        landCoverSvgRoot.setAttribute('viewBox', '0 0 7200 4861');
        landCoverSvgRoot.style.pointerEvents = 'none';
        var worldLandCoverLayer = new PixelSVGOverlay(landCoverSvgRoot, veldekarBounds);

        var labelsSvgRoot = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
        labelsSvgRoot.setAttribute('xmlns', 'http://www.w3.org/2000/svg');
        labelsSvgRoot.setAttribute('viewBox', '0 0 7200 4861');
        labelsSvgRoot.style.pointerEvents = 'none';
        var worldLabelsLayer = new PixelSVGOverlay(labelsSvgRoot, veldekarBounds);

        var worldVectorGroup = new L.LayerGroup([worldOutlineLayer, worldLandCoverLayer, worldLabelsLayer]);
        worldVectorGroup.addTo(map);

        function updateMapBackground() {
            if (isDisposed) return;
            var mapEl = document.getElementById('map');
            if (mapEl) {
                mapEl.style.background = map.hasLayer(worldVectorGroup) ? '#c2e0ff' : '';
            }
        }

        function loadSvgIntoRoot(url, targetRoot, onDone) {
            fetch(url)
                .then(function(r) { return r.text(); })
                .then(function(svgText) {
                    if (isDisposed) return;
                    var parser = new DOMParser();
                    var svgDoc = parser.parseFromString(svgText, 'image/svg+xml');
                    Array.from(svgDoc.documentElement.childNodes).forEach(function(node) {
                        targetRoot.appendChild(document.importNode(node, true));
                    });
                    if (onDone) { onDone(); }
                });
        }

        loadSvgIntoRoot(basePath + '/veldekar-outline.svg', outlineSvgRoot);
        loadSvgIntoRoot(basePath + '/veldekar-land-cover.svg', landCoverSvgRoot);
        loadSvgIntoRoot(basePath + '/veldekar-labels.svg', labelsSvgRoot, function() {
            var freeburgLabel = labelsSvgRoot.querySelector('#city-freeburg');
            if (freeburgLabel) {
                freeburgLabel.style.cursor = 'pointer';
                freeburgLabel.addEventListener('click', function(e) {
                    e.stopPropagation();
                    openFreeburgModal();
                });
                updateWorldVectorVisibility();
            }
        });

        var zoneTileLayer = new L.TileLayer(basePath + '/zoneTiles/{z}/{x}/{y}.webp', {
            tileSize: 1200,
            minZoom: 0,
            maxNativeZoom: 1,
            maxZoom: 4,
            bounds: veldekarBounds
        });

        var layerControl = null;
        var updateLayersBadge = function() {};

        function normalizeLayerKey(str) {
            return str.trim().toLowerCase()
                .normalize('NFD').replace(/[\u0300-\u036f]/g, '')
                .replace(/['’]/g, '')
                .replace(/[^a-z0-9]+/g, '-')
                .replace(/^-+|-+$/g, '');
        }

        var layerAliasMap = {
            'shards': 'shards-of-concar',
            'bastion': 'freeburg-bastion',
            'tiles': 'original-tiles',
            'vector': 'vector-map'
        };

        function resolveLayerSlug(str) {
            var slug = normalizeLayerKey(str);
            return layerAliasMap[slug] || slug;
        }

        var urlLayerOverrides = {};
        (function() {
            var params = new URLSearchParams(window.location.search);
            var enableList = params.getAll('enable');
            enableList.forEach(function(val) {
                val.split(',').forEach(function(item) {
                    var slug = resolveLayerSlug(item);
                    if (slug) { urlLayerOverrides[slug] = true; }
                });
            });
            var disableList = params.getAll('disable');
            disableList.forEach(function(val) {
                val.split(',').forEach(function(item) {
                    var slug = resolveLayerSlug(item);
                    if (slug) { urlLayerOverrides[slug] = false; }
                });
            });
            params.forEach(function(val, key) {
                var normKey = normalizeLayerKey(key);
                if (
                    normKey === 'country' ||
                    normKey === 'city' ||
                    normKey === 'place' ||
                    normKey === 'q' ||
                    normKey === 'search' ||
                    normKey === 'enable' ||
                    normKey === 'disable'
                ) {
                    return;
                }
                var slug = resolveLayerSlug(key);
                var v = val.trim().toLowerCase();
                if (v === '' || v === '1' || v === 'true' || v === 'on' || v === 'yes' || v === 'enable' || v === 'enabled') {
                    urlLayerOverrides[slug] = true;
                } else if (v === '0' || v === 'false' || v === 'off' || v === 'no' || v === 'disable' || v === 'disabled') {
                    urlLayerOverrides[slug] = false;
                }
            });
        })();

        function getLayerQueryOverride(layerName) {
            var slug = resolveLayerSlug(layerName);
            return Object.prototype.hasOwnProperty.call(urlLayerOverrides, slug) ? urlLayerOverrides[slug] : null;
        }

        function updateWorldVectorVisibility() {
            if (isDisposed) return;
            var zoneVisible = map.hasLayer(zoneTileLayer) && map.getZoom() >= 0;
            var opacity = zoneVisible ? 0 : 1;
            worldOutlineLayer.setOpacity(opacity);
            worldLandCoverLayer.setOpacity(opacity);
            worldLabelsLayer.setOpacity(opacity);
            outlineSvgRoot.style.pointerEvents = zoneVisible ? 'none' : '';
            var freeburgLabel = labelsSvgRoot.querySelector('#city-freeburg');
            if (freeburgLabel) {
                freeburgLabel.style.pointerEvents = (map.hasLayer(worldVectorGroup) && !zoneVisible) ? 'all' : 'none';
            }
            if (layerControl && layerControl._map) {
                layerControl._checkDisabledLayers();
            }
        }

        map.on('baselayerchange', function() {
            updateMapBackground();
            updateWorldVectorVisibility();
        });

        map.on('layeradd layerremove', function(e) {
            if (e.layer === worldVectorGroup || e.layer === veldekarTileLayer) {
                updateMapBackground();
                updateWorldVectorVisibility();
            } else if (e.layer === zoneTileLayer) {
                updateWorldVectorVisibility();
            }
            updateLayersBadge();
        });

        map.on('zoomend', function() {
            updateWorldVectorVisibility();
        });
        updateWorldVectorVisibility();

        var d5YbrallanBounds = [[3785,5341],[4026,5582]]
        var d5YbrallanImage = new PixelImageOverlay(basePath + '/local-maps/d5-ybrallan-area.webp', d5YbrallanBounds)

        var zedjZoneMapBounds = [[3149,5092],[3398,5341]]
        var zedjZoneMapImage = new PixelImageOverlay(basePath + '/local-maps/zedj-area-map.webp', zedjZoneMapBounds)

        var vorsDesertZoneMapBounds = [[2864,5695],[3113,5944]]
        var vorsDesertZoneMapImage = new PixelImageOverlay(basePath + '/local-maps/southwestern-vors-desert.webp', vorsDesertZoneMapBounds)

        var seshissZoneMapBounds = [[1078,3714],[1302,3938]]
        var seshissZoneMapImage = new PixelImageOverlay(basePath + '/local-maps/seshiss-area-map.webp', seshissZoneMapBounds)

        var freeburgModalBackdrop = null;
        var freeburgModalBody = null;
        var freeburgTooltip = null;
        var freeburgSvgLoaded = false;
        var freeburgSvgLoading = false;
        var onFreeburgKeyDown = null;
        var onPlaceSearchClick = null;
        var onPlaceSearchKeyDown = null;

        function ensureFreeburgModal() {
            if (freeburgModalBackdrop) {
                return;
            }
            freeburgTooltip = document.createElement('div');
            freeburgTooltip.style.cssText = 'position:fixed;background:rgba(0,0,0,0.8);color:white;padding:4px 8px;border-radius:4px;font-size:13px;pointer-events:none;display:none;z-index:2100;white-space:nowrap;';
            document.body.appendChild(freeburgTooltip);

            freeburgModalBackdrop = document.createElement('div');
            freeburgModalBackdrop.className = 'freeburg-modal-backdrop';
            freeburgModalBackdrop.setAttribute('role', 'dialog');
            freeburgModalBackdrop.setAttribute('aria-modal', 'true');
            freeburgModalBackdrop.setAttribute('aria-label', 'Freeburg City Map');

            var modal = document.createElement('div');
            modal.className = 'freeburg-modal';

            var header = document.createElement('div');
            header.className = 'freeburg-modal-header';

            var title = document.createElement('h2');
            title.className = 'freeburg-modal-title';
            title.textContent = 'Freeburg';

            var closeBtn = document.createElement('button');
            closeBtn.type = 'button';
            closeBtn.className = 'freeburg-modal-close';
            closeBtn.innerHTML = '✕';
            closeBtn.setAttribute('aria-label', 'Close Freeburg city map');
            closeBtn.addEventListener('click', closeFreeburgModal);

            header.appendChild(title);
            header.appendChild(closeBtn);

            freeburgModalBody = document.createElement('div');
            freeburgModalBody.className = 'freeburg-modal-body';
            freeburgModalBody.innerHTML = '<div class="freeburg-modal-loading">Loading Freeburg map…</div>';

            modal.appendChild(header);
            modal.appendChild(freeburgModalBody);
            freeburgModalBackdrop.appendChild(modal);
            document.body.appendChild(freeburgModalBackdrop);

            ['wheel', 'pointerdown', 'mousedown', 'touchstart', 'dblclick'].forEach(function(evtName) {
                freeburgModalBackdrop.addEventListener(evtName, function(e) {
                    e.stopPropagation();
                });
            });

            freeburgModalBackdrop.addEventListener('click', function(e) {
                if (e.target === freeburgModalBackdrop) {
                    closeFreeburgModal();
                }
            });

            onFreeburgKeyDown = function(e) {
                if (e.key === 'Escape' && freeburgModalBackdrop && freeburgModalBackdrop.classList.contains('open')) {
                    closeFreeburgModal();
                }
            };
            document.addEventListener('keydown', onFreeburgKeyDown);
        }

        function loadFreeburgSvgIntoModal() {
            if (freeburgSvgLoaded || freeburgSvgLoading) {
                return;
            }
            freeburgSvgLoading = true;
            fetch(basePath + '/local-maps/freeburg.svg')
                .then(function(r) { return r.text(); })
                .then(function(svgText) {
                    if (isDisposed) return;
                    var parser = new DOMParser();
                    var svgDoc = parser.parseFromString(svgText, 'image/svg+xml');
                    var svgEl = document.importNode(svgDoc.documentElement, true);
                    svgEl.removeAttribute('width');
                    svgEl.removeAttribute('height');
                    svgEl.setAttribute('preserveAspectRatio', 'xMidYMid meet');

                    svgEl.querySelectorAll('g > title').forEach(function(titleEl) {
                        var g = titleEl.parentElement;
                        var text = titleEl.textContent.trim();
                        titleEl.remove();
                        g.style.pointerEvents = 'all';
                        g.style.cursor = 'help';
                        g.addEventListener('mouseover', function(e) {
                            freeburgTooltip.textContent = text;
                            freeburgTooltip.style.display = 'block';
                            freeburgTooltip.style.left = (e.clientX + 14) + 'px';
                            freeburgTooltip.style.top = (e.clientY - 30) + 'px';
                            e.stopPropagation();
                        });
                        g.addEventListener('mousemove', function(e) {
                            freeburgTooltip.style.left = (e.clientX + 14) + 'px';
                            freeburgTooltip.style.top = (e.clientY - 30) + 'px';
                        });
                        g.addEventListener('mouseout', function() {
                            freeburgTooltip.style.display = 'none';
                        });
                    });

                    freeburgModalBody.innerHTML = '';
                    freeburgModalBody.appendChild(svgEl);
                    freeburgSvgLoaded = true;
                    freeburgSvgLoading = false;
                })
                .catch(function() {
                    if (isDisposed) return;
                    freeburgModalBody.innerHTML = '<div class="freeburg-modal-loading">Unable to load Freeburg map.</div>';
                    freeburgSvgLoading = false;
                });
        }

        function openFreeburgModal() {
            ensureFreeburgModal();
            freeburgModalBackdrop.classList.add('open');
            loadFreeburgSvgIntoModal();
        }

        function closeFreeburgModal() {
            if (freeburgModalBackdrop) {
                freeburgModalBackdrop.classList.remove('open');
            }
            if (freeburgTooltip) {
                freeburgTooltip.style.display = 'none';
            }
        }

        var freeburgCityCoords = (L.CountrySelect && L.CountrySelect.cities && L.CountrySelect.cities['Freeburg'])
            ? [L.CountrySelect.cities['Freeburg'].y, L.CountrySelect.cities['Freeburg'].x]
            : [1672.0, 1628.0];
        var freeburgHotspot = new L.CircleMarker(freeburgCityCoords, {
            radius: 18,
            color: 'transparent',
            weight: 0,
            fillColor: '#ffffff',
            fillOpacity: 0,
            className: 'freeburg-city-hotspot'
        }).addTo(map);
        freeburgHotspot.bindTooltip('Click to open Freeburg city map', {
            direction: 'top',
            offset: [0, -10]
        });
        freeburgHotspot.on('click', function() {
            openFreeburgModal();
        });

        function createWaypointIcon(iconType) {
            if (iconType === 'shard' || iconType === 'shard_moved') {
                var isMoved = iconType === 'shard_moved';
                var fillMain = isMoved ? '#cbd5e1' : '#f59e0b';
                var strokeMain = isMoved ? '#475569' : '#78350f';
                var crackCol = isMoved ? '#64748b' : '#38bdf8';
                var dashAttr = isMoved ? ' stroke-dasharray="3 2"' : '';
                var opAttr = isMoved ? ' opacity="0.65"' : '';
                return new L.DivIcon({
                    className: 'veldekar-waypoint-icon',
                    iconSize: [28, 32],
                    iconAnchor: [14, 16],
                    popupAnchor: [0, -14],
                    html: '<svg xmlns="http://www.w3.org/2000/svg" width="28" height="32" viewBox="0 0 28 32"' + opAttr + '>' +
                        '<path d="M14 2L25 6v8c0 7.5-4.7 13.7-11 16C7.7 27.7 3 21.5 3 14V6l11-4z" fill="' + fillMain + '" stroke="' + strokeMain + '" stroke-width="2" stroke-linejoin="round"' + dashAttr + '/>' +
                        '<path d="M14 3l-2.5 8 4.5 4-3 7 2 6M8 10l3.5 1.5M20 12l-4 3" fill="none" stroke="' + crackCol + '" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>' +
                        '</svg>'
                });
            }
            if (iconType === 'bastion') {
                return new L.DivIcon({
                    className: 'veldekar-waypoint-icon',
                    iconSize: [28, 28],
                    iconAnchor: [14, 14],
                    popupAnchor: [0, -12],
                    html: '<svg xmlns="http://www.w3.org/2000/svg" width="28" height="28" viewBox="0 0 28 28">' +
                        '<path d="M3 14L14 5l11 9v10H3V14z" fill="#e7d7b8" stroke="#3f2d1d" stroke-width="2" stroke-linejoin="round"/>' +
                        '<rect x="17" y="4" width="5" height="9" fill="#cbb792" stroke="#3f2d1d" stroke-width="1.6"/>' +
                        '<path d="M16 4h7l-3.5-3L16 4z" fill="#8c3b2b" stroke="#3f2d1d" stroke-width="1.4" stroke-linejoin="round"/>' +
                        '<rect x="11" y="17" width="6" height="7" rx="1" fill="#5c3d28"/>' +
                        '</svg>'
                });
            }
            return null;
        }

        var baseLayers = {
            "Vector": worldVectorGroup,
            "Hand-drawn": veldekarTileLayer
        };

        var overlays = {
            "Hand-drawn": zoneTileLayer,
            "Seshiss": seshissZoneMapImage,
            "Vor's Desert": vorsDesertZoneMapImage,
            "Zedj": zedjZoneMapImage,
            "D5 Ybrallan": d5YbrallanImage
        };
        if (L.CountrySelect && L.CountrySelect.overlays) {
            Object.keys(L.CountrySelect.overlays).forEach(function(layerName) {
                var geoLayer = new L.GeoJSON(L.CountrySelect.overlays[layerName], {
                    style: function(feature) {
                        var props = feature.properties || {};
                        return {
                            color: props.color || 'pink',
                            weight: 3,
                            dashArray: props.dashArray || null
                        };
                    },
                    pointToLayer: function(feature, latlng) {
                        var props = feature.properties || {};
                        var iconType = props.icon;
                        var customIcon = iconType ? createWaypointIcon(iconType) : null;
                        var label = props.name || props.popup || props.layer || 'Map waypoint';
                        var opts = { title: label, alt: label };
                        if (customIcon) {
                            opts.icon = customIcon;
                        }
                        return new L.Marker(latlng, opts);
                    },
                    onEachFeature: function(feature, layer) {
                        var props = feature.properties || {};
                        if (props.popup) {
                            layer.bindPopup(props.popup, { autoClose: false });
                        }
                        var label = props.name || props.popup || props.layer;
                        if (label && layer.on) {
                            layer.on('add', function() {
                                var el = layer.getElement && layer.getElement();
                                if (el) {
                                    el.setAttribute('aria-label', label);
                                }
                            });
                        }
                    }
                });
                overlays[layerName] = geoLayer;
                if (layerName === 'Freeburg Bastion') {
                    geoLayer.addTo(map);
                }
            });
        }
        zoneTileLayer.addTo(map);

        // Apply URL query parameter overrides for base map and overlay layers
        (function() {
            var tilesOverride = getLayerQueryOverride('Original Tiles');
            var vectorOverride = getLayerQueryOverride('Vector Map');
            if (tilesOverride === true || (vectorOverride === false && tilesOverride !== false)) {
                if (map.hasLayer(worldVectorGroup)) {
                    map.removeLayer(worldVectorGroup);
                }
                if (!map.hasLayer(veldekarTileLayer)) {
                    map.addLayer(veldekarTileLayer);
                }
            }
            Object.keys(overlays).forEach(function(layerName) {
                var layer = overlays[layerName];
                var override = layer === zoneTileLayer ? getLayerQueryOverride('Zone') : null;
                if (override === null) {
                    override = getLayerQueryOverride(layerName);
                }
                if (override === true && !map.hasLayer(layer)) {
                    map.addLayer(layer);
                } else if (override === false && map.hasLayer(layer)) {
                    map.removeLayer(layer);
                }
            });
            updateMapBackground();
            updateWorldVectorVisibility();
            if (getLayerQueryOverride('Freeburg') === true) {
                openFreeburgModal();
            }
        })();

        var PLACE_CATEGORY_ORDER = {
            country: 0,
            free_city: 1,
            capital: 2,
            city: 3,
            terrain: 4,
            island: 5,
            lake: 6,
            river: 7,
            ocean: 8
        };

        function resolveIconUrl(iconPath) {
            return iconPath.startsWith('/') ? basePath + iconPath : iconPath;
        }

        function normalizeSearch(str) {
            return String(str || '')
                .toLowerCase()
                .normalize('NFD').replace(/[\u0300-\u036f]/g, '')
                .replace(/['’]/g, '')
                .replace(/[^a-z0-9]+/g, ' ')
                .trim();
        }

        var indexedPlaces = (Array.isArray(L.CountrySelect && L.CountrySelect.places) ? L.CountrySelect.places : []).map(function(place) {
            var normName = normalizeSearch(place.name);
            var normSubtitle = normalizeSearch(place.subtitle);
            var normCountry = normalizeSearch(place.country || '');
            var normCategory = normalizeSearch((place.category || '').replace(/_/g, ' '));
            var rawAliases = Array.isArray(place.searchTerms) ? place.searchTerms : [];
            var normAliases = rawAliases.map(normalizeSearch).filter(Boolean);
            var allParts = [normName, normSubtitle, normCountry, normCategory].concat(normAliases);
            if (place.category === 'terrain') {
                allParts.push('region');
            }
            allParts = allParts.filter(Boolean);
            return {
                place: place,
                normName: normName,
                nameWords: normName ? normName.split(' ') : [],
                normSubtitle: normSubtitle,
                normAliases: normAliases,
                allText: allParts.join(' '),
                catOrder: Object.prototype.hasOwnProperty.call(PLACE_CATEGORY_ORDER, place.category)
                    ? PLACE_CATEGORY_ORDER[place.category]
                    : 99
            };
        });

        var countryPlaces = indexedPlaces
            .map(function(entry) { return entry.place; })
            .filter(function(place) { return place.category === 'country' || place.category === 'free_city'; })
            .sort(function(a, b) { return a.name.localeCompare(b.name); });

        function searchIndexedPlaces(rawQuery) {
            var normQuery = normalizeSearch(rawQuery);
            if (!normQuery) {
                return [];
            }
            var tokens = normQuery.split(' ').filter(Boolean);
            var matches = [];
            for (var i = 0; i < indexedPlaces.length; i++) {
                var entry = indexedPlaces[i];
                var allMatched = true;
                for (var t = 0; t < tokens.length; t++) {
                    if (entry.allText.indexOf(tokens[t]) === -1) {
                        allMatched = false;
                        break;
                    }
                }
                if (!allMatched) {
                    continue;
                }
                var score = 6;
                var nameOrAliasText = [entry.normName].concat(entry.normAliases).filter(Boolean).join(' ');
                var allInNameOrAlias = tokens.every(function(tok) {
                    return nameOrAliasText.indexOf(tok) !== -1;
                });
                if (entry.normName === normQuery) {
                    score = 0;
                } else if (entry.normAliases.indexOf(normQuery) !== -1) {
                    score = 1;
                } else if (entry.normName.indexOf(normQuery) === 0) {
                    score = 2;
                } else if (entry.nameWords.some(function(w) { return w.indexOf(normQuery) === 0; })) {
                    score = 3;
                } else if (allInNameOrAlias) {
                    score = 4;
                } else if (entry.normName.indexOf(normQuery) !== -1) {
                    score = 5;
                }
                matches.push({ entry: entry, score: score });
            }
            matches.sort(function(a, b) {
                if (a.score !== b.score) return a.score - b.score;
                if (a.entry.catOrder !== b.entry.catOrder) return a.entry.catOrder - b.entry.catOrder;
                return a.entry.place.name.localeCompare(b.entry.place.name);
            });
            return matches.map(function(m) { return m.entry.place; });
        }

        function findPlaceForQuery(rawQuery) {
            var normQuery = normalizeSearch(rawQuery);
            if (!normQuery) return null;
            var exact = indexedPlaces.find(function(entry) {
                return entry.normName === normQuery;
            });
            if (exact) return exact.place;
            var aliasMatch = indexedPlaces.find(function(entry) {
                return entry.normAliases.indexOf(normQuery) !== -1;
            });
            if (aliasMatch) return aliasMatch.place;
            return null;
        }

        var highlightFadeTimeout = null;
        var highlightClearTimeout = null;
        var activeCountryLayer = null;
        var activePlaceMarkers = [];
        var closePlaceSearchDropdownCallback = null;
        var setPlaceSearchInputCallback = null;

        function clearActivePlaceMarkers() {
            while (activePlaceMarkers.length > 0) {
                map.removeLayer(activePlaceMarkers.pop());
            }
        }

        function clearUrlLocationParams() {
            var url = new URL(window.location.href);
            var paramsToDelete = ['country', 'city', 'place', 'q', 'search'];
            var changed = false;
            paramsToDelete.forEach(function(param) {
                if (url.searchParams.has(param)) {
                    url.searchParams.delete(param);
                    changed = true;
                }
            });
            if (changed) {
                var remaining = url.searchParams.toString();
                var cleanUrl = url.pathname + (remaining ? '?' + remaining : '') + url.hash;
                window.history.replaceState({}, '', cleanUrl);
            }
        }

        function cancelHighlightTimers() {
            if (highlightFadeTimeout !== null) {
                clearTimeout(highlightFadeTimeout);
                highlightFadeTimeout = null;
            }
            if (highlightClearTimeout !== null) {
                clearTimeout(highlightClearTimeout);
                highlightClearTimeout = null;
            }
        }

        function clearActiveHighlights() {
            cancelHighlightTimers();
            if (activeCountryLayer != null) {
                map.removeLayer(activeCountryLayer);
                activeCountryLayer = null;
            }
            clearActivePlaceMarkers();
            clearUrlLocationParams();
        }

        function scheduleClearHighlight() {
            cancelHighlightTimers();
            highlightFadeTimeout = setTimeout(function() {
                if (activeCountryLayer != null) {
                    activeCountryLayer.setStyle({ opacity: 0, fillOpacity: 0 });
                }
                activePlaceMarkers.forEach(function(marker) {
                    marker.setStyle({ opacity: 0, fillOpacity: 0 });
                });
                highlightFadeTimeout = null;
            }, 2500);
            highlightClearTimeout = setTimeout(function() {
                clearActiveHighlights();
            }, 3000);
        }

        function selectPlace(place) {
            if (!place) return;
            cancelHighlightTimers();
            if (activeCountryLayer != null) {
                map.removeLayer(activeCountryLayer);
                activeCountryLayer = null;
            }
            clearActivePlaceMarkers();

            var countriesMap = L.CountrySelect && L.CountrySelect.countries ? L.CountrySelect.countries : null;
            if (place.category === 'country') {
                var countryKey = place.country || place.name;
                var countryFeature = countriesMap ? countriesMap[countryKey] : null;
                if (countryFeature) {
                    var countryLayer = new L.GeoJSON(countryFeature);
                    activeCountryLayer = countryLayer;
                    map.addLayer(countryLayer);
                    map.fitBounds(countryLayer.getBounds(), { maxZoom: 0 });
                    scheduleClearHighlight();
                }
                return;
            }

            if (place.category === 'free_city') {
                var freeCityKey = place.country || place.name;
                var freeCityFeature = countriesMap ? countriesMap[freeCityKey] : null;
                if (freeCityFeature) {
                    var freeCityLayer = new L.GeoJSON(freeCityFeature);
                    activeCountryLayer = freeCityLayer;
                    map.addLayer(freeCityLayer);
                }
                map.setView([place.y, place.x], 1);
                scheduleClearHighlight();
                return;
            }

            if (Array.isArray(place.points) && place.points.length > 1 && Array.isArray(place.bounds)) {
                place.points.forEach(function(pt) {
                    var marker = new L.CircleMarker([pt.y, pt.x], {
                        radius: 24,
                        color: '#3388ff',
                        weight: 3,
                        fillColor: '#3388ff',
                        fillOpacity: 0.25
                    }).addTo(map);
                    activePlaceMarkers.push(marker);
                });
                map.fitBounds(
                    [[place.bounds[1], place.bounds[0]], [place.bounds[3], place.bounds[2]]],
                    { maxZoom: 0, padding: [80, 80] }
                );
                scheduleClearHighlight();
                return;
            }

            var isSettlement = place.category === 'capital' || place.category === 'city';
            var isOcean = place.category === 'ocean';
            var radius = isSettlement ? 18 : (isOcean ? 34 : 24);
            var targetZoom = isSettlement ? 1 : (isOcean ? -1 : 0);
            var singleMarker = new L.CircleMarker([place.y, place.x], {
                radius: radius,
                color: '#3388ff',
                weight: 3,
                fillColor: '#3388ff',
                fillOpacity: 0.25
            }).addTo(map);
            activePlaceMarkers.push(singleMarker);
            map.setView([place.y, place.x], targetZoom);
            scheduleClearHighlight();
        }

        function createPlaceIconElement(place) {
            if ((place.category === 'country' || place.category === 'free_city') && place.flag) {
                var flagDiv = document.createElement('div');
                flagDiv.className = 'country-option-flag';
                flagDiv.style.backgroundImage = 'url(' + resolveIconUrl(place.flag) + ')';
                return flagDiv;
            }
            var badge = document.createElement('span');
            badge.className = 'place-search-badge';
            badge.setAttribute('aria-hidden', 'true');
            if (place.category === 'capital') {
                badge.textContent = '★';
                badge.style.color = '#b45309';
                badge.style.fontSize = '15px';
            } else if (place.category === 'city') {
                badge.innerHTML = '<svg viewBox="0 0 20 20" width="16" height="16" fill="none">' +
                    '<circle cx="10" cy="10" r="7" fill="#f4ebd0" stroke="#1f1f1f" stroke-width="2"/>' +
                    '<circle cx="10" cy="10" r="2.5" fill="#1f1f1f"/></svg>';
            } else if (place.category === 'ocean' || place.category === 'lake' || place.category === 'river') {
                badge.innerHTML = '<svg viewBox="0 0 20 20" width="16" height="16" fill="none">' +
                    '<path d="M2 7c2.5-2.5 5.5 2.5 8 0s5.5 2.5 8 0M2 13c2.5-2.5 5.5 2.5 8 0s5.5 2.5 8 0" ' +
                    'stroke="#1b4980" stroke-width="2" stroke-linecap="round"/></svg>';
            } else {
                badge.innerHTML = '<svg viewBox="0 0 20 20" width="16" height="16" fill="none">' +
                    '<path d="M2 16L8 5l3.5 6 2-3L18 16H2z" fill="#e7d7b8" stroke="#3b2f20" stroke-width="1.8" stroke-linejoin="round"/></svg>';
            }
            return badge;
        }

        function getPlaceTypeBadge(place) {
            var badges = {
                country: 'Country',
                free_city: 'Free City',
                capital: 'Capital',
                city: 'City',
                terrain: 'Region',
                island: 'Island',
                lake: 'Lake',
                river: 'River',
                ocean: 'Ocean'
            };
            return Object.prototype.hasOwnProperty.call(badges, place.category)
                ? badges[place.category]
                : (place.subtitle || 'Place');
        }

        // Unified top-left bar: [ <- shield | search places & countries... v/x ]
        class PlaceSearchControl extends L.Control {
            static defaultOptions = { position: 'topleft' };
            onAdd() {
                var homeHref = basePath + '/';
                var wrapper = L.DomUtil.create('div', 'leaflet-control-place-search');
                var searchContainer = L.DomUtil.create('div', 'place-search-container', wrapper);
                var bar = L.DomUtil.create('div', 'map-search-bar', searchContainer);

                var homeLink = document.createElement('a');
                homeLink.className = 'map-home-link';
                homeLink.href = homeHref;
                homeLink.title = 'Back to Veldekar';
                homeLink.setAttribute('aria-label', 'Back to Veldekar home page');
                homeLink.innerHTML =
                    '<svg viewBox="0 0 16 16" width="15" height="15" fill="none" aria-hidden="true">' +
                    '<path d="M12.5 8H3.5M7.5 4L3.5 8l4 4" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>' +
                    '<img class="map-home-emblem" src="' + basePath + '/favicon.svg" alt="" width="18" height="18" aria-hidden="true">';
                bar.appendChild(homeLink);

                var inputWrap = L.DomUtil.create('div', 'place-search-input-wrap', bar);
                var searchIcon = document.createElement('span');
                searchIcon.className = 'place-search-icon';
                searchIcon.setAttribute('aria-hidden', 'true');
                searchIcon.innerHTML = '<svg viewBox="0 0 20 20" width="14" height="14" fill="none">' +
                    '<circle cx="9" cy="9" r="6" stroke="currentColor" stroke-width="2"/>' +
                    '<path d="M13.5 13.5L18 18" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>';
                inputWrap.appendChild(searchIcon);

                var input = document.createElement('input');
                input.type = 'text';
                input.id = 'place-search-input';
                input.className = 'place-search-input';
                input.placeholder = 'Search places & countries...';
                input.autocomplete = 'off';
                input.spellcheck = false;
                input.setAttribute('role', 'combobox');
                input.setAttribute('aria-label', 'Search places and countries');
                input.setAttribute('aria-expanded', 'false');
                input.setAttribute('aria-autocomplete', 'list');
                input.setAttribute('aria-controls', 'place-search-listbox');
                inputWrap.appendChild(input);

                var chevronBtn = document.createElement('button');
                chevronBtn.type = 'button';
                chevronBtn.className = 'place-search-chevron';
                chevronBtn.setAttribute('aria-label', 'Toggle countries list');
                chevronBtn.tabIndex = -1;
                chevronBtn.innerHTML = '<svg viewBox="0 0 16 16" width="12" height="12" fill="none" aria-hidden="true">' +
                    '<path d="M3.5 6L8 10.5L12.5 6" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>';
                inputWrap.appendChild(chevronBtn);

                var clearBtn = document.createElement('button');
                clearBtn.type = 'button';
                clearBtn.className = 'place-search-clear';
                clearBtn.setAttribute('aria-label', 'Clear search');
                clearBtn.innerHTML = '<svg viewBox="0 0 16 16" width="12" height="12" fill="none" aria-hidden="true">' +
                    '<path d="M4 4l8 8M12 4l-8 8" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>';
                clearBtn.style.display = 'none';
                inputWrap.appendChild(clearBtn);

                var listbox = document.createElement('div');
                listbox.id = 'place-search-listbox';
                listbox.className = 'place-search-dropdown';
                listbox.setAttribute('role', 'listbox');
                listbox.setAttribute('aria-label', 'Countries and matching places');
                searchContainer.appendChild(listbox);

                var currentMatches = [];
                var activeIndex = -1;

                function syncTrailingButtons() {
                    var hasText = input.value.length > 0;
                    clearBtn.style.display = hasText ? 'flex' : 'none';
                    chevronBtn.style.display = hasText ? 'none' : 'flex';
                }

                function closeDropdown() {
                    listbox.classList.remove('show');
                    chevronBtn.classList.remove('open');
                    input.setAttribute('aria-expanded', 'false');
                    input.removeAttribute('aria-activedescendant');
                    activeIndex = -1;
                }

                function updateActiveOption(newIndex) {
                    var options = listbox.querySelectorAll('.place-search-option');
                    options.forEach(function(opt) {
                        opt.classList.remove('active');
                        opt.setAttribute('aria-selected', 'false');
                    });
                    if (newIndex >= 0 && newIndex < options.length) {
                        activeIndex = newIndex;
                        var activeOpt = options[newIndex];
                        activeOpt.classList.add('active');
                        activeOpt.setAttribute('aria-selected', 'true');
                        input.setAttribute('aria-activedescendant', activeOpt.id);
                        if (activeOpt.scrollIntoView) {
                            activeOpt.scrollIntoView({ block: 'nearest' });
                        }
                    } else {
                        activeIndex = -1;
                        input.removeAttribute('aria-activedescendant');
                    }
                }

                function choosePlace(place) {
                    input.value = place.name;
                    syncTrailingButtons();
                    closeDropdown();
                    input.blur();
                    selectPlace(place);
                }

                function renderDropdown() {
                    if (layerControl && layerControl._container && layerControl._container.classList.contains('leaflet-control-layers-expanded')) {
                        layerControl.collapse();
                    }
                    var query = input.value.trim();
                    listbox.innerHTML = '';
                    activeIndex = -1;
                    input.removeAttribute('aria-activedescendant');

                    if (!query) {
                        listbox.classList.add('is-zero-state');
                        currentMatches = countryPlaces.slice();
                        var header = document.createElement('div');
                        header.className = 'place-search-section-header';
                        header.setAttribute('role', 'presentation');
                        header.textContent = 'COUNTRIES';
                        listbox.appendChild(header);

                        var grid = document.createElement('div');
                        grid.className = 'place-search-countries-grid';
                        currentMatches.forEach(function(place, idx) {
                            var opt = document.createElement('div');
                            opt.className = 'place-search-option place-search-country-option';
                            opt.id = 'place-search-option-' + idx;
                            opt.setAttribute('role', 'option');
                            opt.setAttribute('aria-selected', 'false');
                            opt.dataset.country = place.name;
                            opt.title = place.name;

                            if (place.flag) {
                                var flagDiv = document.createElement('div');
                                flagDiv.className = 'country-option-flag';
                                flagDiv.style.backgroundImage = 'url(' + resolveIconUrl(place.flag) + ')';
                                opt.appendChild(flagDiv);
                            }

                            var nameEl = document.createElement('div');
                            nameEl.className = 'place-search-option-name';
                            nameEl.textContent = place.name;
                            opt.appendChild(nameEl);

                            opt.addEventListener('click', function(e) {
                                e.stopPropagation();
                                choosePlace(place);
                            });
                            grid.appendChild(opt);
                        });
                        listbox.appendChild(grid);
                        listbox.classList.add('show');
                        chevronBtn.classList.add('open');
                        input.setAttribute('aria-expanded', 'true');
                        return;
                    }

                    listbox.classList.remove('is-zero-state');
                    chevronBtn.classList.remove('open');
                    currentMatches = searchIndexedPlaces(query);
                    if (currentMatches.length === 0) {
                        var emptyDiv = document.createElement('div');
                        emptyDiv.className = 'place-search-empty';
                        emptyDiv.textContent = 'No matching places found';
                        listbox.appendChild(emptyDiv);
                    } else {
                        currentMatches.forEach(function(place, idx) {
                            var opt = document.createElement('div');
                            opt.className = 'place-search-option';
                            opt.id = 'place-search-option-' + idx;
                            opt.setAttribute('role', 'option');
                            opt.setAttribute('aria-selected', 'false');

                            opt.appendChild(createPlaceIconElement(place));

                            var textWrap = document.createElement('div');
                            textWrap.className = 'place-search-option-text';
                            var nameEl = document.createElement('div');
                            nameEl.className = 'place-search-option-name';
                            nameEl.textContent = place.name;
                            textWrap.appendChild(nameEl);

                            if ((place.category === 'capital' || place.category === 'city') && place.country) {
                                var subEl = document.createElement('div');
                                subEl.className = 'place-search-option-subtitle';
                                subEl.textContent = place.country;
                                textWrap.appendChild(subEl);
                            }
                            opt.appendChild(textWrap);

                            var typeBadge = document.createElement('span');
                            typeBadge.className = 'place-search-type-badge';
                            typeBadge.textContent = getPlaceTypeBadge(place);
                            opt.appendChild(typeBadge);

                            opt.addEventListener('click', function(e) {
                                e.stopPropagation();
                                choosePlace(place);
                            });
                            listbox.appendChild(opt);
                        });
                    }
                    listbox.classList.add('show');
                    input.setAttribute('aria-expanded', 'true');
                }

                closePlaceSearchDropdownCallback = closeDropdown;
                setPlaceSearchInputCallback = function(value) {
                    input.value = value || '';
                    syncTrailingButtons();
                };

                homeLink.addEventListener('click', function(e) {
                    if (e.ctrlKey || e.metaKey || e.shiftKey || e.altKey || e.button !== 0) {
                        return;
                    }
                    L.DomEvent.stop(e);
                    closeDropdown();
                    if (typeof window.__veldekarNavigateHome === 'function') {
                        window.__veldekarNavigateHome();
                    } else {
                        window.location.href = homeHref;
                    }
                });

                input.addEventListener('input', function() {
                    syncTrailingButtons();
                    renderDropdown();
                });

                input.addEventListener('focus', function() {
                    renderDropdown();
                });

                input.addEventListener('click', function() {
                    if (!listbox.classList.contains('show')) {
                        renderDropdown();
                    }
                });

                input.addEventListener('keydown', function(e) {
                    var query = input.value.trim();
                    if (e.key === 'ArrowDown') {
                        e.preventDefault();
                        if (!listbox.classList.contains('show')) {
                            renderDropdown();
                        }
                        if (currentMatches.length > 0) {
                            updateActiveOption((activeIndex + 1) % currentMatches.length);
                        }
                    } else if (e.key === 'ArrowUp') {
                        e.preventDefault();
                        if (!listbox.classList.contains('show')) {
                            renderDropdown();
                        }
                        if (currentMatches.length > 0) {
                            var nextIdx = activeIndex <= 0 ? currentMatches.length - 1 : activeIndex - 1;
                            updateActiveOption(nextIdx);
                        }
                    } else if (e.key === 'Enter') {
                        if (listbox.classList.contains('show') && currentMatches.length > 0 && (query.length > 0 || activeIndex >= 0)) {
                            e.preventDefault();
                            var pickIdx = activeIndex >= 0 ? activeIndex : 0;
                            choosePlace(currentMatches[pickIdx]);
                        }
                    } else if (e.key === 'Escape') {
                        e.preventDefault();
                        if (listbox.classList.contains('show')) {
                            closeDropdown();
                            input.blur();
                        } else {
                            input.value = '';
                            syncTrailingButtons();
                            currentMatches = [];
                            input.blur();
                        }
                    } else if (e.key === 'Tab') {
                        closeDropdown();
                    }
                });

                chevronBtn.addEventListener('mousedown', function(e) {
                    e.preventDefault();
                });
                chevronBtn.addEventListener('click', function(e) {
                    e.stopPropagation();
                    if (listbox.classList.contains('show')) {
                        closeDropdown();
                        input.blur();
                    } else {
                        input.focus();
                        renderDropdown();
                    }
                });

                clearBtn.addEventListener('mousedown', function(e) {
                    e.preventDefault();
                });
                clearBtn.addEventListener('click', function(e) {
                    e.stopPropagation();
                    input.value = '';
                    syncTrailingButtons();
                    input.focus();
                    renderDropdown();
                });

                L.DomEvent.disableClickPropagation(wrapper);
                L.DomEvent.disableScrollPropagation(wrapper);
                ['click', 'dblclick', 'wheel', 'keydown', 'keyup'].forEach(function(evtName) {
                    wrapper.addEventListener(evtName, function(e) {
                        e.stopPropagation();
                    }, false);
                });

                onPlaceSearchClick = function(e) {
                    if (!wrapper.contains(e.target)) {
                        closeDropdown();
                    }
                };
                document.addEventListener('click', onPlaceSearchClick, true);

                onPlaceSearchKeyDown = function(e) {
                    if (e.key !== '/' || e.ctrlKey || e.metaKey || e.altKey) return;
                    if (freeburgModalBackdrop && freeburgModalBackdrop.classList.contains('open')) return;
                    var target = e.target;
                    var tag = target && target.tagName ? target.tagName.toLowerCase() : '';
                    if (tag === 'input' || tag === 'textarea' || tag === 'select' || (target && target.isContentEditable)) {
                        return;
                    }
                    e.preventDefault();
                    input.focus();
                };
                document.addEventListener('keydown', onPlaceSearchKeyDown);

                return wrapper;
            }
        }
        new PlaceSearchControl({ position: 'topleft' }).addTo(map);

        class GroupedLayersControl extends L.LayersControl {
            _getGroupName(layerName) {
                if (layerName === 'Hand-drawn') {
                    return 'Zone Map';
                }
                if (['Seshiss', "Vor's Desert", 'Zedj', 'D5 Ybrallan'].indexOf(layerName) !== -1) {
                    return 'Subzone Overlays';
                }
                return 'Campaign Waypoints';
            }

            _getLayerOrder(layerName) {
                var order = [
                    'Vector', 'Hand-drawn',
                    'Seshiss', "Vor's Desert", 'Zedj', 'D5 Ybrallan',
                    'Brothers CSI', 'Campaign Part 2', 'Shards of Concar', 'Freeburg Bastion'
                ];
                var idx = order.indexOf(layerName);
                return idx === -1 ? 999 : idx;
            }

            expand() {
                if (closePlaceSearchDropdownCallback) {
                    closePlaceSearchDropdownCallback();
                }
                return super.expand();
            }

            _update() {
                var self = this;
                this._layers.sort(function(a, b) {
                    var oa = self._getLayerOrder(a.name);
                    var ob = self._getLayerOrder(b.name);
                    if (oa !== ob) return oa - ob;
                    return a.name.localeCompare(b.name);
                });
                var result = super._update();
                if (!this._container || !this._container.classList.contains('leaflet-control-layers-expanded')) {
                    return result;
                }
                var firstBaseLabel = this._baseLayersList.querySelector('label');
                if (firstBaseLabel) {
                    var baseHeader = document.createElement('div');
                    baseHeader.className = 'leaflet-control-layers-group-header';
                    baseHeader.textContent = 'Base Map';
                    this._baseLayersList.insertBefore(baseHeader, firstBaseLabel);
                }
                var labels = Array.from(this._overlaysList.querySelectorAll('label'));
                var lastGroup = null;
                labels.forEach(function(label) {
                    var nameSpan = label.querySelector('span > span');
                    var name = nameSpan ? nameSpan.textContent.trim() : '';
                    var group = self._getGroupName(name);
                    if (group !== lastGroup) {
                        var header = document.createElement('div');
                        header.className = 'leaflet-control-layers-group-header';
                        header.textContent = group;
                        self._overlaysList.insertBefore(header, label);
                        lastGroup = group;
                    }
                });
                return result;
            }

            _checkDisabledLayers() {
                if (!this._map) return;
                super._checkDisabledLayers();
                this._layerControlInputs.forEach(function(layer, input) {
                    var label = input.closest('label');
                    if (label) {
                        label.classList.toggle('leaflet-control-layers-disabled', Boolean(input.disabled));
                    }
                });
            }
        }

        layerControl = new GroupedLayersControl(baseLayers, overlays, { position: 'topright' }).addTo(map);
        var layersBadge = document.createElement('span');
        layersBadge.className = 'layers-active-badge';
        layersBadge.setAttribute('aria-hidden', 'true');
        if (layerControl._container) {
            layerControl._container.appendChild(layersBadge);
        }
        updateLayersBadge = function() {
            if (isDisposed) return;
            var activeOptionalCount = 0;
            Object.keys(overlays).forEach(function(layerName) {
                var layer = overlays[layerName];
                if (layer === zoneTileLayer || layerName === 'Freeburg Bastion') {
                    return;
                }
                if (map.hasLayer(layer)) {
                    activeOptionalCount += 1;
                }
            });
            if (activeOptionalCount > 0) {
                layersBadge.textContent = String(activeOptionalCount);
                layersBadge.classList.add('has-active');
            } else {
                layersBadge.textContent = '';
                layersBadge.classList.remove('has-active');
            }
        };
        updateLayersBadge();
        updateWorldVectorVisibility();

        var coordsParam = new URLSearchParams(window.location.search).get('coords');
        var isLocalDev = window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1';
        var showMousePosition = coordsParam === 'true' || (coordsParam !== 'false' && isLocalDev);

        if (showMousePosition) {
            class MousePositionControl extends L.Control {
                static defaultOptions = { position: 'bottomleft' };
                onAdd(map) {
                    this._container = L.DomUtil.create('div', 'leaflet-control-mouseposition');
                    this._container.title = 'Shift+Click map to copy [x, y]';
                    this._container.textContent = 'x: —, y: —';
                    this._copiedUntil = 0;
                    L.DomEvent.disableClickPropagation(this._container);

                    this._onMouseMove = (e) => {
                        if (Date.now() < this._copiedUntil) return;
                        var x = Math.round(e.latlng.lng);
                        var y = Math.round(e.latlng.lat);
                        this._container.textContent = 'x: ' + x + ', y: ' + y;
                    };
                    this._onMouseOut = () => {
                        if (Date.now() < this._copiedUntil) return;
                        this._container.textContent = 'x: —, y: —';
                    };
                    this._onMapClick = (e) => {
                        if (!e.originalEvent || !e.originalEvent.shiftKey) return;
                        var x = Math.round(e.latlng.lng);
                        var y = Math.round(e.latlng.lat);
                        var coordsText = '[' + x + '.0, ' + y + '.0]';
                        if (navigator.clipboard && navigator.clipboard.writeText) {
                            navigator.clipboard.writeText(coordsText).catch(function() {});
                        }
                        this._copiedUntil = Date.now() + 1500;
                        this._container.textContent = 'Copied ' + coordsText;
                    };

                    map.on('pointermove', this._onMouseMove);
                    map.on('pointerout', this._onMouseOut);
                    map.on('click', this._onMapClick);
                    return this._container;
                }
                onRemove(map) {
                    map.off('pointermove', this._onMouseMove);
                    map.off('pointerout', this._onMouseOut);
                    map.off('click', this._onMapClick);
                }
            }
            new MousePositionControl({ position: 'bottomleft' }).addTo(map);
        }

        // Apply URL query parameters for country, city, or place highlighting
        (function() {
            var urlParams = new URLSearchParams(window.location.search);
            var normalizeParam = function(str) {
                return str.trim().toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');
            };

            var countryParam = urlParams.get('country');
            var matchedCountry = false;
            var countriesMap = L.CountrySelect && L.CountrySelect.countries ? L.CountrySelect.countries : null;
            if (countryParam && countriesMap) {
                var targetNormalized = normalizeParam(countryParam);
                var matchingCountryKey = Object.keys(countriesMap).find(function(key) {
                    if (key === countryParam || normalizeParam(key) === targetNormalized) {
                        return true;
                    }
                    var feature = countriesMap[key];
                    return Boolean(feature && feature.id && normalizeParam(feature.id) === targetNormalized);
                });
                if (matchingCountryKey) {
                    matchedCountry = true;
                    var matchedFeature = countriesMap[matchingCountryKey];
                    if (setPlaceSearchInputCallback) {
                        setPlaceSearchInputCallback(matchingCountryKey);
                    }
                    var countryLayer = new L.GeoJSON(matchedFeature);
                    activeCountryLayer = countryLayer;
                    map.addLayer(countryLayer);
                    map.fitBounds(countryLayer.getBounds(), { maxZoom: 0 });
                    scheduleClearHighlight();
                }
            }

            var cityParam = urlParams.get('city');
            var matchedCity = false;
            if (cityParam && L.CountrySelect && L.CountrySelect.cities) {
                var targetCityNormalized = normalizeParam(cityParam);
                var matchingCityKey = Object.keys(L.CountrySelect.cities).find(function(cityName) {
                    return cityName === cityParam || normalizeParam(cityName) === targetCityNormalized;
                });
                if (matchingCityKey) {
                    matchedCity = true;
                    var city = L.CountrySelect.cities[matchingCityKey];
                    clearActivePlaceMarkers();
                    var cityMarker = new L.CircleMarker([city.y, city.x], {
                        radius: 18,
                        color: '#3388ff',
                        weight: 3,
                        fillColor: '#3388ff',
                        fillOpacity: 0.25
                    }).addTo(map);
                    activePlaceMarkers.push(cityMarker);
                    if (!matchedCountry) {
                        if (setPlaceSearchInputCallback) {
                            setPlaceSearchInputCallback(matchingCityKey);
                        }
                        map.setView([city.y, city.x], 1);
                    }
                    scheduleClearHighlight();
                }
            }

            var placeParam = urlParams.get('place') || urlParams.get('q') || urlParams.get('search');
            if (!matchedCountry && !matchedCity && placeParam) {
                var matchedPlace = findPlaceForQuery(placeParam);
                if (matchedPlace) {
                    if (setPlaceSearchInputCallback) {
                        setPlaceSearchInputCallback(matchedPlace.name);
                    }
                    selectPlace(matchedPlace);
                }
            }
        })();

        window.__veldekarMapCleanup = function() {
            if (isDisposed) return;
            isDisposed = true;
            layerControl = null;
            updateLayersBadge = function() {};
            cancelHighlightTimers();
            if (onFreeburgKeyDown) {
                document.removeEventListener('keydown', onFreeburgKeyDown);
                onFreeburgKeyDown = null;
            }
            if (onPlaceSearchClick) {
                document.removeEventListener('click', onPlaceSearchClick, true);
                onPlaceSearchClick = null;
            }
            if (onPlaceSearchKeyDown) {
                document.removeEventListener('keydown', onPlaceSearchKeyDown);
                onPlaceSearchKeyDown = null;
            }
            if (freeburgTooltip) {
                freeburgTooltip.remove();
                freeburgTooltip = null;
            }
            if (freeburgModalBackdrop) {
                freeburgModalBackdrop.remove();
                freeburgModalBackdrop = null;
                freeburgModalBody = null;
            }
            map.remove();
        };
        })();
    """.trimIndent()

    val script = document.createElement("script")
    script.textContent = initScript
    document.body?.appendChild(script)
    script.remove()
}
