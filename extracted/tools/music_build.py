import numpy as np, os, subprocess, wave
from scipy.signal import butter, lfilter, fftconvolve
# Музика для IDB: власний синтез (numpy) -> OGG у app/src/main/assets/music/. Запуск: python3 tools/music_build.py
SR = 32000
OUT = '/home/claude/proj/app/src/main/assets/music/'
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(7)

def mf(m): return 440.0 * 2 ** ((m - 69) / 12.0)
def T(n): return np.arange(n) / SR
def noise(n): return rng.uniform(-1, 1, n)
def lp(x, fc, o=2):
    b, a = butter(o, min(0.95, fc / (SR / 2)), 'low'); return lfilter(b, a, x)
def hp(x, fc):
    b, a = butter(2, min(0.95, fc / (SR / 2)), 'high'); return lfilter(b, a, x)
def bp(x, lo, hi):
    b, a = butter(2, [lo / (SR / 2), min(0.95, hi / (SR / 2))], 'band'); return lfilter(b, a, x)
def sine(f, n, ph=0.0): return np.sin(2 * np.pi * f * T(n) + ph)
def saw(f, n, ph=0.0): return 2 * ((f * T(n) + ph) % 1.0) - 1
def ar(n, a, r):
    e = np.ones(n); na = min(n, max(1, int(a * SR))); nr = min(n, max(1, int(r * SR)))
    e[:na] = np.linspace(0, 1, na); e[n - nr:] *= np.linspace(1, 0, nr) ** 1.5; return e
def dec(n, k): return np.exp(-T(n) * k)
def vph(f, n, depth=0.004, rate=5.2): return np.cumsum(f * (1 + depth * np.sin(2 * np.pi * rate * T(n)))) / SR   # фаза з вібрато (в циклах)

# ---------- інструменти ----------
def pad(notes, dur, bright=1400, a=0.6, r=0.9):
    n = int(dur * SR); x = np.zeros(n)
    for m in notes:
        for d in (-0.005, 0.0, 0.005): x += saw(mf(m) * (1 + d), n, rng.random())
    return lp(x / (3 * len(notes)), bright) * ar(n, a, r)
def strings(notes, dur, a=0.8, r=1.0):
    n = int(dur * SR); x = np.zeros(n)
    for m in notes:
        for d in (-0.006, 0.0, 0.006): x += (vph(mf(m) * (1 + d), n, 0.003, 5.0) % 1.0) * 2 - 1
    return lp(x / (3 * len(notes)), 2600) * ar(n, a, r)
def choir(notes, dur, a=0.9, r=1.2):
    n = int(dur * SR); x = np.zeros(n)
    for m in notes:
        for d in (-0.004, 0.0, 0.004): x += (vph(mf(m) * (1 + d), n, 0.005, 5.5) % 1.0) * 2 - 1
    x /= (3 * len(notes))
    y = bp(x, 600, 850) + 0.7 * bp(x, 1000, 1400) + 0.35 * bp(x, 2300, 2900) + 0.4 * lp(x, 300)
    return y * ar(n, a, r) * 1.8
def brass(m, dur, bright=2200):
    n = int(dur * SR); f = mf(m)
    return lp(saw(f, n) + 0.8 * saw(f * 1.006, n), bright) * ar(n, 0.07, min(0.25, dur * 0.4)) * 0.5
def pluck(m, dur, decay=0.996):
    f = mf(m); n = int(dur * SR); L = SR / f; Li = int(L); ng = n + 2 * Li
    cur = noise(Li)
    if Li > 24: cur = lp(cur, 5500)
    g = np.zeros(ng); pos = 0
    while pos < ng:
        k = min(Li, ng - pos); g[pos:pos + k] = cur[:k]
        cur = decay * 0.5 * (cur + np.roll(cur, -1)); pos += Li
    out = np.interp(np.arange(n) * (Li / L), np.arange(ng), g)
    return out * ar(n, 0.002, min(0.2, dur * 0.3)) * 1.6
def bass(m, dur, color=520, drive=0.0):
    n = int(dur * SR); f = mf(m)
    x = lp(saw(f, n) * 0.5 + sine(f, n) * 0.9 + sine(f * 0.5, n) * 0.3, color)
    x = x * (np.exp(-T(n) * 2.0) * 0.55 + 0.45) * ar(n, 0.006, 0.07)
    return np.tanh(x * (1 + 3 * drive)) if drive else x
