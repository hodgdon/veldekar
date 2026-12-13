# TODO

## Vectorize Detailed Maps
I would like the detailed maps vectorized as well. However, I would like to learn from vectorizing the world map first.
Actually I'm not sure now. Vectorization was more difficult than I expected. The AI couldn't handle it itself. It did know how to use some tools but those tools weren't great. I had to hand edit the original heavily to get anything useful out of the scripts.

## Standardize Non-Conformant OG Images to 1200x630
This remaining session `ogImage` asset in `site/src/json/log.json` does not currently match the standard `1200x630` OpenGraph dimensions (`520x273` card thumbnail):

- `2026-05-09`: `site/src/jsMain/resources/public/images/eye-camera.webp` (`1200x725`; OG-only, not used inline)
