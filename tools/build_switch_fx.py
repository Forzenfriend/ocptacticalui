"""Rebuild the two original UI effects with Python 3 and libsndfile."""
import ctypes as C
import ctypes.util
from math import cos, exp, log, pi, sin, sqrt, tanh
from pathlib import Path
import random
import sys

rate = 48000
directory = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/ocptacticalui/sounds'
directory.mkdir(exist_ok=True)
lib = C.CDLL(sys.argv[1] if len(sys.argv)>1 else ctypes.util.find_library('sndfile') or 'libsndfile_x64.dll')
class Info(C.Structure):
    _fields_ = [('frames',C.c_int64)] + [(name,C.c_int) for name in 'rate channels format sections seek'.split()]
lib.sf_open.restype = C.c_void_p
lib.sf_open.argtypes = (C.c_char_p,C.c_int,C.POINTER(Info))
lib.sf_close.argtypes = (C.c_void_p,)
for name in ['sf_write_float','sf_read_float']:
    fn = getattr(lib,name)
    fn.argtypes = C.c_void_p,C.POINTER(C.c_float),C.c_int64
    fn.restype = C.c_int64

def build(enter):
    name = ('enter' if enter else 'leave')+'.ogg'
    path = str(directory/name).encode('utf8')
    # Latch, filtered air, short non-musical frequency sweep and terminal click.
    length = .395 if enter else .355
    end = .211 if enter else .174
    rng=random.Random(508 if enter else 335)
    lo=hi=0
    samples=[]
    for i in range(round(length*rate)):
        t=i/rate
        noise=rng.uniform(-1,1)
        lo+=.066*(noise-lo)
        hi+=.43*(noise-hi)
        air=hi-lo
        u=t/end
        a=(1-exp(-t*1650))*exp(-t*45)
        v=a*(.20*sin(2*pi*(245*t-490*t*t))+.56*air)
        v+=.37*sin(2*pi*(117*t-81*t*t))*(1-exp(-t*150))*exp(-t*14)
        if u < 1:
            window=sin(pi*u)**1.45
            f0,f1=(310,1820) if enter else (1520,224)
            k=log(f1/f0)/end
            phase=2*pi*f0*(exp(k*t)-1)/k
            v+=window*(.11*sin(phase)+.035*sin(phase*1.031)+air*(.13+.23*u))
        x=t-end
        if x>0:
            tap=(1-exp(-x*2000))*exp(-x*46)
            v+=tap*(.37*air+.25*sin(2*pi*(348 if enter else 189)*x))
            v+=(1-exp(-x*630))*exp(-x*29)*.076*sin(2*pi*(2020 if enter else 705)*x)
        samples.append(tanh(v*1.9)*min(1,(length-t)*100))
    peak=max(map(abs,samples))
    n=len(samples)
    out=(C.c_float*n)(*(.75*x/peak for x in samples))
    info=Info(0,rate,1,0x200060,0,0)
    fd=lib.sf_open(path,0x20,C.byref(info))
    assert fd and lib.sf_write_float(fd,out,n)==n and lib.sf_close(fd)==0
    info=Info()
    fd=lib.sf_open(path,0x10,C.byref(info))
    assert fd and info.rate==rate and info.channels==1 and info.frames==n
    assert lib.sf_read_float(fd,out,n)==n and lib.sf_close(fd)==0
    peak=max(map(abs,out))
    rms=sqrt(sum(x*x for x in out)/n)
    assert .5<peak<.98 and .04<rms<.28 and abs(out[0])<.03 and abs(out[-1])<.03
    print(name, 'mono 48 kHz',round(n/rate,3),'s peak',round(peak,3),'rms',round(rms,3))
build(True)
build(False)
