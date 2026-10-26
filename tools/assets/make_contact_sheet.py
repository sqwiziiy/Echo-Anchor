#!/usr/bin/env python3
"""Create a labeled nearest-neighbor preview of the project's real pixel assets."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
ROOT=Path(__file__).resolve().parents[2]
ASSETS=ROOT/'src/main/resources/assets/echo_anchor'
items=[('Echo Anchor',ASSETS/'textures/item/echo_anchor.png'),('Resonant Alloy',ASSETS/'textures/item/resonant_alloy_ingot.png'),('Echo Core',ASSETS/'textures/item/echo_core.png'),('HUD: timeline',ASSETS/'textures/gui/timeline.png'),('HUD: rewind',ASSETS/'textures/gui/rewind.png'),('HUD: rescue',ASSETS/'textures/gui/rescue.png'),('Anchor rune',ASSETS/'textures/particle/anchor_rune.png'),('Trail',ASSETS/'textures/particle/echo_trail.png'),('Rewind wisp',ASSETS/'textures/particle/rewind_wisp.png'),('Echo spark',ASSETS/'textures/particle/echo_spark.png'),('Time fracture',ASSETS/'textures/particle/time_fracture.png'),('Echo model: cyan',ASSETS/'textures/entity/echo_projection_cyan.png'),('Echo model: violet',ASSETS/'textures/entity/echo_projection_violet.png'),('Mod icon',ASSETS/'icon.png')]
cell_w,cell_h=220,190
columns=4; rows=(len(items)+columns-1)//columns
sheet=Image.new('RGB',(cell_w*columns,cell_h*rows),(24,25,39)); d=ImageDraw.Draw(sheet); font=ImageFont.load_default()
for i,(label,path) in enumerate(items):
 im=Image.open(path).convert('RGBA')
 if label=='Echo Anchor': im=im.crop((0,0,32,32))
 elif label=='Mod icon': im=im.resize((32,32),Image.Resampling.NEAREST)
 im.thumbnail((cell_w-28,cell_h-60),Image.Resampling.NEAREST)
 x=(i%columns)*cell_w; y=(i//columns)*cell_h
 d.text((x+12,y+10),label,fill=(230,235,255),font=font)
 ix=x+(cell_w-im.width)//2; iy=y+38+(cell_h-54-im.height)//2
 sheet.paste(im,(ix,iy),im)
 d.rectangle((x+10,y+36,x+cell_w-10,y+cell_h-12),outline=(74,80,108),width=1)
out=ROOT/'docs/media/echo-anchor-assets.png'; out.parent.mkdir(parents=True,exist_ok=True); sheet.save(out)
print(out)
