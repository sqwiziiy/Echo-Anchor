#!/usr/bin/env python3
"""Rebuild Echo Anchor's original pixel art and short procedural Vorbis cues."""
from pathlib import Path
import math, random, struct, subprocess, tempfile, wave
from PIL import Image, ImageDraw
ROOT=Path(__file__).resolve().parents[2]
RES=ROOT/'src/main/resources/assets/echo_anchor'
random.seed(2641)
PALETTE={'void':'#101226','amethyst':'#9a67dc','amethyst_dark':'#563b98','cyan':'#71f5ee','ice':'#d6ffff','blue':'#537fce','gold':'#f0c778'}
def rgba(h):
 h=h.lstrip('#'); return tuple(int(h[i:i+2],16) for i in (0,2,4))+(255,)
def save(im,path): path.parent.mkdir(parents=True,exist_ok=True); im.save(path)
def anchor_frame(frame):
 im=Image.new('RGBA',(32,32)); d=ImageDraw.Draw(im)
 # Ancient shard silhouette: dark sculk rim, amethyst facets, copper prongs and a cyan core.
 d.polygon([(15,2),(21,6),(25,14),(22,23),(16,30),(10,25),(6,17),(9,8)],fill=rgba('#17162b'))
 d.polygon([(15,4),(20,8),(22,15),(19,22),(16,27),(12,23),(9,16),(11,9)],fill=rgba(PALETTE['amethyst_dark']))
 d.polygon([(14,6),(18,9),(19,15),(16,22),(13,20),(11,15),(12,10)],fill=rgba(PALETTE['amethyst']))
 # bright, broken inner seam reads as an echo-shard at inventory scale
 d.line([(14,9),(16,12),(14,15),(17,17),(15,21)],fill=rgba(PALETTE['cyan']),width=2)
 d.point((13,10),fill=rgba(PALETTE['ice'])); d.point((17,15),fill=rgba(PALETTE['ice']))
 # restrained copper anchor brackets
 d.line([(8,12),(6,10),(7,8)],fill=rgba('#b97849'),width=2)
 d.line([(22,19),(25,21),(24,24)],fill=rgba('#b97849'),width=2)
 d.point((6,9),fill=rgba('#f0c778')); d.point((24,23),fill=rgba('#f0c778'))
 if frame:
  d.point((9,6),fill=rgba(PALETTE['ice'])); d.point((21,25),fill=rgba(PALETTE['cyan']))
 else:
  d.point((10,6),fill=rgba(PALETTE['cyan'])); d.point((20,25),fill=rgba(PALETTE['ice']))
 return im
def sprite(name,kind):
 im=Image.new('RGBA',(32,32)); p=im.load(); cx=cy=15.5
 for y in range(32):
  for x in range(32):
   dx=x-cx; dy=y-cy; r=math.hypot(dx,dy); a=math.atan2(dy,dx)
   if kind=='rune':
    if abs(r-(10+1.3*math.sin(a*4)))<1.2 and int((a+math.pi)*18)%5!=0: p[x,y]=(102,237,244,210)
    if r<2 and r>0.6:p[x,y]=(198,255,255,180)
   elif kind=='trail':
    if r<10 and ((x*3+y*5)%13)<3: p[x,y]=(113,245,238,max(0,180-int(r*10)))
   elif kind=='spark':
    if abs(dx)<1.4 or abs(dy)<1.4 or abs(abs(dx)-abs(dy))<1.2: p[x,y]=(194,255,255,max(0,235-int(r*12)))
   elif kind=='fracture':
    if abs(dy-math.sin(dx*.35)*3)<1.3 and abs(dx)<13: p[x,y]=(190,164,255,max(0,220-int(abs(dx)*8)))
 for i in range(12):
  x=random.randrange(4,28); y=random.randrange(4,28)
  if kind in ('rune','spark','fracture') and im.getpixel((x,y))[3]==0: im.putpixel((x,y),(207,255,255,130))
 return im
