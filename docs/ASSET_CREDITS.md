# Asset credits

All visual and audio assets in this project are original and generated in this repository by deterministic scripts authored with Codex assistance, based on the project author's design direction. They are distributed under GPL-3.0-only. No external AI image generator was used for these game assets.

- `icon.png`, item textures (including the Resonant Alloy Ingot and Echo Core), translucent 64x64 player-model UV sheets, world particle sprites (including the rewind wisp), and HUD glyphs are deterministic pixel art drawn with Pillow by `tools/assets/generate_assets.py`. The grayscale post-processing shader is original GLSL code in this repository.
- Seven short sound cues (`anchor_place`, `record_tick`, `rewind_start`, `rewind_loop`, `rewind_finish`, `rescue`, `echo_dissolve`) are synthesized from layered oscillators, envelopes, modulation and restrained noise, then encoded with FFmpeg's `libvorbis` encoder. They are mono at 44.1 kHz. No third-party sound recordings, samples, generated external model assets or skin data are used.
- Palette and reproducible commands are documented in [ASSET_PIPELINE.md](ASSET_PIPELINE.md).
