#!/usr/bin/env python3
"""Create original pixel art and synthetic mono sound placeholders for Echo Anchor."""
import math, os, random, struct, wave, zlib
from pathlib import Path
root = Path(__file__).resolve().parents[1]
assets = root / 'src/main/resources/assets/echo_anchor'
(assets / 'textures/item').mkdir(parents=True, exist_ok=True)
(assets / 'textures').mkdir(parents=True, exist_ok=True)

def png(path, pixels, size):
    w,h=size
    def chunk(kind,data):
        return struct.pack('>I',len(data))+kind+data+struct.pack('>I',zlib.crc32(kind+data)&0xffffffff)
    raw=b''.join(b'\0'+bytes(c for px in pixels[y*w:(y+1)*w] for c in px) for y in range(h))
    path.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b''))

# Hand-defined 32x32 silhouette: machined violet anchor shell around a faceted cyan echo core.
N=32
pix=[(0,0,0,0)]*(N*N)
def put(x,y,c):
    if 0<=x<N and 0<=y<N: pix[y*N+x]=c
def rect(x0,y0,x1,y1,c):
    for y in range(y0,y1+1):
        for x in range(x0,x1+1): put(x,y,c)
# shadow plate + bevels
rect(11,3,20,5,(35,24,64,255)); rect(8,6,23,8,(54,37,92,255)); rect(6,9,25,22,(65,43,112,255))
rect(8,23,23,25,(47,31,83,255)); rect(11,26,20,28,(39,27,69,255))
# side shading and bright edge
rect(6,10,8,21,(119,88,170,255)); rect(23,10,25,21,(39,28,75,255)); rect(9,7,22,8,(154,121,202,255))
# four rune clamps
for x,y in [(9,8),(22,8),(9,22),(22,22)]: rect(x,y,x+1,y+1,(222,208,255,255))
# cyan faceted core
for y in range(10,22):
    half=max(1,5-abs(15-y)//2)
    for x in range(16-half,17+half):
        if y<13: c=(83,245,242,255)
        elif y<18: c=(45,191,222,255)
        else: c=(112,119,255,255)
        put(x,y,c)
rect(13,13,14,14,(219,255,255,255)); rect(17,17,19,18,(27,117,193,255))
# center glint and small chronometer marks
put(15,11,(255,255,255,255)); put(16,11,(197,255,255,255))
for x,y in [(4,15),(5,15),(26,15),(27,15),(15,1),(16,1),(15,29),(16,29)]: put(x,y,(185,145,255,255))
item=assets/'textures/item/echo_anchor.png'; png(item,pix,(N,N))
# 128px mod icon, nearest-neighbor 4x.
icon=[]
for y in range(128):
    for x in range(128): icon.append(pix[(y//4)*N+(x//4)])
png(assets/'icon.png',icon,(128,128))

# 5 unique, deliberately quiet, one-shot sound cues synthesized from harmonics and filtered noise.
sounds=assets/'sounds'; sounds.mkdir(exist_ok=True)
random.seed(4132)
def render(name, duration, fn):
    rate=22050; count=int(rate*duration); samples=[]
    for i in range(count):
        t=i/rate; v=fn(t,duration)
        samples.append(max(-1.0,min(1.0,v))*0.48)
    wav=sounds/(name+'.wav')
    with wave.open(str(wav),'wb') as out:
        out.setnchannels(1); out.setsampwidth(2); out.setframerate(rate)
        out.writeframes(b''.join(struct.pack('<h',int(v*32767)) for v in samples))
    os.system(f'ffmpeg -hide_banner -loglevel error -y -i "{wav}" -c:a libvorbis -q:a 4 "{sounds/name}.ogg"')
    wav.unlink(missing_ok=True)
def env(t,d): return min(1,t*35)*max(0,1-t/d)**2
render('anchor_place',.55,lambda t,d: env(t,d)*(math.sin(2*math.pi*(660-260*t)*t)+.42*math.sin(2*math.pi*1320*t))*.38)
render('rewind_start',.8,lambda t,d: env(t,d)*(math.sin(2*math.pi*(120+1100*t)*t)+.3*math.sin(2*math.pi*83*t))*.3)
render('rewind_tick',.24,lambda t,d: env(t,d)*(math.sin(2*math.pi*880*t)+.2*math.sin(2*math.pi*1760*t))*.22)
render('rewind_finish',.75,lambda t,d: env(t,d)*(math.sin(2*math.pi*520*t)+.6*math.sin(2*math.pi*780*t)+.25*math.sin(2*math.pi*1040*t))*.32)
render('rescue',1.0,lambda t,d: env(t,d)*(math.sin(2*math.pi*(180+620*t)*t)+.55*math.sin(2*math.pi*90*t))*.32)
render('echo_dissolve',.7,lambda t,d: env(t,d)*(math.sin(2*math.pi*(1000-700*t)*t)+.15*math.sin(2*math.pi*220*t))*.28)
