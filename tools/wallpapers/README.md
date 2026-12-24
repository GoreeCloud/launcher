# Wallpaper renderer

`render.c` draws the launcher's built-in wallpapers from formulas. `scene.h` holds the shared math.

    gcc -O3 -march=native -ffast-math -fopenmp render.c -o render -lm

    ./render ocean 1080 2400

The arguments are the scene name (or `all`), width, height and an optional sample multiplier. The output is `<scene>.ppm`. Saving as WebP at quality 93 and reducing noise in the path-traced scenes is done afterwards.
