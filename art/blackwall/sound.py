"""Render original Net ambience and short cues. Requires NumPy, SciPy and FFmpeg with libvorbis."""
import json
import subprocess
from pathlib import Path

import numpy as np
from scipy import signal

ASSETS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/cybernetics2077'
RATE = 32000
rng = np.random.default_rng(2077)
tau = 2 * np.pi
sounds = json.loads((ASSETS / 'sounds.json').read_text())
lang = json.loads((ASSETS / 'lang/en_us.json').read_text())


def time(duration):
    return np.arange(round(duration * RATE)) / RATE


def rms(x):
    return np.sqrt(np.mean(x*x))


def noise(t, low, high):
    sos = signal.butter(3, [low, high], fs=RATE, btype='bandpass', output='sos')
    x = signal.sosfilt(sos, rng.standard_normal(len(t)))
    return x / rms(x)


def emit(name, subtitle, x, level=.129):
    # Moderate crest factor, headroom for other effects, no in-game compressor.
    y = .83 * np.tanh(x * (level / rms(x) / .83))
    channels = 1 if x.ndim == 1 else x.shape[1]
    subprocess.run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar',str(RATE),
                    '-ac',str(channels),'-i','-','-c:a','libvorbis','-q:a','5',
                    str(ASSETS / 'sounds' / (name+'.ogg'))], input=y.astype('<f4').tobytes(),check=True)
    key = 'subtitles.cybernetics2077.'+name
    lang[key] = subtitle
    sounds[name] = {'subtitle':key,'sounds':[{'name':'cybernetics2077:'+name,'stream':False}]}


def bell(t, f, decay, onset=.004):
    env = (1-np.exp(-t/onset))*np.exp(-t/decay)
    return env*(np.sin(tau*f*t)+.27*np.sin(tau*f*2.007*t)+.13*np.sin(tau*f*3.17*t))


def fall(t, start, end, speed):
    return np.sin(tau*(end*t+(start-end)*speed*(1-np.exp(-t/speed))))


def bed():
    # A central foundation and two independent bands of distant pressure and data.
    t = time(44)
    centre = (noise(t,37,47)+.62*noise(t,51,56)+.26*noise(t,103,118))
    out = []
    for side in [-1,1]:
        air = noise(t,64,96)*.49 + noise(t,151,204)*.34 + noise(t,314,410)*.19
        slow = np.sin(.51*t+side*.63)+.6*np.sin(1.07*t+side)
        drone = .33*np.sin(tau*54*t+1.8*slow) + .23*np.sin(tau*169*t+slow*4)
        carrier = (noise(t,450,730)*.092+noise(t,1150,1850)*.039)
        channel = (.67+.1*slow)*centre + air*(1+.2*slow)+drone+carrier
        for start in (2.6,8.3,15.7,21.4,30.9,36.7,41.2):
            local = t-start
            pressure = np.exp(-((local-.22*side)/1.46)**2)
            channel += pressure*(.49*noise(t,94,155)+.35*np.sin(tau*84*t+slow*2))
            channel *= 1-.52*np.exp(-((local+.7)/.38)**2)
        # Fleeting fragments of a failed handshake in the distance.
        for _ in range(55):
            i = rng.integers(0,len(t)-RATE)
            u = time(.72)
            grit = noise(u,770,2900)*.21+fall(u, rng.uniform(500,1200),260,.15)
            channel[i:i+len(u)] += rng.uniform(.025,.16)*grit*np.sin(np.pi*u/.72)**3
        # Equal power crossfade four seconds into the bed, preserving phase at the splice.
        n = RATE*4
        a = np.arange(n)*np.pi/(2*n)
        channel[-n:] = channel[-n:]*np.cos(a)+channel[:n]*np.sin(a)
        out.append(channel[n:])
    emit('blackwall_ambience','Blackwall resonates',np.column_stack(out),.089)


def cue(name, subtitle, duration, notes=(), sweeps=(), hiss=(), space=.18, level=.13):
    t = time(duration)
    x = np.zeros_like(t)
    for at,f,d,g in notes:
        i = round(at*RATE)
        x[i:] += g*bell(t[:len(x)-i],f,d)
    for at,f,end,rate,d,g in sweeps:
        i = round(at*RATE)
        u = t[:len(x)-i]
        x[i:] += g*fall(u,f,end,rate)*np.exp(-u/d)*(1-np.exp(-u/.004))
    for at,d,lo,hi,g in hiss:
        x += np.exp(-((t-at)/d)**2)*noise(t,lo,hi)*g
    # Short diffuse tail from a deterministic bank of early reflections.
    ir = noise(t,150,2800)*np.exp(-t/.17)*(t>.024)
    x += signal.fftconvolve(x,ir/np.linalg.norm(ir))[:len(t)]*space
    x *= np.clip(t/.004,0,1)*np.clip((duration-t)/min(.14,duration*.2),0,1)
    emit(name,subtitle,x,level)


