# Launcher World

The launcher's own wallpapers. `lw.py` holds the shared parts, built in code from the launcher icon: the home, the app tile, the water, the hills and its colors. `scenes.py` holds the ten scenes for Personal and `work.py` the ten for Work: productivity, business and artwork. No photos, brands or works of others are used. **Gallery** shows **Pages** in its frame, so make `pages.png` first in the same folder.

Needs Blender 4.5 LTS. It runs without a window and uses the processor only.

    blender -b --factory-startup -P scenes.py -- homeward homeward.png 1080 72

The arguments are the scene, the picture to write, its width (the height is 20/9 of that) and the samples for each pixel. The pictures are saved as WebP at quality 93 in `app/src/main/assets/wallpapers` under the name of the scene; `WallpaperCollection.kt` gives each its title.
