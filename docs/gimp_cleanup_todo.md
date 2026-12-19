# GIMP Map Cleanup TODOs (`images/veldekar-layers.xcf`)

This checklist covers source-image touch-ups in `images/veldekar-layers.xcf` to improve the generated vector layers (`veldekar-outline.svg` and `veldekar-land-cover.svg`) and the OpenGraph preview (`veldekar-map-preview.webp`).

After making any batch of edits in GIMP:
1. Save the file (`Cmd+S` / **File → Save**) back to `images/veldekar-layers.xcf`.
2. Regenerate the SVGs and OpenGraph preview from the repository root:
   ```bash
   python3 scripts/generate_vector_map.py
   ./gradlew :site:generateMapPreview
   ```
3. To generate visual pink-dot cleanup overlays (`build/gimp-cleanup/*-issues.png`) on a faded grayscale map (add `--include-micro-dust` to also show sub-threshold / low-alpha dust already filtered out by the pipeline):
   ```bash
   python3 scripts/find_gimp_issues.py
   ```

   ```bash
   python3 scripts/find_gimp_issues.py --include-micro-dust
   ```

---

All pixel coordinates below use the `7200×4861` canvas with top-left origin `(0, 0)`, matching GIMP's cursor readout.

## `land_extracted.png` (Coastlines & Islands)

