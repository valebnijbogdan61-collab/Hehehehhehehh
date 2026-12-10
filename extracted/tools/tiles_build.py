import sys, math, random; sys.path.insert(0, '/home/claude/proj/tools')
from glbkit import *
A = '/home/claude/proj/app/src/main/assets/'
# Плитки дороги для поїздки (довжина 12.6 м, центр у (0,0,0), вперед +Z). Назви вузлів: A0-A2 ліс, B0-B1 поле,
# C0-C1 будинки, D міст, E тунель, F0-F1 ґрунтівка, yl жовта лінія, gate ворота табору.
LEN = 12.6
GRASS = (0.17, 0.27, 0.12); FIELD = (0.36, 0.40, 0.18); DIRT = (0.36, 0.28, 0.18); ASPH = (0.13, 0.13, 0.14)
BARK = (0.30, 0.20, 0.10); CONC = (0.42, 0.42, 0.40); GRAV = (0.45, 0.43, 0.38)
root = N('Tiles')

def ground(n, col): n.box((400, 0.4, LEN), (0, -0.2, 0), col)

def road(n):
    n.box((8.4, 0.1, LEN), (0, 0.05, 0), ASPH)
    for sx in (-1, 1):
        n.box((1.4, 0.12, LEN), (sx * 4.9, 0.06, 0), GRAV)
        n.box((0.12, 0.02, LEN), (sx * 3.9, 0.11, 0), (0.82, 0.82, 0.78))
    for z in (-4.5, 1.5): n.box((0.14, 0.02, 3.0), (0, 0.11, z), (0.85, 0.85, 0.8))

def tree(n, x, z, h=None):
    h = h or 3 + random.random() * 2.5
    g = (0.07 + random.random() * 0.08, 0.24 + random.random() * 0.12, 0.09 + random.random() * 0.06)
    n.cyl(0.22, h, (x, h / 2, z), BARK, n=6)
    n.sph(1.5 + random.random() * 0.6, (x, h + 0.6, z), g, la=5, lo=7)
    n.sph(1.05, (x + 0.2, h + 1.8, z), (g[0] + 0.02, g[1] + 0.05, g[2]), la=5, lo=7)

def forest(name, seed, count=14):
    random.seed(seed); n = root.node(name); ground(n, GRASS); road(n)
    for i in range(count):
        side = random.choice((-1, 1)); tree(n, side * (8 + random.random() * 34), (random.random() - 0.5) * LEN)
    for i in range(4):
        side = random.choice((-1, 1))
        n.sph(0.8, (side * (6 + random.random() * 3), 0.4, (random.random() - 0.5) * LEN), (0.10, 0.25, 0.10), sy=0.7, la=4, lo=6)

def field(name, seed):
    random.seed(seed); n = root.node(name); ground(n, FIELD); road(n)
    for sx in (-1, 1):
        for k in range(3):
            n.box((13, 0.05, 3.2), (sx * (16 + k * 14), 0.02, (random.random() - 0.5) * 8), (0.30 + random.random() * 0.15, 0.36 + random.random() * 0.1, 0.14))
    sx = random.choice((-1, 1))
    n.cyl(0.12, 7, (sx * 6.6, 3.5, 0), BARK, n=6); n.box((0.1, 0.1, 2.2), (sx * 6.6, 6.7, 0), BARK)
    for i in range(3): tree(n, random.choice((-1, 1)) * (14 + random.random() * 35), (random.random() - 0.5) * LEN)
    n.cyl(0.6, 1.2, (-sx * (10 + random.random() * 10), 0.6, random.uniform(-4, 4)), (0.75, 0.65, 0.25), rot=(90, 0, 0), n=10)

def houses(name, seed):
    random.seed(seed); n = root.node(name); ground(n, GRASS); road(n)
    for sx in (-1, 1):
        x = sx * (13 + random.random() * 8); w = 5 + random.random() * 3; z = random.uniform(-2.5, 2.5)
        wall = (0.55 + random.random() * 0.3, 0.5 + random.random() * 0.2, 0.4 + random.random() * 0.2)
        n.box((w, 2.8, 5), (x, 1.4, z), wall); n.box((w + 0.6, 0.35, 5.6), (x, 3.0, z), (0.35, 0.12, 0.08))
        n.box((w * 0.6, 0.5, 4.4), (x, 3.4, z), (0.33, 0.11, 0.07))
        for k in (-1, 1):
            lit = random.random() < 0.5
            n.box((0.9, 1.0, 0.06), (x + k * w * 0.25, 1.6, z - sx * 0 - 2.52), (0.9, 0.7, 0.35) if lit else (0.06, 0.08, 0.12), emis=(0.7, 0.5, 0.2) if lit else None)
        n.box((0.12, 1.0, LEN), (sx * 9.5, 0.5, 0), (0.45, 0.30, 0.15))
        n.cyl(0.07, 4.0, (sx * 6.0, 2.0, 5.0), (0.16, 0.17, 0.19), n=6); n.box((0.4, 0.3, 0.4), (sx * 6.0, 4.1, 5.0), (1, 0.85, 0.5), emis=(1, 0.8, 0.4))
    tree(n, random.choice((-1, 1)) * 28, random.uniform(-5, 5))