# Animated two-frame held icon
frames=[anchor_frame(0),anchor_frame(1)]
strip=Image.new('RGBA',(32,64)); strip.paste(frames[0],(0,0)); strip.paste(frames[1],(0,32)); save(strip,RES/'textures/item/echo_anchor.png')
(RES/'textures/item/echo_anchor.png.mcmeta').write_text('{"animation":{"frametime":8,"frames":[0,{"index":1,"time":8}]}}\n')
projection=Image.new('RGBA',(32,32)); ImageDraw.Draw(projection).polygon([(15,2),(23,10),(21,25),(16,30),(10,25),(8,10)],fill=(113,245,238,135)); save(projection,RES/'textures/item/echo_projection.png')
# 16x16 vanilla-style progression items. The base pixel clusters are never blurred or color-noised.
def pixel_item(rows, palette, name):
 im=Image.new('RGBA',(16,16)); px=im.load()
 for y,row in enumerate(rows):
  for x,value in enumerate(row):
   if value!='.': px[x,y]=rgba(palette[value])
 save(im,RES/f'textures/item/{name}.png')
pixel_item([
 '................','................','................','....ssssss......','...sccccccs.....','..scppppppcs....','.sccpphhppccs...','..scppppppcs....','...sccccccs.....','....ssssss......','................','................','................','................','................','................'],
 {'s':'#53365f','c':'#bd774e','p':'#8b58a9','h':'#e8bd78'},'resonant_alloy_ingot')
pixel_item([
 '................','.......c........','......ccc.......','.....caac.......','....caeeac......','....caepppeac...','...caepheepac...','..caeephheepac..','..caephheepac...','...caepheepac...','....caeeac......','.....caac.......','......ccc.......','.......c........','................','................'],
 {'c':'#bd774e','a':'#6e4788','e':'#9a67dc','p':'#55dfe0','h':'#e8f6f2'},'echo_core')
