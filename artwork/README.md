# Rebuilding the public artwork

The artwork for the unofficial backport consists of an Emotecraft Backport mark, eleven action icons and three distinct project avatars. All geometry is in [Marks.java](Marks.java). It uses Java2D shapes, gradients and paths without any input pictures, game models, fonts or skins. The listing avatars are symbols, not screenshots. The drawing code was written with AI assistance. Vorian makes the project's original artwork contributions available under the [MIT license](LICENSE) to the extent rights apply. This grants no rights over the upstream names or third-party marks.

From the repository root, use a JDK 17. The release PNGs are checked in and the normal build does not regenerate them.

```sh
java -Djava.awt.headless=true artwork/Marks.java build/artwork
```

PowerShell accepts the same command with `"-Djava.awt.headless=true"` in quotes. The release artwork was rasterised using Temurin 17.0.19 on Windows. Java2D rasterisation may differ between platforms.

| Generated path under `build/artwork` | Destination in the source tree |
| --- | --- |
| `emotecraft_mod_logo.png` | `emotecraft/src/main/resources/emotecraft_mod_logo.png` |
| `emotes/*.png` | `emotecraft/src/main/resources/assets/emotecraft/emotes/` |
| `avatars/*.png` | `artwork/avatars/` for project listings only |

Keep each icon's filename paired with the corresponding JSON. Changing these pictures does not change animation data. The original PAL and Bendable Cuboids icons inside those two mods are covered separately in [the asset inventory](../docs/ASSETS.csv).