def bridge(name):
    n = root.node(name)
    for sx in (-1, 1): n.box((51, 3.4, LEN), (sx * 39.5, -1.7, 0), GRASS)
    n.box((400, 0.2, LEN), (0, -3.1, 0), (0.10, 0.22, 0.35), emis=(0.02, 0.05, 0.09))
    n.box((9.4, 0.5, LEN), (0, -0.25, 0), CONC); road(n)
    for sx in (-1, 1):
        n.box((0.2, 0.9, LEN), (sx * 4.6, 0.7, 0), (0.6, 0.6, 0.62))
        for z in (-6, 0, 6): n.box((0.25, 1.3, 0.25), (sx * 4.6, 0.65, z), CONC)
        n.box((1.2, 3.0, 1.4), (sx * 3.0, -1.6, 0), CONC)

def tunnel(name):
    n = root.node(name); ground(n, GRASS); road(n)
    for sx in (-1, 1):
        n.box((1.0, 6.6, LEN), (sx * 5.4, 3.3, 0), CONC)
        n.box((24, 10, LEN), (sx * 17.9, 5, 0), (0.20, 0.28, 0.14))
    n.box((11.8, 0.9, LEN), (0, 7.05, 0), CONC); n.box((60, 3.0, LEN), (0, 8.5, 0), (0.20, 0.28, 0.14))
    for z in (-3.2, 3.2): n.box((1.6, 0.1, 0.5), (0, 6.5, z), (1, 0.9, 0.6), emis=(1, 0.85, 0.5))
    for sx in (-1, 1): n.box((0.1, 0.5, 0.5), (sx * 4.85, 3.0, 0), (1, 0.4, 0.1), emis=(0.9, 0.3, 0.05))

def track(name, seed):
    random.seed(seed); n = root.node(name); ground(n, GRASS)
    n.box((5.2, 0.08, LEN), (0, 0.04, 0), DIRT)
    for sx in (-1, 1): n.box((0.5, 0.03, LEN), (sx * 1.0, 0.09, 0), (0.28, 0.21, 0.13))
    for i in range(18):
        side = random.choice((-1, 1)); tree(n, side * (4.2 + random.random() * 28), (random.random() - 0.5) * LEN, h=4.5 + random.random() * 3.5)

for i in range(3): forest('A%d' % i, 100 + i, 14)
for i in range(2): field('B%d' % i, 200 + i)
for i in range(2): houses('C%d' % i, 300 + i)
bridge('D'); tunnel('E')
for i in range(2): track('F%d' % i, 400 + i)
yl = root.node('yl')
yl.box((0.5, 0.03, LEN + 0.2), (0, 0.115, 0), (1.0, 0.85, 0.05), emis=(0.9, 0.7, 0.0)); yl.box((0.18, 0.035, LEN + 0.2), (0, 0.12, 0), (1, 1, 0.6), emis=(1, 1, 0.55))
for sx in (-1, 1): yl.box((0.14, 0.04, 1.4), (sx * 0.38, 0.125, 2.4), (1, 0.9, 0.2), emis=(1, 0.8, 0.1), rot=(0, -sx * 38, 0))
g = root.node('gate')
for sx in (-1, 1):
    g.box((0.5, 5.4, 0.5), (sx * 4.3, 2.7, 0), BARK); g.box((0.4, 0.3, 0.4), (sx * 4.3, 5.6, 0), (1, 0.85, 0.5), emis=(1, 0.8, 0.4))
g.box((9.2, 0.5, 0.45), (0, 5.2, 0), (0.34, 0.22, 0.10)); g.box((6.0, 0.7, 0.2), (0, 4.4, 0.05), (0.28, 0.18, 0.08))
print('roadtiles', write_glb(root, A + 'roadtiles.glb'))