- [x] **Fix Adom's coastal headland (`x=2050..2095, y=1035..1070`)**: Where Adom's capital star `(2068, 1052)` was erased, the coastline stroke currently cuts *southeast* (inland) behind the icon instead of wrapping around the *northwest* cape shown on `Veldekar_preprocessed.tiff`, stranding Adom ~10px out in the ocean.
- [x] **Open Ronavir's narrow fjord head (`x=1055..1091, y=2750..2766`)**: Where Ronavir's city circle `(1098, 2758)` was erased, the north and south fjord strokes merge into a solid ~11px cap at `x=1080..1091`. Carve a clean 3–4px gap eastward to `x ≈ 1089` (and slightly slim any extra-thick brush walls along `x=1050..1085`) so the water channel reaches right to Ronavir's western edge.
- [x] **Slim thick fjord walls above Sektanda (`x=4113..4139, y=601..705`) and Doro (`x=4150..4174, y=632..745`)** *(optional polish)*: Both loops are already closed, so removing the pipeline's `7×7` dilation will immediately open ~95–104px of water; slimming any 6–8px brush bulges near their southern tips keeps both narrow fjords crisp.
- [x] **Erase Imbolli's capital underline (`x=4140..4295, y=3517..3524`)**: The horizontal underline beneath `"Imbolli"` bled into `land_extracted.png` and connects into Imbolli's coastline at `(4138, 3521)`.
- [x] **Clear offshore coastal-shelf bleed speckles (1,063 tiny fragments `< 70px`)**: Dark pencil spots along the offshore purple coastal-shelf contour bled into `land_extracted.png` — largest are at `(1860, 4280)` (`68px`), `(5058, 462)` (`60px`, west of L. Ennison), `(5303, 545)` (`49px`, south of Vicion), `(4642, 234)` (`40px`), `(5265, 656)` (`38px`), and `(3264, 2041)` (`35px`). Clearing these offshore speckles (while keeping real archipelago islands such as Dagger Isles, Jobu Isles, Death's Teeth, Fallaway Isle, and Bereft Isle) lets the pipeline lower `min_area` without spawning fake islets.
- [x] **Clear interior landmass stray marks (~330 fragments, `5,657 px` total)**: Leftover terrain/text strokes inside the continent — e.g. marsh symbol at `(2366, 1918)` (`196px`), strokes at `(1844, 3195)` (`163px`), `(1994, 1921)` (`134px`), `(1593, 1880)` (`134px`), `(1556, 2539)` (`96px`), and `(4715, 3707)` (`77px`). Exterior flood-fill currently swallows these, but clearing them keeps centerline/skeletonization passes free of internal spurs.

## `water_extracted.png` (Rivers & Offshore Coastal Shelf)

- [x] **Erase capital/label underlines that bled into `water_extracted.png`**:
  - **`"Joral"` underline (`x=6045..6180, y=692`)**: Runs horizontally from Joral `(6028, 702)` out into the ocean and merges into the coastal-shelf line, warping the shelf shape around Joral's peninsula.
  - **`"Adom"` underline (`x=2080..2210, y=1042`)**: *Verified intentional — part of the actual coastal-shelf loop crossing Adom's cape on `Veldekar_preprocessed.tiff`, kept as-is.*
  - **`"Vicion"` underline tip (`x=5370..5395, y=488`)**: Slightly grazes Vicion's river northeast of `(5338, 492)`.
- [x] **Close the 2 remaining gaps in the offshore coastal-shelf contour** (allows removing `bridge_open_coastline_tips(max_gap=95)` and `7×7` dilation on `coastal-shelf`):
  - **`18px` gap at `(3657..3666, 1950..1972)`** on the Inner Sea south shelf (currently the *only* gap where `bridge_open_coastline_tips` fires).
  - **`1–2px` micro-gap at `(6545, 552)`** on the far northeast shelf (currently the *only* gap that leaks under 0-dilation flood-fill).
- [x] **Extend river mouths across erased coastal city icons to meet the coastline**:
  - **Churlton (`x=2709..2726, y=1488..1508`)**: River stops ~34px southwest of the harbor coastline across Churlton's erased capital star.
  - **Sektanda (`x=4128..4136, y=705..724`)**: River stops ~20px south of Sektanda's fjord head.
  - **Janizavi (`x=5054..5076, y=2658..2664`)**: River stops ~25px east of the coastline inside Janizavi's erased city circle.
  - **Dorvid (`x=1482..1488, y=3738..3760`)**: River stops ~22px north of Dorvid's bay head.
  - **Ven (`x=2304..2314, y=3998..4018`)**: River stops on the north edge of Ven's city circle ~19px short of the bay head.
  - **Freeburg (`x=1607..1616, y=1650..1670`)**: River stops ~18px south of Freeburg's bay head.
  - **Vicion (`x=5334..5344, y=498..516`)** and **Joral (`x=6028..6048, y=702..718`)**: Reconnect river tips cleanly to the bay where the capital stars were erased.
- [x] **Separate northern shelf/coast graze (`x=4928..4943, y=166..170`) and clear speckles**: At `(4935, 168)`, the shelf stroke touches the outer land mask closely enough to clip a `59px` sliver inside land as a fake mini-river. Also clear 202 sub-50px speckles and soft-eraser low-alpha (`alpha < 128`) fringes if tightening alpha thresholding.

## `borders_extracted.png` (Political Borders)

- [x] **Bridge two ~11–13px border breaks**:
  - **`(3149..3162, 3283..3289)`** just northwest of **Kalladāga**, where the river crosses the border.
  - **`(4776..4786, 3614..3619)`** west of the `"KALARFINIGOLASTIGAN"` label, where a light-blue gridline crosses the border.
- [x] **Erase Toadbottom's capital star crosshairs (`x=3095..3130, y=3125..3165`)**: The `+` cardinal ticks of Toadbottom's capital icon `(3112, 3145)` bled into `borders_extracted.png`, creating perpendicular spikes on the traced border centerline.
- [x] **Trim 6 tiny coastal border overhangs (`80px` total) & 126 sub-50px speckles** *(or let the pipeline clip borders to `filled_land_mask`)*.

## `lakes`, `inner_sea`, and Land Cover (`mountains`, `marsh`, `forest`)

- [x] **`lakes` & `inner_sea`** *(optional speckle cleanup)*: All 20 lakes, `inner_sea`, and `brij_deep` are already 100% closed loops with zero micro-gaps; clearing the 79 sub-50px speckles on `lakes` and 37 sub-50px speckles on `inner_sea` lets `min_area` drop safely.
- [x] **`mountains`, `marsh`, `forest` coastal overhangs** *(optional — can also be auto-clipped in Python)*: Minor spills past the coastline into the ocean at `(4240..4264, 630..673)` and `(2502..2532, 4050..4083)` on `mountains`, `(3644..3663, 1200..1237)` and `(3514..3539, 848..869)` on `marsh`, and `(5530..5558, 1518..1533)` on `forest`.
