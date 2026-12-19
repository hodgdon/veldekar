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
            .leaflet-touch .leaflet-control-close-btn.leaflet-bar a,
            .leaflet-control-close-btn.leaflet-bar a {
                display: flex;
                align-items: center;
                justify-content: center;
                width: 30px;
                height: 30px;
                line-height: 1;
                font-size: 15px;
                font-weight: 700;
                background-color: #fff;
                color: #000;
                text-decoration: none;
                touch-action: manipulation;
                transition: none;
            }
            .leaflet-touch .leaflet-control-close-btn.leaflet-bar a:hover,
            .leaflet-touch .leaflet-control-close-btn.leaflet-bar a:focus,
            .leaflet-touch .leaflet-control-close-btn.leaflet-bar a:active,
            .leaflet-control-close-btn.leaflet-bar a:hover,
            .leaflet-control-close-btn.leaflet-bar a:focus,
            .leaflet-control-close-btn.leaflet-bar a:active {
                background-color: #f4f4f4;
                color: #000;
            }
            @media (max-width: 767px), (pointer: coarse) {
                .leaflet-touch .leaflet-control-close-btn.leaflet-bar a,
                .leaflet-control-close-btn.leaflet-bar a {
                    width: 44px;
                    height: 44px;
                    font-size: 18px;
                }
            }
            .leaflet-control-layers { color-scheme: light; }
            .leaflet-control-layers-expanded {
                max-height: calc(100dvh - 110px);
                overflow-y: auto;
            }
            .leaflet-control-layers-group-header {
                font-weight: 700;
                font-size: 11px;
                text-transform: uppercase;
                letter-spacing: 0.05em;
                color: #555;
                margin-top: 8px;
                margin-bottom: 3px;
                padding-top: 6px;
                border-top: 1px solid #ddd;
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
            .veldekar-waypoint-icon {
                background: transparent;
                border: none;
            }
            .leaflet-control-mouseposition {
                background: rgba(255, 255, 255, 0.88);
                color: #1f1f1f;
                padding: 3px 8px;
                border-radius: 4px;
                font: 12px/1.4 ui-monospace, SFMono-Regular, Menlo, monospace;
                box-shadow: 0 1px 4px rgba(0, 0, 0, 0.2);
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
    // Check if Leaflet and CountrySelect data/plugin are already loaded
    val isLeafletReady = js(
        "Boolean(typeof window.L !== 'undefined' && window.L.CountrySelect " +
            "&& window.L.CountrySelect.overlays && window.L.CountrySelect.places)"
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

    // Download all three scripts in parallel while executing strictly in insertion order (async = false):
    // leaflet-global.js -> countries.js -> Leaflet.CountrySelect.js -> initializeMap().
    val leafletScript = document.createElement("script").unsafeCast<org.w3c.dom.HTMLScriptElement>()
    leafletScript.async = false
    leafletScript.src = BasePath.prependTo(LeafletConfig.JS_PATH)

    val countriesScript = document.createElement("script").unsafeCast<org.w3c.dom.HTMLScriptElement>()
    countriesScript.async = false
    countriesScript.src = BasePath.prependTo("/leaflet/countries.js")

    val countrySelectScript = document.createElement("script").unsafeCast<org.w3c.dom.HTMLScriptElement>()
    countrySelectScript.async = false
    countrySelectScript.src = BasePath.prependTo("/leaflet/Leaflet.CountrySelect.js")
    countrySelectScript.onload = {
        initializeMap()
    }

    head.appendChild(leafletScript)
    head.appendChild(countriesScript)
    head.appendChild(countrySelectScript)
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
            maxBounds: [[6,309],[4860,6799]]
        });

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
        var onCountryDropdownClick = null;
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
            var allParts = [normName, normSubtitle, normCountry, normCategory].concat(normAliases).filter(Boolean);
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
        var activePlaceMarkers = [];
        var resetDropdownCallback = null;
        var setCountryDropdownDisplay = null;
        var closeCountryDropdownCallback = null;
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
            if (select && select.previousCountry != null) {
                map.removeLayer(select.previousCountry);
                select.previousCountry = null;
            }
            clearActivePlaceMarkers();
            if (resetDropdownCallback) {
                resetDropdownCallback();
            }
            clearUrlLocationParams();
        }

        function scheduleClearHighlight() {
            cancelHighlightTimers();
            highlightFadeTimeout = setTimeout(function() {
                if (select && select.previousCountry != null) {
                    select.previousCountry.setStyle({ opacity: 0, fillOpacity: 0 });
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
            if (select && select.previousCountry != null) {
                map.removeLayer(select.previousCountry);
                select.previousCountry = null;
            }
            clearActivePlaceMarkers();

            var countriesMap = L.CountrySelect && L.CountrySelect.countries ? L.CountrySelect.countries : null;
            if (place.category === 'country') {
                var countryKey = place.country || place.name;
                var countryFeature = countriesMap ? countriesMap[countryKey] : null;
                if (countryFeature) {
                    var countryLayer = new L.GeoJSON(countryFeature);
                    select.previousCountry = countryLayer;
                    map.addLayer(countryLayer);
                    if (setCountryDropdownDisplay) {
                        setCountryDropdownDisplay(countryKey);
                    }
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
                    select.previousCountry = freeCityLayer;
                    map.addLayer(freeCityLayer);
                    if (setCountryDropdownDisplay) {
                        setCountryDropdownDisplay(freeCityKey);
                    }
                } else if (resetDropdownCallback) {
                    resetDropdownCallback();
                }
                map.setView([place.y, place.x], 1);
                scheduleClearHighlight();
                return;
            }

            if (resetDropdownCallback) {
                resetDropdownCallback();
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

        // Create PlaceSearchControl before CountrySelect so topright order is: Search -> Country -> Close
        var searchContainer = null;
        class PlaceSearchControl extends L.Control {
            static defaultOptions = { position: 'topright' };
            onAdd() {
                var wrapper = L.DomUtil.create('div', 'leaflet-control-place-search');
                searchContainer = L.DomUtil.create('div', 'place-search-container', wrapper);

                var inputWrap = L.DomUtil.create('div', 'place-search-input-wrap', searchContainer);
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
                input.placeholder = 'Search places…';
                input.autocomplete = 'off';
                input.spellcheck = false;
                input.setAttribute('role', 'combobox');
                input.setAttribute('aria-label', 'Search places');
                input.setAttribute('aria-expanded', 'false');
                input.setAttribute('aria-autocomplete', 'list');
                input.setAttribute('aria-controls', 'place-search-listbox');
                inputWrap.appendChild(input);

                var clearBtn = document.createElement('button');
                clearBtn.type = 'button';
                clearBtn.className = 'place-search-clear';
                clearBtn.setAttribute('aria-label', 'Clear search');
                clearBtn.textContent = '✕';
                clearBtn.style.display = 'none';
                inputWrap.appendChild(clearBtn);

                var listbox = document.createElement('div');
                listbox.id = 'place-search-listbox';
                listbox.className = 'place-search-dropdown';
                listbox.setAttribute('role', 'listbox');
                listbox.setAttribute('aria-label', 'Matching places');
                searchContainer.appendChild(listbox);

                var currentMatches = [];
                var activeIndex = -1;

                function syncClearVisibility() {
                    clearBtn.style.display = input.value.length > 0 ? 'flex' : 'none';
                }

                function closeDropdown() {
                    listbox.classList.remove('show');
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
                    syncClearVisibility();
                    closeDropdown();
                    selectPlace(place);
                }

                function renderResults() {
                    var query = input.value.trim();
                    listbox.innerHTML = '';
                    activeIndex = -1;
                    input.removeAttribute('aria-activedescendant');
                    if (!query) {
                        currentMatches = [];
                        closeDropdown();
                        return;
                    }
                    if (closeCountryDropdownCallback) {
                        closeCountryDropdownCallback();
                    }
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
                            var subEl = document.createElement('div');
                            subEl.className = 'place-search-option-subtitle';
                            subEl.textContent = place.subtitle;
                            textWrap.appendChild(nameEl);
                            textWrap.appendChild(subEl);
                            opt.appendChild(textWrap);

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
                    syncClearVisibility();
                };

                input.addEventListener('input', function() {
                    syncClearVisibility();
                    renderResults();
                });

                input.addEventListener('focus', function() {
                    if (closeCountryDropdownCallback) {
                        closeCountryDropdownCallback();
                    }
                    if (input.value.trim().length > 0 && !listbox.classList.contains('show')) {
                        renderResults();
                    }
                });

                input.addEventListener('keydown', function(e) {
                    if (e.key === 'ArrowDown') {
                        e.preventDefault();
                        if (!listbox.classList.contains('show') && input.value.trim().length > 0) {
                            renderResults();
                        }
                        if (currentMatches.length > 0) {
                            updateActiveOption((activeIndex + 1) % currentMatches.length);
                        }
                    } else if (e.key === 'ArrowUp') {
                        e.preventDefault();
                        if (currentMatches.length > 0) {
                            var nextIdx = activeIndex <= 0 ? currentMatches.length - 1 : activeIndex - 1;
                            updateActiveOption(nextIdx);
                        }
                    } else if (e.key === 'Enter') {
                        if (currentMatches.length > 0) {
                            e.preventDefault();
                            var pickIdx = activeIndex >= 0 ? activeIndex : 0;
                            choosePlace(currentMatches[pickIdx]);
                        }
                    } else if (e.key === 'Escape') {
                        e.preventDefault();
                        if (listbox.classList.contains('show')) {
                            closeDropdown();
                        } else {
                            input.value = '';
                            syncClearVisibility();
                            currentMatches = [];
                            input.blur();
                        }
                    }
                });

                clearBtn.addEventListener('click', function(e) {
                    e.stopPropagation();
                    input.value = '';
                    syncClearVisibility();
                    currentMatches = [];
                    closeDropdown();
                    input.focus();
                });

                L.DomEvent.disableClickPropagation(wrapper);
                ['wheel', 'keydown', 'keyup', 'dblclick'].forEach(function(evtName) {
                    wrapper.addEventListener(evtName, function(e) {
                        e.stopPropagation();
                    }, false);
                });

                onPlaceSearchClick = function(e) {
                    if (!wrapper.contains(e.target)) {
                        closeDropdown();
                    }
                };
                document.addEventListener('click', onPlaceSearchClick);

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
        new PlaceSearchControl({ position: 'topright' }).addTo(map);

        var select = new L.CountrySelect({});
        select.addTo(map);

        select.on('change', function(e){
            if (e.feature === undefined){
                clearActiveHighlights();
                return;
            }
            cancelHighlightTimers();
            clearActivePlaceMarkers();
            var country = new L.GeoJSON(e.feature);
            if (this.previousCountry != null){
                map.removeLayer(this.previousCountry);
            }
            this.previousCountry = country;

            map.addLayer(country);
            map.fitBounds(country.getBounds(), {maxZoom:0});
            scheduleClearHighlight();
        });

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

        layerControl = new GroupedLayersControl(baseLayers, overlays, {position: 'topleft'}).addTo(map);
        updateWorldVectorVisibility();

        // Add a Leaflet close button control to navigate back to the main site
        class CloseButtonControl extends L.Control {
            static defaultOptions = { position: 'topright' };
            onAdd(map) {
                var homeHref = basePath + '/';
                var container = L.DomUtil.create('div', 'leaflet-control-close-btn leaflet-bar');
                var link = L.DomUtil.create('a', '', container);
                link.innerHTML = '✕';
                link.href = homeHref;
                link.setAttribute('aria-label', 'Close and return to home');
                L.DomEvent.disableClickPropagation(container);
                L.DomEvent.on(link, 'click', function(e) {
                    L.DomEvent.stop(e);
                    if (typeof window.__veldekarNavigateHome === 'function') {
                        window.__veldekarNavigateHome();
                    } else {
                        window.location.href = homeHref;
                    }
                });
                return container;
            }
        }
        new CloseButtonControl({ position: 'topright' }).addTo(map);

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

        // Create custom dropdown styling with flag icons
        if (!document.getElementById('country-select-style')) {
            const style = document.createElement('style');
            style.id = 'country-select-style';
            style.textContent = `
                .leaflet-control-place-search {
                    z-index: 950 !important;
                }

                .leaflet-top:has(.place-search-dropdown.show) {
                    z-index: 1002;
                }

                .place-search-container {
                    position: relative;
                    display: inline-block;
                    background: white;
                    border: 1px solid #999;
                    border-radius: 4px;
                    color: #333;
                    box-sizing: border-box;
                    max-width: calc(100vw - 84px);
                    color-scheme: light;
                }

                .place-search-input-wrap {
                    display: flex;
                    align-items: center;
                    gap: 6px;
                    padding: 0 6px 0 9px;
                    min-height: 36px;
                    box-sizing: border-box;
                }

                .place-search-icon {
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    color: #666;
                    flex-shrink: 0;
                    pointer-events: none;
                }

                .place-search-input {
                    flex: 1;
                    min-width: 0;
                    border: none;
                    outline: none;
                    background: transparent;
                    color: #222;
                    font-size: 14px;
                    padding: 6px 0;
                    font-family: inherit;
                }

                .place-search-input::placeholder {
                    color: #777;
                }

                .place-search-clear {
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    border: none;
                    background: transparent;
                    color: #666;
                    cursor: pointer;
                    font-size: 13px;
                    line-height: 1;
                    width: 24px;
                    height: 24px;
                    border-radius: 3px;
                    padding: 0;
                    flex-shrink: 0;
                }

                .place-search-clear:hover,
                .place-search-clear:focus {
                    background-color: #f0f0f0;
                    color: #111;
                }

                .place-search-dropdown {
                    position: absolute;
                    top: calc(100% + 2px);
                    right: 0;
                    min-width: 100%;
                    width: max(100%, 268px);
                    max-width: calc(100vw - 20px);
                    max-height: min(380px, calc(100dvh - 70px));
                    overflow-y: auto;
                    background: white;
                    border: 1px solid #999;
                    border-radius: 4px;
                    display: none;
                    z-index: 1001;
                    box-shadow: 0 4px 10px rgba(0, 0, 0, 0.16);
                    color: #333;
                    color-scheme: light;
                    box-sizing: border-box;
                }

                .place-search-dropdown.show {
                    display: block;
                }

                .place-search-option {
                    display: flex;
                    align-items: center;
                    gap: 10px;
                    padding: 8px 12px;
                    cursor: pointer;
                    border-bottom: 1px solid #eee;
                }

                .place-search-option:last-child {
                    border-bottom: none;
                }

                .place-search-option:hover,
                .place-search-option.active {
                    background-color: #e3f2fd;
                }

                .place-search-badge {
                    width: 26px;
                    height: 18px;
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
                    color: #1f1f1f;
                    white-space: nowrap;
                    overflow: hidden;
                    text-overflow: ellipsis;
                }

                .place-search-option-subtitle {
                    font-size: 12px;
                    color: #666;
                    white-space: nowrap;
                    overflow: hidden;
                    text-overflow: ellipsis;
                }

                .place-search-empty {
                    padding: 10px 12px;
                    font-size: 13px;
                    color: #666;
                }

                @media (max-width: 767px), (pointer: coarse) {
                    .place-search-input-wrap {
                        min-height: 40px;
                    }
                    .place-search-input {
                        font-size: 16px;
                    }
                }

                .country-select-container {
                    position: relative;
                    display: inline-block;
                    background: white;
                    border: 1px solid #999;
                    border-radius: 4px;
                    cursor: pointer;
                    color: #333;
                    box-sizing: border-box;
                    max-width: calc(100vw - 84px);
                }

                .country-select-button {
                    display: flex;
                    align-items: center;
                    gap: 8px;
                    padding: 8px 12px;
                    background: white;
                    border: none;
                    cursor: pointer;
                    font-size: 14px;
                    width: 100%;
                    box-sizing: border-box;
                    color: #333;
                }
                
                .country-select-button:hover {
                    background-color: #f0f0f0;
                }
                
                .country-flag {
                    width: 26px; /* slightly wider to avoid clipping */
                    height: 18px;
                    background-size: contain; /* prevent cropping */
                    background-repeat: no-repeat;
                    background-position: left center;
                    border-radius: 2px;
                }
                
                .input-field.leaflet-control {
                    z-index: 900 !important;
                }

                .country-select-dropdown {
                    position: absolute;
                    top: 100%;
                    left: 0;
                    background: white;
                    border: 1px solid #999;
                    border-top: none;
                    border-radius: 0 0 4px 4px;
                    max-height: min(420px, calc(100dvh - 115px));
                    overflow-y: auto;
                    width: 100%;
                    display: none;
                    z-index: 1000;
                    box-shadow: 0 4px 6px rgba(0,0,0,0.1);
                    color: #333;
                    color-scheme: light;
                }
                
                .country-select-dropdown.show {
                    display: block;
                }
                
                .country-option {
                    display: flex;
                    align-items: center;
                    gap: 10px;
                    padding: 10px 12px;
                    cursor: pointer;
                    border-bottom: 1px solid #eee;
                }
                
                .country-option:last-child {
                    border-bottom: none;
                }
                
                .country-option:hover {
                    background-color: #f9f9f9;
                }
                
                .country-option.selected {
                    background-color: #e3f2fd;
                }
                
                .country-option-flag {
                    width: 26px; /* slightly wider to avoid clipping */
                    height: 18px;
                    background-size: contain; /* prevent cropping */
                    background-repeat: no-repeat;
                    background-position: left center;
                    border-radius: 2px;
                    flex-shrink: 0;
                }
                
                .country-option-name {
                    flex: 1;
                    font-size: 14px;
                    white-space: nowrap;
                }

                .leaflet-overlay-pane svg path.leaflet-interactive {
                    transition: opacity 0.5s ease, fill-opacity 0.5s ease, stroke-opacity 0.5s ease;
                }
            `;
            document.head.appendChild(style);
        }
        
        // Find the country select and replace it with custom dropdown
        const countrySelect = document.getElementById('country-select');
        if (countrySelect) {
            const container = document.createElement('div');
            container.className = 'country-select-container';
            
            const button = document.createElement('div');
            button.className = 'country-select-button';
            
            const flagImg = document.createElement('div');
            flagImg.className = 'country-flag';
            button.appendChild(flagImg);
            
            const nameSpan = document.createElement('span');
            nameSpan.textContent = 'Country';
            button.appendChild(nameSpan);
            
            const dropdown = document.createElement('div');
            dropdown.className = 'country-select-dropdown';
            
            // Hide the original Leaflet label element
            const originalLabel = countrySelect.parentNode.querySelector('label');
            if (originalLabel) {
                originalLabel.style.display = 'none';
            }
            
            // Calculate dropdown width based on longest country name
            let maxWidth = 160; // start a bit larger
            Array.from(countrySelect.options).forEach(function(option) {
                if (option.value) {
                    const tempSpan = document.createElement('span');
                    tempSpan.textContent = option.text;
                    tempSpan.style.visibility = 'hidden';
                    tempSpan.style.position = 'absolute';
                    tempSpan.style.fontSize = '14px';
                    tempSpan.style.whiteSpace = 'nowrap';
                    document.body.appendChild(tempSpan);
                    // Add extra space for flag + gaps + padding
                    maxWidth = Math.max(maxWidth, tempSpan.offsetWidth + 80);
                    tempSpan.remove();
                }
            });

            // Populate dropdown from select options
            Array.from(countrySelect.options).forEach(function(option, index) {
                if (index === 0) return; // Skip empty option
                
                const optionDiv = document.createElement('div');
                optionDiv.className = 'country-option';
                optionDiv.dataset.value = option.value;
                
                if (option.dataset.icon) {
                    const flagDiv = document.createElement('div');
                    flagDiv.className = 'country-option-flag';
                    flagDiv.style.backgroundImage = 'url(' + resolveIconUrl(option.dataset.icon) + ')';
                    optionDiv.appendChild(flagDiv);
                }
                
                const nameDiv = document.createElement('div');
                nameDiv.className = 'country-option-name';
                nameDiv.textContent = option.text;
                optionDiv.appendChild(nameDiv);
                
                optionDiv.addEventListener('click', function() {
                    Array.from(dropdown.querySelectorAll('.country-option')).forEach(function(el) {
                        el.classList.remove('selected');
                    });
                    optionDiv.classList.add('selected');
                    countrySelect.value = option.value;
                    const event = new Event('change', {bubbles: true});
                    countrySelect.dispatchEvent(event);
                    
                    nameSpan.textContent = option.text;
                    if (option.dataset.icon) {
                        flagImg.style.backgroundImage = 'url(' + resolveIconUrl(option.dataset.icon) + ')';
                        flagImg.style.backgroundSize = 'contain';
                        flagImg.style.backgroundRepeat = 'no-repeat';
                        flagImg.style.backgroundPosition = 'left center';
                    }
                    dropdown.classList.remove('show');
                });
                
                dropdown.appendChild(optionDiv);
            });

            resetDropdownCallback = function() {
                countrySelect.value = '';
                nameSpan.textContent = 'Country';
                flagImg.style.backgroundImage = '';
                Array.from(dropdown.querySelectorAll('.country-option')).forEach(function(el) {
                    el.classList.remove('selected');
                });
            };

            setCountryDropdownDisplay = function(countryName) {
                const matchingOpt = Array.from(countrySelect.options).find(function(opt) {
                    return opt.value === countryName;
                });
                if (!matchingOpt) {
                    return;
                }
                countrySelect.value = matchingOpt.value;
                nameSpan.textContent = matchingOpt.text;
                if (matchingOpt.dataset.icon) {
                    flagImg.style.backgroundImage = 'url(' + resolveIconUrl(matchingOpt.dataset.icon) + ')';
                    flagImg.style.backgroundSize = 'contain';
                    flagImg.style.backgroundRepeat = 'no-repeat';
                    flagImg.style.backgroundPosition = 'left center';
                }
                Array.from(dropdown.querySelectorAll('.country-option')).forEach(function(el) {
                    el.classList.toggle('selected', el.dataset.value === countryName);
                });
            };

            closeCountryDropdownCallback = function() {
                dropdown.classList.remove('show');
            };
            
            // Sync width across search bar and country dropdown
            const controlWidth = Math.max(maxWidth, 230);
            dropdown.style.width = controlWidth + 'px';
            container.style.width = controlWidth + 'px';
            if (searchContainer) {
                searchContainer.style.width = controlWidth + 'px';
            }
            
            button.addEventListener('click', function() {
                if (closePlaceSearchDropdownCallback) {
                    closePlaceSearchDropdownCallback();
                }
                dropdown.classList.toggle('show');
            });
            
            // Close dropdown when clicking outside
            onCountryDropdownClick = function(e) {
                if (!container.contains(e.target)) {
                    dropdown.classList.remove('show');
                }
            };
            document.addEventListener('click', onCountryDropdownClick);
            
            container.appendChild(button);
            container.appendChild(dropdown);
            // Stop wheel events from reaching the Leaflet map (Leaflet's built-in
            // disableScrollPropagation only blocks legacy mousewheel events, not wheel)
            container.addEventListener('wheel', function(e) { e.stopPropagation(); }, false);
            countrySelect.style.display = 'none';
            countrySelect.parentNode.insertBefore(container, countrySelect);

            const urlParams = new URLSearchParams(window.location.search);
            const normalizeParam = function(str) {
                return str.trim().toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');
            };

            // Pre-select country if specified via ?country= query parameter
            const countryParam = urlParams.get('country');
            let matchedCountry = false;
            if (countryParam) {
                const targetNormalized = normalizeParam(countryParam);
                const matchingOption = Array.from(dropdown.querySelectorAll('.country-option')).find(function(optionDiv) {
                    const value = optionDiv.dataset.value || '';
                    if (value === countryParam || normalizeParam(value) === targetNormalized) {
                        return true;
                    }
                    const feature = L.CountrySelect && L.CountrySelect.countries ? L.CountrySelect.countries[value] : null;
                    return Boolean(feature && feature.id && normalizeParam(feature.id) === targetNormalized);
                });
                if (matchingOption) {
                    matchedCountry = true;
                    matchingOption.click();
                }
            }

            // Highlight city if specified via ?city= query parameter
            const cityParam = urlParams.get('city');
            let matchedCity = false;
            if (cityParam && L.CountrySelect && L.CountrySelect.cities) {
                const targetCityNormalized = normalizeParam(cityParam);
                const matchingCityKey = Object.keys(L.CountrySelect.cities).find(function(cityName) {
                    return cityName === cityParam || normalizeParam(cityName) === targetCityNormalized;
                });
                if (matchingCityKey) {
                    matchedCity = true;
                    const city = L.CountrySelect.cities[matchingCityKey];
                    clearActivePlaceMarkers();
                    const cityMarker = new L.CircleMarker([city.y, city.x], {
                        radius: 18,
                        color: '#3388ff',
                        weight: 3,
                        fillColor: '#3388ff',
                        fillOpacity: 0.25
                    }).addTo(map);
                    activePlaceMarkers.push(cityMarker);
                    if (!matchedCountry) {
                        map.setView([city.y, city.x], 1);
                    }
                    scheduleClearHighlight();
                }
            }

            // Focus and highlight place if specified via ?place=, ?q=, or ?search=
            const placeParam = urlParams.get('place') || urlParams.get('q') || urlParams.get('search');
            if (!matchedCountry && !matchedCity && placeParam) {
                const matchedPlace = findPlaceForQuery(placeParam);
                if (matchedPlace) {
                    if (setPlaceSearchInputCallback) {
                        setPlaceSearchInputCallback(matchedPlace.name);
                    }
                    selectPlace(matchedPlace);
                }
            }
        }

        window.__veldekarMapCleanup = function() {
            if (isDisposed) return;
            isDisposed = true;
            layerControl = null;
            cancelHighlightTimers();
            if (onFreeburgKeyDown) {
                document.removeEventListener('keydown', onFreeburgKeyDown);
                onFreeburgKeyDown = null;
            }
            if (onCountryDropdownClick) {
                document.removeEventListener('click', onCountryDropdownClick);
                onCountryDropdownClick = null;
            }
            if (onPlaceSearchClick) {
                document.removeEventListener('click', onPlaceSearchClick);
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