# Full player-skin UV sheets. Original pixel clusters provide dependable spectral hue and alpha
# even when a shader ignores per-vertex tint; vanilla PlayerModel supplies all 3D geometry.
def spectral_skin(name, base, shade, highlight):
 im=Image.new('RGBA',(64,64),base); d=ImageDraw.Draw(im)
 # Discrete mineral facets and luminous seams across the UV islands; all pixels stay translucent.
 for y in range(0,64,8):
  for x in range(0,64,8):
   if (x//8*3+y//8*5)%7 in (0,1): d.rectangle((x,y,x+3,y+3),fill=shade)
   if (x//8+y//8)%9==0: d.rectangle((x+4,y+1,x+5,y+3),fill=highlight)
 # Reinforce head, chest and limbs at their familiar skin-UV regions.
 d.rectangle((8,0,15,7),fill=shade); d.rectangle((10,1,13,2),fill=highlight)
 d.rectangle((20,20,27,27),fill=highlight); d.rectangle((22,22,25,23),fill=base)
 d.rectangle((40,20,47,27),fill=shade); d.rectangle((48,20,55,27),fill=highlight)
 d.rectangle((0,20,7,27),fill=shade); d.rectangle((8,20,15,27),fill=highlight)
 save(im,RES/f'textures/entity/{name}.png')
spectral_skin('echo_projection_cyan',(74,219,225,190),(45,117,174,190),(191,255,248,205))
spectral_skin('echo_projection_violet',(155,126,224,190),(73,54,132,190),(227,205,255,205))
for name,kind in [('anchor_rune','rune'),('echo_trail','trail'),('echo_spark','spark'),('time_fracture','fracture')]:
 save(sprite(name,kind),RES/f'textures/particle/{name}.png')
 (RES/f'particles/{name}.json').write_text('{"textures":["echo_anchor:particle/'+name+'"]}\n')
save(Image.open(RES/'textures/particle/echo_trail.png').copy(),RES/'textures/particle/rewind_wisp.png')
(RES/'particles/rewind_wisp.json').write_text('{"textures":["echo_anchor:particle/rewind_wisp"]}\n')
# 6 original 16px UI glyphs: ring, needle, loop, cooldown, rescue, motion-friendly
for name in ['timeline','needle','rewind','cooldown','rescue','gentle']:
 im=Image.new('RGBA',(16,16)); d=ImageDraw.Draw(im)
 col=rgba(PALETTE['cyan']); violet=rgba(PALETTE['amethyst'])
 if name=='timeline': d.arc((2,2,14,14),-90,245,fill=col,width=2); d.ellipse((6,6,10,10),fill=violet)
 elif name=='needle': d.polygon([(8,1),(12,8),(8,15),(4,8)],fill=col); d.line((8,4,8,12),fill=violet)
 elif name=='rewind': d.polygon([(2,8),(8,3),(8,6),(14,3),(14,13),(8,10),(8,13)],fill=col)
 elif name=='cooldown': d.arc((2,2,14,14),-75,255,fill=violet,width=2); d.line((8,3,8,8,12,10),fill=col,width=2)
 elif name=='rescue': d.polygon([(8,14),(2,8),(3,4),(6,3),(8,6),(10,3),(13,4),(14,8)],fill=(255,181,229,255))
 else: d.line((3,8,6,5,9,11,12,7),fill=col,width=2); d.ellipse((2,7,4,9),fill=violet); d.ellipse((12,6,14,8),fill=violet)
 save(im,RES/f'textures/gui/{name}.png')
# App icon 128 square; draw at 32x and upscale nearest
icon=Image.new('RGBA',(32,32),rgba(PALETTE['void'])); icon.alpha_composite(anchor_frame(0));
save(icon.resize((128,128),Image.Resampling.NEAREST),RES/'icon.png')
# procedural synth: short mono layered crystalline pulses with envelopes and pitch curves
sounds={
 'anchor_place':(.68,220,'place'),'record_tick':(.22,510,'tick'),'rewind_start':(.84,160,'rise'),
 'rewind_loop':(1.15,290,'loop'),'rewind_finish':(.82,390,'finish'),'rescue':(.9,260,'rescue'),'echo_dissolve':(.72,330,'fade')}
SR=44100
def synth(duration,base,style):
 n=int(duration*SR); out=[]
 for i in range(n):
  t=i/SR; u=i/max(1,n-1)
  # shaped attack/sustain/release; soft, bounded levels
  attack=min(1,t/(.018 if style!='loop' else .04)); release=min(1,(duration-t)/(.14 if style in ('finish','rescue','fade') else .09)); env=max(0,min(attack,release))
  curve={'rise':1.9-1.1*u,'fade':.7+.6*u,'finish':.72+.22*u,'rescue':1.25-.45*u,'loop':1+.035*math.sin(t*2*math.pi*.9)}.get(style,1)
  phase=2*math.pi*base*curve*t + .035*math.sin(2*math.pi*4.3*t)
  bell=math.sin(phase)+.42*math.sin(phase*2.01+.4)+.18*math.sin(phase*3.97+1.1)
  glass=math.sin(2*math.pi*(base*2.72+28*math.sin(t*3))*t+.2)*math.exp(-t*3.2)
  breath=(random.random()*2-1)*.035*math.exp(-t*2.3)
  # restrained shimmer overtone, no clipped peak
  value=(.57*bell+.24*glass+breath)*env*(.48+.52*curve/1.9)
  out.append(max(-.82,min(.82,value)))
 return out
for name,(dur,freq,style) in sounds.items():
 pcm=synth(dur,freq,style)
 with tempfile.NamedTemporaryFile(suffix='.wav',delete=False) as f: wav=Path(f.name)
 with wave.open(str(wav),'wb') as w:
  w.setnchannels(1);w.setsampwidth(2);w.setframerate(SR);w.writeframes(b''.join(struct.pack('<h',int(x*32767)) for x in pcm))
 subprocess.run(['ffmpeg','-loglevel','error','-y','-i',str(wav),'-c:a','libvorbis','-q:a','5','-ar','44100',str(RES/f'sounds/{name}.ogg')],check=True);wav.unlink()
print('Generated sprites, animated item, icon and seven mono Vorbis cues')
