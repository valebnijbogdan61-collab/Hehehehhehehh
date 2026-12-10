import sys; sys.path.insert(0, '/home/claude/proj/tools')
from glbkit import *
from car_spec import car_items
A = '/home/claude/proj/app/src/main/assets/'
COL = {'body': (0.22, 0.30, 0.18), 'dark': (0.07, 0.07, 0.08), 'chrome': (0.70, 0.70, 0.72), 'light': (1.0, 0.95, 0.7),
       'red': (0.9, 0.05, 0.05), 'seat': (0.34, 0.27, 0.21), 'dash': (0.12, 0.12, 0.13), 'tire': (0.05, 0.05, 0.06),
       'rim': (0.62, 0.62, 0.65), 'wheel': (0.08, 0.08, 0.09)}
EM = {'light': (1.0, 0.95, 0.7), 'red': (0.7, 0.03, 0.03)}
WC = (0.40, 1.02, 0.35)
r = N('Car'); wh = r.node('wheel', WC)
for (key, w, h, d, cx, cy, cz) in car_items():
    if key == 'wheel': wh.box((w, h, d), (cx - WC[0], cy - WC[1], cz - WC[2]), COL['wheel'])
    elif key in ('tire', 'rim'): r.cyl(h / 2, w, (cx, cy, cz), COL[key], rot=(0, 0, 90), n=16)
    else: r.box((w, h, d), (cx, cy, cz), COL[key], emis=EM.get(key))
print('car', write_glb(r, A + 'car.glb'))