def epiano(m, dur):
    n = int(dur * SR); f = mf(m)
    return (sine(f, n) + 0.4 * sine(2 * f, n) * dec(n, 6) + 0.15 * sine(4 * f, n) * dec(n, 10)) * dec(n, 2.6) * ar(n, 0.003, 0.08) * 0.8
def piano(m, dur):
    n = int(dur * SR); f = mf(m); t = T(n); x = np.zeros(n)
    for h in range(1, 7): x += (1 / h ** 1.15) * np.sin(2 * np.pi * f * h * t) * np.exp(-t * (1.3 + 0.7 * h))
    return x * ar(n, 0.002, 0.25) * 0.9
def flute(m, dur):
    n = int(dur * SR); ph = vph(mf(m), n, 0.006, 5.0) * 2 * np.pi
    x = np.sin(ph) + 0.22 * np.sin(2 * ph) + 0.06 * lp(noise(n), 3000)
    return x * ar(n, 0.07, min(0.2, dur * 0.4)) * 0.7
def synth(m, dur, bright=3200):
    n = int(dur * SR); f = mf(m)
    return lp(saw(f, n) + 0.7 * saw(f * 1.01, n) + 0.3 * saw(f * 0.5, n), bright) * ar(n, 0.01, min(0.15, dur * 0.3)) * 0.5
def harmo(m, dur):
    n = int(dur * SR); ph = vph(mf(m), n, 0.008, 5.5)
    x = ((ph % 1.0) * 2 - 1) * 0.6 + np.sign(np.sin(2 * np.pi * ph)) * 0.3
    return lp(x, 2400) * ar(n, 0.05, min(0.2, dur * 0.4)) * 0.6
def kick(f0=130, f1=42, dur=0.38):
    n = int(dur * SR); t = T(n); ph = 2 * np.pi * np.cumsum(f1 + (f0 - f1) * np.exp(-t * 28)) / SR
    return np.sin(ph) * np.exp(-t * 9) + 0.25 * noise(n) * np.exp(-t * 80)
def snare(dur=0.3, soft=False):
    n = int(dur * SR); t = T(n)
    return (bp(noise(n), 1200, 7000) * np.exp(-t * (11 if soft else 16)) * 0.9 + np.sin(2 * np.pi * 190 * t) * np.exp(-t * 28) * 0.5) * (0.55 if soft else 1)
def hat(op=False):
    n = int((0.25 if op else 0.07) * SR); return hp(noise(n), 6500) * np.exp(-T(n) * (14 if op else 70)) * 0.35
def shaker():
    n = int(0.1 * SR); return bp(noise(n), 4000, 9000) * np.exp(-T(n) * 35) * 0.3
def tom(f=90, dur=0.5):
    n = int(dur * SR); t = T(n); ph = 2 * np.pi * np.cumsum(f * (1 + 0.6 * np.exp(-t * 18))) / SR
    return np.sin(ph) * np.exp(-t * 7) + 0.2 * lp(noise(n), 800) * np.exp(-t * 30)
def timp(f=55, dur=1.4):
    n = int(dur * SR); t = T(n); return (np.sin(2 * np.pi * f * t * (1 + 0.15 * np.exp(-t * 12))) * np.exp(-t * 3.0) + 0.3 * lp(noise(n), 400) * np.exp(-t * 14)) * 1.1
def anvil(f=640, dur=0.9):
    n = int(dur * SR); t = T(n); x = np.zeros(n)
    for r, a, k in ((1, 1.0, 5), (2.41, 0.7, 8), (3.93, 0.5, 12), (6.2, 0.3, 18)): x += a * np.sin(2 * np.pi * f * r * t) * np.exp(-t * k)
    return (x * 0.5 + 0.4 * hp(noise(n), 3000) * np.exp(-t * 90)) * 0.8
def bell(m, dur=3.0):
    n = int(dur * SR); t = T(n); f = mf(m); x = np.zeros(n)
    for r, a, k in ((1, 1.0, 1.6), (2.0, 0.55, 2.4), (2.76, 0.5, 3.0), (5.4, 0.3, 4.5), (8.93, 0.2, 6.5)): x += a * np.sin(2 * np.pi * f * r * t) * np.exp(-t * k)
    return x * 0.35 * ar(n, 0.002, 0.3)
def riser(dur):
    n = int(dur * SR); return hp(noise(n), 1500) * np.linspace(0, 1, n) ** 2.2 * 0.5

def reverb(x, rt=2.2):
    n = int(rt * SR); ir = lp(noise(n) * np.exp(-T(n) * 6.9 / rt), 5000); ir[0] = 0; ir /= np.sqrt(np.sum(ir ** 2) + 1e-9)
    return fftconvolve(x, ir)[:len(x)]

