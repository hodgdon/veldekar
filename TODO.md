# TODO

## Vectorize Detailed Maps
I would like the detailed maps vectorized as well. However, I would like to learn from vectorizing the world map first.
Actually I'm not sure now. Vectorization was more difficult than I expected. The AI couldn't handle it itself. It did know how to use some tools but those tools weren't great. I had to hand edit the original heavily to get anything useful out of the scripts.

## Standardize Non-Conformant OG Images to 1200x630
These 5 session `ogImage` assets in `site/src/json/log.json` do not currently match the standard `1200x630` OpenGraph dimensions (`520x273` card thumbnail):

- `2024-07-05`: `site/src/jsMain/resources/public/images/remaining-shards-small.webp` (`1080x805`; also used inline in `images[]`—create a dedicated `1200x630` `images/remaining-shards-preview.webp`, which also avoids generating `remaining-shards-small-small.webp`)
- `2024-12-28`: `site/src/jsMain/resources/public/images/bigglesworth-falls-in-battle-preview.webp` (`1200x628`)
- `2026-04-11`: `site/src/jsMain/resources/public/images/cardigan-of-defense-preview.webp` (`1195x629`)
- `2026-05-02`: `site/src/jsMain/resources/public/images/spirit-trolls.webp` (`1195x630`)
- `2026-05-09`: `site/src/jsMain/resources/public/images/eye-camera.webp` (`1200x725`; OG-only, not used inline)
