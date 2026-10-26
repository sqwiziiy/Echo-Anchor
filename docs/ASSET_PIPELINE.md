# Asset pipeline

## Requirements

- Python 3, Pillow, and FFmpeg with `libvorbis` enabled.
- Python's standard `math`, `wave`, `struct`, `random`, `subprocess`, and `tempfile` modules.

## Rebuild and validate

From repository root:

```sh
python3 tools/assets/generate_assets.py
python3 tools/assets/validate_assets.py
```

The generator writes to `src/main/resources/assets/echo_anchor/`. It makes a 32x64 two-frame vertical item strip (`echo_anchor.png` plus `.png.mcmeta`), retains the legacy 32x32 projection item texture, two original 16x16 crafting-component icons, five 32x32 world/particle sprites, two 64x64 translucent spectral player skin UV sheets, six 16x16 HUD glyphs and a 128x128 nearest-neighbor icon. All PNGs are RGBA and contain nontransparent, multi-color pixels. Five particle JSON descriptors point at the generated sprites. Minecraft 26.3 uses a namespace-shared particle atlas; `src/main/resources/assets/minecraft/atlases/particles.json` supplies `particle/` as the sprite ID prefix so the five mod sprites resolve on the atlas. The rewind grayscale effect uses an original fragment shader under `assets/echo_anchor/shaders/post/` and is validated with the other resources.

The palette is specified in the generator: void `#101226`, amethyst `#9a67dc` and `#563b98`, cyan `#71f5ee`, ice `#d6ffff`, blue `#537fce`, gold `#f0c778`. Sound synthesis is deterministic (seed `2641`), uses short layered partials with an attack/release envelope and capped source amplitude, and invokes:

```sh
ffmpeg -loglevel error -y -i INPUT.wav -c:a libvorbis -q:a 5 -ar 44100 OUTPUT.ogg
```

The validator parses all project resource JSON, checks particle references against atlas sprites, verifies PNG decode/RGBA/alpha/color content, and uses `ffprobe` to require Vorbis mono 44.1 kHz with short event-appropriate duration, and FFmpeg `volumedetect` to measure decoded peaks and reject clipping above −1 dBFS. `make_contact_sheet.py` assembles actual assets with nearest-neighbor enlargement for visual review. It intentionally does not modify generated files.
