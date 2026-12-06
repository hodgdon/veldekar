# GIMP Map Cleanup TODOs (`images/veldekar-layers.xcf`)

This checklist covers source-image touch-ups in `images/veldekar-layers.xcf` to improve the generated vector layers (`veldekar-outline.svg` and `veldekar-land-cover.svg`) and the OpenGraph preview (`veldekar-map-preview.webp`).

After making any batch of edits in GIMP:
1. Save the file (`Cmd+S` / **File → Save**) back to `images/veldekar-layers.xcf`.
2. Regenerate the SVGs and OpenGraph preview from the repository root:
   ```bash
   python3 scripts/generate_vector_map.py
   ```

---