class Track:
    def __init__(s, bpm, bars, beats=4):
        s.bpm = bpm; s.beat = 60.0 / bpm; s.bar = s.beat * beats; s.bars = bars
        s.N = int(round(s.bar * bars * SR)); s.tail = int(4.0 * SR)
        s.dry = np.zeros(s.N + s.tail); s.wet = np.zeros(s.N + s.tail); s.drm = np.zeros(s.N + s.tail)
    def put(s, layer, sig, t, g=1.0):
        buf = getattr(s, layer); i = int(t * SR)
        if i < 0 or i >= len(buf): return
        e = min(len(buf), i + len(sig)); buf[i:e] += sig[:e - i] * g
    def save(s, name, wet=0.42, rt=2.4):
        mix = s.dry + s.drm + s.wet * (1 - wet) + reverb(s.wet, rt) * wet * 1.4
        out = mix[:s.N].copy(); tl = mix[s.N:s.N + s.tail]; out[:len(tl)] += tl   # хвіст реверберації загортаємо на початок
        out = hp(out, 28); out = out / (np.max(np.abs(out)) + 1e-9) * 0.92
        out = np.tanh(out * 1.35) / np.tanh(1.35)
        pcm = (out * 32000).astype(np.int16); wav = OUT + name + '.wav'
        with wave.open(wav, 'wb') as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm.tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wav, '-c:a', 'libvorbis', '-q:a', '3', OUT + name + '.ogg'], check=True)
        os.remove(wav); print(name, round(s.N / SR, 1), 's', os.path.getsize(OUT + name + '.ogg') // 1024, 'KB')

SC = {'min': [0, 2, 3, 5, 7, 8, 10], 'pmin': [0, 3, 5, 7, 10], 'maj': [0, 2, 4, 5, 7, 9, 11], 'pmaj': [0, 2, 4, 7, 9], 'mix': [0, 2, 4, 5, 7, 9, 10], 'phr': [0, 1, 3, 5, 7, 8, 10]}
KIND = {'m': [0, 3, 7], 'M': [0, 4, 7], 'm7': [0, 3, 7, 10], 'M7': [0, 4, 7, 11], '7': [0, 4, 7, 10], '5': [0, 7, 12]}
INST = {'pluck': pluck, 'epiano': epiano, 'piano': piano, 'flute': flute, 'synth': synth, 'brass': brass, 'harmo': harmo}

def compose(name, bpm, prog, reps, st, seed=1):
    r = np.random.default_rng(seed); bars = len(prog) * reps; tr = Track(bpm, bars); bt = tr.beat
    scale = [st['key'] + 12 * o + iv for o in (-1, 0, 1) for iv in SC[st['scale']]]; cur = len(scale) // 2
    for b in range(bars):
        root, kind, bn = prog[b % len(prog)]; ch = [root + iv for iv in KIND[kind]]; t0 = b * tr.bar
        L = st['layers'][min(b // len(prog), len(st['layers']) - 1)]; last = (b % len(prog) == len(prog) - 1)
        if 'pad' in L: tr.put('wet', pad(ch, tr.bar * 1.08, st.get('padbr', 1300)), t0, st.get('padg', 0.16))
        if 'strings' in L: tr.put('wet', strings(ch + [ch[0] + 12], tr.bar * 1.1), t0, st.get('strg', 0.15))
        if 'choir' in L: tr.put('wet', choir(ch, tr.bar * 1.1), t0, st.get('choirg', 0.17))
        if 'arp' in L:
            for i, ix in enumerate(st['arp']):
                m = ch[ix % len(ch)] + 12 * (ix // len(ch)) + st.get('arpoct', 12)
                tr.put('wet', INST[st.get('arpi', 'pluck')](m, st.get('arpdur', 1.6) * bt), t0 + i * st.get('arpstep', 0.5) * bt, st.get('arpg', 0.2))
        if 'strum' in L:
            for beat in st['strum']:
                for k, m in enumerate(ch + [ch[0] + 12, ch[1] + 12]): tr.put('wet', pluck(m + 12, bt * 1.4), t0 + beat * bt + k * 0.014, st.get('strumg', 0.16))
        if 'bass' in L:
            for (beat, off, d) in st['bass']: tr.put('dry', bass(bn + off, d * bt, st.get('bassbr', 520), st.get('drive', 0.0)), t0 + beat * bt, st.get('bassg', 0.42))
        if 'kick' in L:
            for beat in st['kick']: tr.put('drm', kick(), t0 + beat * bt, st.get('kickg', 0.7))
        if 'snare' in L:
            for beat in st['snare']: tr.put('drm', snare(soft=st.get('soft', False)), t0 + beat * bt, st.get('snareg', 0.42))
        if 'hat' in L:
            for i, beat in enumerate(st['hat']): tr.put('drm', hat(op=(beat in st.get('ohat', []))), t0 + beat * bt, st.get('hatg', 0.28) * (1.0 if i % 2 == 0 else 0.7))
        if 'tom' in L:
            for beat in st['tom']: tr.put('drm', tom(st.get('tomf', 90)), t0 + beat * bt, st.get('tomg', 0.5))
        if 'shaker' in L:
            for beat in st['shaker']: tr.put('drm', shaker(), t0 + beat * bt, 0.5)
        if 'anvil' in L:
            for beat in st['anvil']: tr.put('wet', anvil(st.get('anvf', 640)), t0 + beat * bt, st.get('anvg', 0.3))
        if 'timp' in L:
            for beat in st['timp']: tr.put('drm', timp(), t0 + beat * bt, st.get('timpg', 0.6))
        if 'brass' in L:
            for beat, d in st['stab']:
                for m in ch: tr.put('wet', brass(m + 12, d * bt), t0 + beat * bt, st.get('brassg', 0.17))
        if 'riser' in L and last: tr.put('wet', riser(tr.bar), t0, 0.35)
        if 'lead' in L:
            for k, (beat, d) in enumerate(st['rhythm']):
                cur = int(np.clip(cur + r.choice([-2, -1, -1, 0, 1, 1, 2]), 3, len(scale) - 4))
                if k == 0:
                    pcs = [c % 12 for c in ch]; cands = [i for i in range(len(scale)) if scale[i] % 12 in pcs]
                    cur = min(cands, key=lambda i: abs(i - cur))
                if k > 0 and r.random() < st.get('rest', 0.15): continue
                tr.put('wet', INST[st.get('lead', 'flute')](scale[cur], d * bt), t0 + beat * bt, st.get('leadg', 0.2))
    return tr

E8 = [i * 0.5 for i in range(8)]
# 1. табір, день — тепле фолк-арпеджіо (ля мінор)
P = [(57, 'm', 45), (53, 'M', 41), (48, 'M', 48), (55, 'M', 43), (57, 'm', 45), (53, 'M', 41), (55, 'M', 43), (52, 'M', 40)]
compose('m_camp_day1', 84, P, 3, dict(key=69, scale='pmin', arp=[0, 1, 2, 3, 2, 1, 2, 1], arpg=0.22, bass=[(0, 0, 1.9), (2, 0, 1.9)], tom=[0, 2.5], shaker=E8,
        rhythm=[(0, 1.4), (1.5, 0.9), (2, 1.9), (3.5, 0.45)], lead='flute', leadg=0.17,
        layers=[{'pad', 'arp'}, {'pad', 'arp', 'lead', 'bass', 'shaker'}, {'pad', 'arp', 'lead', 'bass', 'shaker', 'tom'}]), 11).save('m_camp_day1')
# 2. табір, день — кузня: банджо, ковадло, оом-па бас (соль мажор)
P = [(55, 'M', 43), (50, 'M', 50), (52, 'm', 40), (48, 'M', 48), (55, 'M', 43), (50, 'M', 50), (48, 'M', 48), (50, 'M', 50)]
compose('m_camp_day2', 96, P, 3, dict(key=67, scale='pmaj', arp=[0, 2, 1, 2, 0, 2, 1, 2], arpg=0.2, arpdur=0.9, bass=[(0, 0, 0.9), (1, 7, 0.9), (2, 0, 0.9), (3, 7, 0.9)],
        kick=[0, 2], kickg=0.45, anvil=[1, 3], anvf=700, anvg=0.26, shaker=E8, rhythm=[(0, 1.8), (2, 1.8)], lead='brass', leadg=0.16, rest=0.1,
        layers=[{'arp', 'bass', 'kick'}, {'arp', 'bass', 'kick', 'anvil', 'shaker', 'pad'}, {'arp', 'bass', 'kick', 'anvil', 'shaker', 'pad', 'lead'}]), 21).save('m_camp_day2')

# 3. табір, ніч — темний ембієнт: дрон, повільні струнні, дзвони, серцебиття, вітер
tr = Track(60, 16); N = tr.N
tt = T(N + tr.tail)
tr.put('dry', lp(saw(mf(38), N + tr.tail) * 0.5 + sine(mf(38), N + tr.tail), 220) * (0.75 + 0.25 * np.sin(2 * np.pi * tt / 16)), 0, 0.30)
tr.put('dry', sine(mf(45), N + tr.tail) * (0.5 + 0.5 * np.sin(2 * np.pi * tt / 22 + 1)), 0, 0.10)
tr.put('wet', lp(noise(N + tr.tail), 600) * (0.5 + 0.5 * np.sin(2 * np.pi * tt / 20)), 0, 0.12)
for i, ch in enumerate([[50, 53, 57], [46, 50, 53], [43, 46, 50], [45, 49, 52]] * 2): tr.put('wet', strings(ch, 8.6, a=1.8, r=1.8), i * 8.0, 0.16)
for t0, m in zip([5.5, 13.0, 21.2, 29.0, 38.3, 45.6, 53.1, 60.2], [74, 77, 81, 69, 72, 74, 77, 65]): tr.put('wet', bell(m, 4.0), t0, 0.18)
for k in range(32): tr.put('drm', kick(90, 38, 0.4), k * 2.0, 0.45); tr.put('drm', kick(90, 38, 0.4), k * 2.0 + 0.3, 0.3)
for t0 in (24.0, 56.0): tr.put('drm', timp(45), t0, 0.5)
tr.save('m_camp_night', wet=0.5, rt=3.2)

# 4. бій — важкий, ре мінор
P = [(50, 'm', 38), (50, 'm', 38), (46, 'M', 46), (48, 'M', 48), (50, 'm', 38), (50, 'm', 38), (43, 'm', 43), (45, 'M', 45)]
compose('m_battle1', 132, P, 4, dict(key=62, scale='min', bass=[(i * 0.5, o, 0.45) for i, o in enumerate([0, 0, 12, 0, 0, 0, 7, 5])], drive=0.5, bassg=0.38,
        kick=[0, 1, 2, 2.75, 3], snare=[1, 3], hat=E8, ohat=[3.5], stab=[(0, 0.4), (1.5, 0.35)], rhythm=[(i * 0.5, 0.45) for i in range(8)], lead='synth', leadg=0.15, rest=0.3,
        arp=[0, 1, 2, 3, 2, 1, 2, 1], arpi='synth', arpg=0.1, arpdur=0.5, arpstep=0.5,
        layers=[{'kick', 'snare', 'hat', 'bass', 'strings'}, {'kick', 'snare', 'hat', 'bass', 'strings', 'brass'}, {'kick', 'snare', 'hat', 'bass', 'strings', 'brass', 'lead'},
                {'kick', 'snare', 'hat', 'bass', 'strings', 'brass', 'lead', 'arp', 'riser'}]), 31).save('m_battle1')
# 5. бій — агресивний, мі фрігійський
P = [(52, 'm', 40), (52, 'm', 40), (53, 'M', 41), (52, 'm', 40), (52, 'm', 40), (55, 'M', 43), (53, 'M', 41), (47, 'M', 47)]
compose('m_battle2', 148, P, 4, dict(key=64, scale='phr', bass=[(i * 0.5, o, 0.4) for i, o in enumerate([0, 0, 0, 12, 0, 0, 7, 0])], drive=1.0, bassg=0.36,
        kick=[0, 0.5, 1.5, 2, 2.5, 3.5], snare=[1, 3], hat=[i * 0.25 for i in range(16)], hatg=0.2, tom=[3, 3.25, 3.5, 3.75], tomf=80, tomg=0.4,
        stab=[(0, 0.3), (0.75, 0.3), (2, 0.3)], rhythm=[(i * 0.25, 0.22) for i in range(16)], lead='synth', leadg=0.12, rest=0.35,
        layers=[{'kick', 'snare', 'hat', 'bass', 'pad'}, {'kick', 'snare', 'hat', 'bass', 'pad', 'brass'}, {'kick', 'snare', 'hat', 'bass', 'pad', 'brass', 'lead', 'tom'},
                {'kick', 'snare', 'hat', 'bass', 'pad', 'brass', 'lead', 'tom', 'riser'}]), 41).save('m_battle2')
# 6. фінальна ніч — епічний, до мінор: хор, литаври, мідь
P = [(48, 'm', 36), (56, 'M', 44), (51, 'M', 39), (58, 'M', 46)]
compose('m_final', 104, P, 7, dict(key=60, scale='min', bass=[(0, 0, 3.8)], bassg=0.45, kick=[0, 2], snare=[1, 3], timp=[0], timpg=0.7, tom=[1.5, 3.5], tomf=70, tomg=0.4,
        stab=[(0, 1.2), (2, 1.2)], brassg=0.2, rhythm=[(0, 3.8)], lead='brass', leadg=0.2, rest=0.0,
        arp=[0, 1, 2, 3, 2, 1, 2, 1], arpi='pluck', arpg=0.13, arpdur=0.5, arpstep=0.5,
        layers=[{'choir', 'timp'}, {'choir', 'timp', 'strings'}, {'choir', 'timp', 'strings', 'kick', 'snare'}, {'choir', 'timp', 'strings', 'kick', 'snare', 'bass', 'brass'},
                {'choir', 'timp', 'strings', 'kick', 'snare', 'bass', 'brass', 'lead', 'tom'}, {'choir', 'timp', 'strings', 'kick', 'snare', 'bass', 'brass', 'lead', 'tom', 'arp'},
                {'choir', 'timp', 'strings', 'kick', 'snare', 'bass', 'brass', 'lead', 'tom', 'arp'}]), 51).save('m_final')

# 7-9. дорога: три «радіостанції»
P = [(50, 'm7', 38), (46, 'M7', 46), (53, 'M7', 41), (48, 'M', 48), (50, 'm7', 38), (46, 'M7', 46), (55, 'm7', 43), (45, '7', 45)]
compose('m_drive1', 88, P, 4, dict(key=62, scale='pmin', arp=E8 and [0, 2, 1, 3, 2, 1, 3, 2], arpi='epiano', arpg=0.2, arpdur=1.2, bass=[(0, 0, 1.4), (2.5, 0, 1.2)], bassg=0.36,
        kick=[0, 2], kickg=0.5, snare=[1, 3], soft=True, snareg=0.3, hat=E8, hatg=0.2, rhythm=[(0, 1.9), (2, 1.4), (3.5, 0.45)], lead='flute', leadg=0.17,
        layers=[{'pad', 'arp'}, {'pad', 'arp', 'bass', 'kick', 'hat'}, {'pad', 'arp', 'bass', 'kick', 'hat', 'lead'}, {'pad', 'arp', 'bass', 'kick', 'snare', 'hat', 'lead'}]), 61).save('m_drive1')
P = [(57, 'M', 45), (55, 'M', 43), (50, 'M', 50), (57, 'M', 45)]
compose('m_drive2', 100, P, 8, dict(key=69, scale='mix', strum=[0, 1.5, 2, 3.5], strumg=0.15, bass=[(0, 0, 0.9), (1, 7, 0.9), (2, 0, 0.9), (3, 7, 0.9)], bassg=0.36,
        kick=[0, 2], kickg=0.5, snare=[1, 3], soft=True, snareg=0.35, hat=E8, hatg=0.2, rhythm=[(0, 1.4), (1.5, 0.45), (2, 1.9)], lead='harmo', leadg=0.17, padbr=1100,
        layers=[{'strum', 'bass'}, {'strum', 'bass', 'kick', 'hat'}, {'strum', 'bass', 'kick', 'hat', 'snare'}, {'strum', 'bass', 'kick', 'hat', 'snare', 'lead'},
                {'strum', 'bass', 'kick', 'hat', 'snare', 'pad'}, {'strum', 'bass', 'kick', 'hat', 'snare', 'lead', 'pad'}, {'strum', 'bass', 'kick', 'hat', 'snare', 'lead', 'pad'}, {'strum', 'bass', 'pad'}]), 71).save('m_drive2')
P = [(52, 'm', 40), (48, 'M7', 48), (55, 'M', 43), (50, 'M', 50), (52, 'm', 40), (48, 'M7', 48), (47, 'M', 47), (52, 'm', 40)]
compose('m_drive3', 76, P, 3, dict(key=64, scale='pmin', arp=[0, 1, 2, 3, 2, 1, 2, 1], arpi='piano', arpg=0.22, arpdur=1.8, arpstep=0.5, bass=[(0, 0, 3.8)], bassg=0.3,
        kick=[0], kickg=0.35, rhythm=[(0, 1.9), (2, 1.9)], lead='piano', leadg=0.22, rest=0.1,
        layers=[{'strings', 'arp'}, {'strings', 'arp', 'bass', 'kick', 'lead'}, {'strings', 'arp', 'bass', 'kick', 'lead', 'pad'}]), 81).save('m_drive3')
