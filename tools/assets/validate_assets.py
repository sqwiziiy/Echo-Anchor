#!/usr/bin/env python3
"""Validate all generated image/audio and resource JSON files before packaging."""
from pathlib import Path
import json, subprocess
from PIL import Image
root=Path(__file__).resolve().parents[2]
assets=root/'src/main/resources/assets/echo_anchor'
errors=[]
for p in sorted(assets.rglob('*.png')):
 try:
  im=Image.open(p); im.verify(); im=Image.open(p)
  if im.mode!='RGBA': errors.append(f'{p}: expected RGBA, got {im.mode}')
  if im.width<8 or im.height<8: errors.append(f'{p}: dimensions too small')
  colors=im.getcolors(im.width*im.height) or []
  if len(colors)<2: errors.append(f'{p}: must contain multiple colors')
  if im.getchannel('A').getbbox() is None: errors.append(f'{p}: fully transparent')
 except Exception as e: errors.append(f'{p}: invalid PNG: {e}')
for p in (root/'src/main/resources').rglob('*.json'):
 try: json.loads(p.read_text(encoding='utf8'))
 except Exception as e: errors.append(f'{p}: invalid JSON: {e}')
atlas=root/'src/main/resources/assets/minecraft/atlases/particles.json'
try:
 atlas_data=json.loads(atlas.read_text(encoding='utf8'))
 if not any(source.get('source')=='particle' and source.get('prefix')=='particle/' for source in atlas_data.get('sources',[])):
  errors.append(f'{atlas}: custom particle textures need the particle/ sprite-id prefix in the 26.3 atlas')
 for definition in (assets/'particles').glob('*.json'):
  data=json.loads(definition.read_text(encoding='utf8'))
  for sprite in data.get('textures',[]):
   namespace, resource=sprite.split(':',1) if ':' in sprite else ('minecraft',sprite)
   path=root/'src/main/resources/assets'/namespace/'textures'/(resource+'.png')
   if not path.exists(): errors.append(f'{definition}: missing atlas sprite {sprite} ({path})')
except Exception as e: errors.append(f'{atlas}: invalid particle atlas: {e}')
peaks=[]
for p in sorted((assets/'sounds').glob('*.ogg')):
 try:
  q=subprocess.check_output(['ffprobe','-v','error','-select_streams','a:0','-show_entries','stream=codec_name,channels,sample_rate','-show_entries','format=duration','-of','json',str(p)],text=True)
  d=json.loads(q); a=d['streams'][0]; duration=float(d['format']['duration'])
  if a['codec_name']!='vorbis' or a['channels']!=1 or a['sample_rate']!='44100': errors.append(f'{p}: expected mono 44.1kHz Vorbis')
  if not 0.12<=duration<=1.5: errors.append(f'{p}: duration out of range: {duration}')
  measured=subprocess.run(['ffmpeg','-hide_banner','-nostats','-i',str(p),'-af','volumedetect','-f','null','-'],text=True,capture_output=True,check=True)
  import re
  peak_match=re.search(r'max_volume: ([+-]?[0-9.]+) dB',measured.stderr)
  if not peak_match: errors.append(f'{p}: no decoded peak measurement')
  else:
   peak=float(peak_match.group(1)); peaks.append(peak)
   if peak > -1.0: errors.append(f'{p}: peak too close to clipping: {peak} dB')
 except Exception as e: errors.append(f'{p}: invalid Ogg/ffprobe result: {e}')
if errors:
 print('\n'.join(errors)); raise SystemExit(1)
print(f'Validated {len(list(assets.rglob("*.png")))} RGBA PNGs, {len(list((assets/"sounds").glob("*.ogg")))} mono Vorbis cues, JSON resources, and decoded peak range {min(peaks):.1f} to {max(peaks):.1f} dBFS.')
