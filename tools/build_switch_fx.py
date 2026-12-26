"""Original terminal latch, power-rail and airflow synthesis for OCP Tactical UI.
Run with Python 3, numpy, scipy and soundfile. No samples or network required.
"""
from pathlib import Path
import io
import numpy as np
import soundfile as sf
from scipy import signal

SR = 48000
OUT = Path(__file__).resolve().parents[1]/'src/main/resources/assets/ocptacticalui/sounds'
OUT.mkdir(exist_ok=True,parents=True)

def filt(x, band, order=2):
    return signal.sosfilt(signal.butter(order, band, fs=SR, btype="bandpass", output="sos"),x)

def power(on):
    rng = np.random.default_rng(2082 if on else 2083)
    t = np.arange(int(SR * (.795 if on else .715)))/SR
    def noise(lo,hi):
        x=filt(rng.normal(size=t.shape),(lo,hi),3)
        return x/np.std(x)
    def window(start,attack,decay):
        x=np.maximum(0,t-start)
        return -np.expm1(-x/attack)*np.exp(-x/decay)
    def swell(a,b,p,q):
        u=np.clip((t-a)/(b-a),0,1)
        return (u**p * (1-u)**q)/((p/(p+q))**p*(q/(p+q))**q)
    def resonator(f,q):
        x=signal.lfilter(*signal.iirpeak(f,q,fs=SR),rng.normal(size=len(t)))
        return x/np.std(x)
    def knock(at,f,gain):
        x=np.maximum(0,t-at)
        body=.44*np.sin(2*np.pi*(f*x+1.12*(1-np.exp(-x*100))))
        body+=.25*np.sin(2*np.pi*f*1.89*x)+.09*np.sin(2*np.pi*f*3.79*x)
        return gain*(window(at,.0017,.053)*(body+.08*noise(65,250))+
                     .055*window(at,.001,.024)*noise(360,1300))
    def detent(at,gain,size):
        # Two small physical contacts excite a metal chassis and a ceramic key cap.
        ring=0
        for freq,tail,level in [(661,.018,.075),(1465,.014,.055),(3103,.012,.054),
                                (4462,.024,.032),(7329,.009,.023),(9735,.008,.011)]:
            ring+=level*window(at,.00015,tail)*np.sin(2*np.pi*(t-at)*freq*size)
        return gain*(ring+.2*window(at,.00013,.0026)*noise(1450,9500)
                +.11*window(at+.0036,.00023,.0062)*noise(440,2600)
                +.06*window(at+.008,.0002,.0021)*noise(3800,11500))
    def pneumatic(a,b,up):
        air=np.zeros_like(t)
        # Overlapping bands of turbulent air, without a pitched oscillator sweep.
        for i,(lo,hi) in enumerate([(90,360),(280,760),(680,1430),(1280,2800),
                                    (2300,4900),(4200,8500),(7000,13100)]):
            k=(i if up else 6-i)/6
            amp=[.065,.041,.035,.026,.021,.012,.007][i]
            air+=amp*noise(lo,hi)*swell(a,b,.42+2.2*k,3.2-2.6*k)
        return air
    if on:
        y=detent(.004,.92,1.03)+detent(.025,.41,1.22)+knock(.009,83,.82)
        y+=pneumatic(.019,.296,True)+.57*pneumatic(.086,.359,True)
        # A brief, granular servo draws current, then a wide, stable glass resonance.
        y+=swell(.022,.32,.8,1.2)*(.028*resonator(376,10)+.011*resonator(1115,16))*(1+.43*np.sin(2*np.pi*86*t))
        y+=.026*window(.108,.084,.208)*(resonator(1550,55)+.7*resonator(2331,65)+.63*resonator(3819,65))
        y+=detent(.245,.35,1.54)+detent(.268,.62,.88)+knock(.254,64,.51)
        y+=.033*window(.248,.027,.11)*noise(115,320)
        y+=.012*window(.267,.012,.07)*noise(5700,14500)
    else:
        y=detent(.004,.58,1.24)+detent(.015,.36,.89)
        y+=.022*window(.001,.004,.065)*(resonator(1550,44)+resonator(2331,53))
        y+=.94*pneumatic(.004,.284,False)+.37*pneumatic(.003,.18,False)
        y+=swell(.02,.262,.52,1.1)*(.026*resonator(298,8)+.014*resonator(880,10))*(1+.36*np.sin(2*np.pi*69*t))
        y+=knock(.179,62,.92)+detent(.19,.95,.73)+detent(.221,.43,.63)
        y+=.045*window(.213,.005,.059)*noise(112,282)+.016*window(.23,.004,.043)*noise(1220,4800)
    # Short cabinet reflections with a diffuse, damped tail.
    ir=noise(235,5900)*window(.014,.002,.055)
    ir*=.145/np.linalg.norm(ir)
    for ms,k in [(6,.065),(12,-.076),(19,.089),(32,-.058),(43,.042)]:
        ir[round(SR*ms/1000)]+=k
    y+=signal.fftconvolve(y,ir)[:len(t)]
    y=filt(y,(38,15700))
    y=np.tanh(y*2.75)
    y*=np.clip((t[-1]-t)/.065,0,1)**2
    y*=.79/max(abs(y))
    file=OUT/('enter.ogg' if on else 'leave.ogg')
    buf=io.BytesIO()
    sf.write(buf,y,SR,format="OGG",subtype="VORBIS",compression_level=.12)
    file.write_bytes(buf.getvalue())
    z,sr=sf.read(io.BytesIO(file.read_bytes()))
    assert z.shape==t.shape and sr==SR and abs(z[-1])<.001 and np.max(abs(z))<.98
    print(file.name, len(z)/sr, 'sec. peak',round(np.max(abs(z)),3),'RMS',round(np.mean(z*z)**.5,4))

if __name__=='__main__':
    power(True)
    power(False)
