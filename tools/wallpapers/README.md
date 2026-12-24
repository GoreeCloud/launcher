# Wallpaper renderer

`render.c` draws the launcher's built-in wallpapers from formulas. `scene.h` holds the shared math, `nature.h`, `tech.h` and `hex.h` hold scenes. Personal gets the ten nature scenes, Work the ten technology scenes.

    gcc -O3 -march=native -ffast-math -fopenmp render.c -o render -lm

    ./render ocean 1080 2400

The arguments are the scene name (or `all`), width, height and an optional sample multiplier. The output is `<scene>.ppm`. Saving as WebP at quality 93 and reducing noise in the noisier scenes is done afterwards.