bed()
cue('blackwall_breach','Neural authentication builds',6,
    [(i+.02,220*2**(i/12),.24,.38) for i in range(6)]+[(5.63,660,.17,.22),(5.71,880,.16,.24)],
    [(0,38,116,3.4,5,.33),(4.7,132,54,.3,.6,.44)],[(4.6,1.1,190,1200,.12)],level=.085)
# Crossing has a separate arrival event at the server transfer, 48 ticks after touch.
cue('blackwall_touch','Blackwall buckles under contact',2.4,
    [(0,104,.48,.81),(.07,312,.23,.25),(1.105,1080,.087,.28)],
    [(0,284,44,.049,.6,1.25),(.63,66,315,1.42,2.2,.33),(1.05,620,83,.32,.42,.33)],
    [(.045,.034,270,3900,.33),(.76,.39,88,340,.31),(1.11,.025,960,4500,.32),
     (1.98,.37,80,330,.87),(2.16,.19,590,3900,.24)],.14,.164)
cue('blackwall_transfer','Neural link crosses the Blackwall',1.85,
    [(.034,148,.28,.61),(.67,277.18,.35,.18),(.76,415.3,.31,.14),(.89,830.61,.36,.062)],
    [(0,340,41,.034,.35,1.3),(.09,510,46,.09,.18,.37),(.61,59,86,.3,.43,.38)],
    [(.017,.013,800,6400,.49),(.09,.066,92,520,.58),(.8,.21,170,980,.085)],.32,.153)
cue('net_upload','Upload accepted',.16,[(0,1046.5,.028,.35),(.043,1568,.021,.25)],level=.073)
cue('net_reject','Upload rejected',.4,[(0,139,.15,.39),(.091,104,.12,.44)],
    [(0,395,109,.042,.11,.5)],[(.092,.022,490,1540,.2)],.06)
cue('net_anchor','Anchor locks',.95,[(.06,440,.32,.23),(.1,659.25,.19,.25)],
    [(0,510,73,.047,.19,.75)],[(.074,.023,320,2400,.33)])
cue('net_phase','Phase Shift lands',.86,[(.118,523,.25,.23),(.18,1046,.2,.08)],
    [(0,137,909,.074,.116,.36),(.125,310,68,.044,.19,.54)],[(.088,.095,440,2800,.19)],.24)
cue('net_secured','Architecture secured',2.05,[(i*.096,f,.47,.42) for i,f in enumerate((220,329.63,440,659.25,987.77))],
    [(.39,128,55,.075,.48,.46)],[(.35,.22,480,2300,.046)],.23)
cue('palinode_memory','Memory resonates',1.14,[(0,440,.24,.68),(.012,880,.32,.13),(.037,1321,.21,.11)],
    hiss=[(.014,.01,1200,4100,.05)],space=.12)
cue('palinode_warning','Corruption gathers',1.58,[(i*.42,196,.21,.31) for i in range(3)],
    [(0,79,128,.52,.79,.33)],[(.73,.56,320,1080,.09)])
cue('palinode_surge','Corruption wave approaches',1.39,sweeps=[(0,65,178,.48,.49,.33),(.54,240,62,.16,.39,.41)],
    hiss=[(.45,.34,98,540,.41),(.57,.24,480,3200,.12)],level=.121)
cue('palinode_hit','Corruption ruptures the link',.62,sweeps=[(0,280,47,.08,.22,.82)],
    hiss=[(.025,.025,130,3600,.36),(.11,.056,280,1080,.27)])
cue('mercator_packet','Packet transferred',.52,[(0,349,.12,.52),(.082,523,.18,.43)],
    hiss=[(.023,.009,700,4600,.26)],space=.09)
cue('mercator_delivery','Delivery confirmed',1.1,[(0,349,.17,.5),(.077,523,.25,.39),(.176,698,.29,.37)],
    [(.154,171,63,.024,.26,.42)],[(.17,.019,330,3200,.19)])
cue('mercator_gate','Gate unlocks',.64,[(.08,349,.15,.15),(.13,698,.17,.12)],
    [(0,90,320,.088,.18,.3)],[(.031,.022,140,1850,.29),(.14,.035,370,1900,.18)])
cue('mercator_warning','Gate closing soon',.5,[(0,523,.086,.41),(.17,392,.096,.43)],
    hiss=[(.016,.011,350,1900,.15)])
cue('vorax_lock','VORAX detects you',.77,[(0,103,.29,.4),(.13,109,.21,.22)],
    [(0,800,128,.052,.19,.39),(.142,462,100,.06,.21,.48)],[(.12,.091,680,3000,.12)])
cue('vorax_seal','Surveillance seal releases',1.06,[(.06,329.63,.27,.31),(.14,493.88,.28,.27)],
    [(0,525,67,.036,.25,.68)],[(.035,.028,352,3400,.3)])
for path, data in [('sounds.json',sounds), ('lang/en_us.json',lang)]:
    (ASSETS/path).write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n')
