# Nature wallpapers

The launcher's own wallpapers: ten beaches for Personal and ten scenes of the earth for Work. `nature.py` holds the twenty scenes, `base.py` and `lw.py` the shared parts. Every shape and material is made in code. No photos, brands or works of others are used.

Needs Blender 4.5 LTS. It runs without a window and uses the processor only.

    blender -b --factory-startup -P nature.py -- shoreline shoreline.png 1080 72

The arguments are the scene, the picture to write, its width (the height is 20/9 of that) and the samples for each pixel. The pictures are saved as WebP in `app/src/main/assets/wallpapers` under the name of the scene; `WallpaperCollection.kt` gives each its title.
