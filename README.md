# Mango Slash (Fabric, Minecraft 26.3, client-side)

## Build sa GitHub
1. Gumawa ng bagong repository sa github.com.
2. I-extract ang zip. Sa repo: Add file > Upload files, i-drag ang LAHAT ng laman ng folder (hindi ang zip), tapos Commit.
3. Tingnan kung may `.github/workflows/build.yml` sa repo. Kung wala (hidden folder), Add file > Create new file, ipangalan nang ganoon, at i-paste ang laman ng file.
4. Actions tab > hintayin ang berdeng check > buksan ang run > Artifacts > i-download at i-extract.
5. Ang `mangoslash-1.0.0.jar` ang ilalagay sa `.minecraft/mods`, kasama ang Fabric Loader at Fabric API para sa 26.3.

Kung pula ang build, i-copy ang error sa log at i-send.

## Gamit
- Keybind: K (mapapalitan sa Controls), o `/mango`
- `/mango color cyan` o `/mango color FF00AA`
- `/mango style arc|cross|thrust`, `/mango toggle`
- `/mango lunge trident`, `/mango void custom:boom`
- `/mango volume 0.8`, `/mango pitch 1.2`

## Custom .ogg (mono, Ogg Vorbis)
1. Ilagay sa `.minecraft/config/mangoslash/sounds/` (sa launcher profile, sa game folder ng Fabric-26.3).
2. `swing.ogg` at `hit.ogg` ang papalit sa vanilla spear sounds.
3. `/mango reload`, i-on ang `mangoslash_custom` sa ITAAS ng ibang packs, tapos F3+T.

## Kulay
purple, crimson, emerald, cyan, gold, haki, void, flame, o RRGGBB.
