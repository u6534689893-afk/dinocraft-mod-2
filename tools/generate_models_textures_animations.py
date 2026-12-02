#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
DinoCraft - generator modeli GeckoLib (.geo.json), tekstur (.png) i animacji (.animation.json).

Uruchom z katalogu projektu:   python tools/generate_models_textures_animations.py
Wymaga: Python 3.9+, Pillow (pip install pillow), scipy (tylko do podgladu; opcjonalnie).
Wynik trafia do src/main/resources/assets/dinocraft/{geo,textures/entity,animations}.
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'dinocraft')
PREVIEW_DIR = os.path.join(ROOT, 'podglad')


def rnd(v):
    return int(round(v))


# ----------------------------------------------------------------------------
# Model, pakowanie UV
# ----------------------------------------------------------------------------
class Model:
    def __init__(self, name, palette):
        self.name = name
        self.palette = palette
        self.bones = {}
        self.order = []
        self.tex = 128

    def bone(self, name, parent, pivot):
        assert name not in self.bones, 'duplikat kosci ' + name
        if parent is not None:
            assert parent in self.bones, 'brak rodzica %s dla %s' % (parent, name)
        self.bones[name] = {'name': name, 'parent': parent,
                            'pivot': [float(p) for p in pivot], 'cubes': []}
        self.order.append(name)

    def cube(self, bone, origin, size, kind='skin', key=None, rot=None, pivot=None):
        size = [max(1, int(round(v))) for v in size]
        c = {'origin': [float(v) for v in origin], 'size': size, 'kind': kind,
             'key': key, 'rot': rot, 'pivot': pivot}
        self.bones[bone]['cubes'].append(c)
        return c

    def big(self, bone, origin, size, kind='skin', key=None, limit=140):
        """Duze bryly dzielimy wzdluz Z na rowne kawalki, ktore wspolnie uzywaja jednego obszaru tekstury
        (mniejsze zuzycie UV -> tekstura 256 zamiast 512)."""
        w, h, d = size
        n = None
        for cand in range(1, d + 1):
            if d % cand == 0 and 2 * (d // cand + w) <= limit:
                n = cand
                break
        if n is None:
            n = 1
            while 2 * (math.ceil(d / n) + w) > limit:
                n += 1
        base = d // n
        rest = d - base * n
        z = origin[2]
        for i in range(n):
            dd = base + (1 if i < rest else 0)
            self.cube(bone, (origin[0], origin[1], z), (w, h, dd), kind, key or bone)
            z += dd

    def cube_count(self):
        return sum(len(b['cubes']) for b in self.bones.values())

    # --- pakowanie ---
    def pack(self):
        items = {}
        for bname in self.order:
            for i, c in enumerate(self.bones[bname]['cubes']):
                w, h, d = c['size']
                k = (c['key'] or '%s#%d' % (bname, i), w, h, d)
                c['_k'] = k
                items.setdefault(k, {'W': 2 * (d + w), 'H': d + h, 'cubes': [], 'kind': c['kind']})
                items[k]['cubes'].append(c)
        pos = None
        for ts in (128, 256, 512):
            pos = self._try(items, ts)
            if pos is not None:
                self.tex = ts
                break
        if pos is None:
            raise RuntimeError('Nie miesci sie w teksturze 512: ' + self.name)
        for k, (x, y) in pos.items():
            for c in items[k]['cubes']:
                c['uv'] = [x, y]
        self.items = items
        self.pos = pos
        self.used = sum(v['W'] * v['H'] for v in items.values())

    @staticmethod
    def _try(items, ts):
        """Pakowanie MaxRects (best short side fit), probujemy kilku kolejnosci."""
        orders = [
            lambda k: (-items[k]['W'] * items[k]['H'], -items[k]['H']),
            lambda k: (-items[k]['H'], -items[k]['W']),
            lambda k: (-items[k]['W'], -items[k]['H']),
            lambda k: (-max(items[k]['W'], items[k]['H']), -items[k]['H']),
        ]

        def contains(a, b):
            return a[0] <= b[0] and a[1] <= b[1] and a[0] + a[2] >= b[0] + b[2] and a[1] + a[3] >= b[1] + b[3]

        for keyfn in orders:
            free = [(0, 0, ts + 1, ts + 1)]  # +1: margines 1 px nie wymaga miejsca na krawedzi
            pos = {}
            ok = True
            for k in sorted(items, key=keyfn):
                W, H = items[k]['W'] + 1, items[k]['H'] + 1
                best = None
                for (x, y, w, h) in free:
                    if W <= w and H <= h:
                        sc = (min(w - W, h - H), max(w - W, h - H))
                        if best is None or sc < best[0]:
                            best = (sc, x, y)
                if best is None:
                    ok = False
                    break
                _, bx, by = best
                pos[k] = (bx, by)
                new = []
                for (fx, fy, fw, fh) in free:
                    if bx >= fx + fw or bx + W <= fx or by >= fy + fh or by + H <= fy:
                        new.append((fx, fy, fw, fh))
                        continue
                    if bx > fx:
                        new.append((fx, fy, bx - fx, fh))
                    if bx + W < fx + fw:
                        new.append((bx + W, fy, fx + fw - (bx + W), fh))
                    if by > fy:
                        new.append((fx, fy, fw, by - fy))
                    if by + H < fy + fh:
                        new.append((fx, by + H, fw, fy + fh - (by + H)))
                free = [r for i, r in enumerate(new)
                        if not any(j != i and contains(new[j], r) and (new[j] != r or j < i) for j in range(len(new)))]
            if ok:
                return pos
        return None

    # --- eksport geo ---
    def geo_json(self):
        xs, ys, zs = [], [], []
        bones = []
        for bname in self.order:
            b = self.bones[bname]
            jb = {'name': b['name']}
            if b['parent']:
                jb['parent'] = b['parent']
            jb['pivot'] = b['pivot']
            if b['cubes']:
                jb['cubes'] = []
                for c in b['cubes']:
                    jc = {'origin': c['origin'], 'size': c['size'], 'uv': c['uv']}
                    if c['rot']:
                        jc['pivot'] = c['pivot']
                        jc['rotation'] = c['rot']
                    jb['cubes'].append(jc)
                    xs += [c['origin'][0], c['origin'][0] + c['size'][0]]
                    ys += [c['origin'][1], c['origin'][1] + c['size'][1]]
                    zs += [c['origin'][2], c['origin'][2] + c['size'][2]]
            bones.append(jb)
        vis_w = math.ceil(max(max(xs) - min(xs), max(zs) - min(zs)) / 16.0) + 2
        vis_h = math.ceil((max(ys) - min(ys)) / 16.0) + 2
        return {
            'format_version': '1.12.0',
            'minecraft:geometry': [{
                'description': {
                    'identifier': 'geometry.' + self.name,
                    'texture_width': self.tex,
                    'texture_height': self.tex,
                    'visible_bounds_width': vis_w,
                    'visible_bounds_height': vis_h,
                    'visible_bounds_offset': [0, vis_h / 2.0 - 0.5, 0],
                },
                'bones': bones,
            }],
        }


# ----------------------------------------------------------------------------
# Malowanie tekstur
# ----------------------------------------------------------------------------
def hash2(x, y, seed):
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def shade(col, f):
    return tuple(max(0, min(255, int(c * f))) for c in col)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def smooth(x, a, b):
    t = max(0.0, min(1.0, (x - a) / (b - a)))
    return t * t * (3 - 2 * t)


def scale_pattern(x, y, sz):
    row = y // sz
    off = (sz // 2) if (row % 2) else 0
    cx = (x + off) % sz
    cy = y % sz
    dx = (cx - sz / 2.0 + 0.5) / (sz / 2.0)
    dy = (cy - sz / 2.0 + 0.5) / (sz / 2.0)
    d = math.sqrt(dx * dx + dy * dy)
    return max(0.0, min(1.0, 1.0 - d * 0.55))


def faces_of(u, v, w, h, d):
    return {
        'top': (u + d, v, w, d),
        'bottom': (u + d + w, v, w, d),
        'east': (u, v + d, d, h),
        'north': (u + d, v + d, w, h),
        'west': (u + d + w, v + d, d, h),
        'south': (u + 2 * d + w, v + d, w, h),
    }


def pixel_color(kind, face, lx, ly, w, h, pal, seed, x, y):
    t = ly / float(max(1, h - 1))
    e = min(lx, ly, w - 1 - lx, h - 1 - ly)
    edge = 0.78 if e == 0 else (0.91 if e == 1 else 1.0)
    noise = (hash2(x, y, seed) - 0.5) * 0.10 + (hash2(lx // 3, ly // 3, seed + 1) - 0.5) * 0.12

    if kind == 'eye':
        cx = (w - 1) / 2.0
        cy = (h - 1) / 2.0
        r = math.sqrt(((lx - cx) / max(1.0, w / 2.0)) ** 2 + ((ly - cy) / max(1.0, h / 2.0)) ** 2)
        col = mix(shade(pal['eye'], 1.15), shade(pal['eye'], 0.62), r * 0.9)
        slit = max(1, w // 3)
        if abs(lx - cx) <= (slit - 1) / 2.0 + 0.01 and 0 < ly < h - 1:
            col = (8, 6, 6)
        elif lx == 0 and ly == 0:
            col = (255, 255, 235)
        if e == 0 and h > 2:
            col = shade(col, 0.55)
        return col

    if kind == 'nostril':
        return (24, 18, 17)
    if kind in ('mouth', 'tongue'):
        base = pal['mouth'] if kind == 'mouth' else pal['tongue']
        wet = 1.0 + 0.18 * math.sin((lx + ly) * 0.9 + seed)
        return shade(base, (0.85 + 0.3 * hash2(x, y, seed)) * wet * edge)
    if kind in ('ivory', 'claw'):
        base = pal['ivory'] if kind == 'ivory' else pal.get('claw', pal['ivory'])
        col = mix(base, shade(base, 0.62), (t ** 1.6) * 0.8)
        if w > 2 and lx == w // 2:
            col = shade(col, 0.88)
        return shade(col, (1 + noise * 0.6) * edge)
    if kind in ('horn', 'spike'):
        base = pal['horn'] if kind == 'horn' else pal.get('spike', pal['horn'])
        col = mix(base, shade(base, 0.55), t * 0.65)
        if ly % 4 == 0:
            col = shade(col, 0.84)
        return shade(col, (1 + noise) * edge)
    if kind == 'feather':
        fp = pal['feather']
        idx = ((ly // 3) + (lx // 5)) % len(fp)
        col = fp[idx]
        if w > 2 and lx == w // 2:
            col = shade(col, 0.6)
        col = shade(col, 0.85 + 0.3 * hash2(x, y, seed))
        return shade(col, edge)
    if kind == 'frill':
        ang = math.atan2(lx - (w - 1) / 2.0, (h - 1) - ly + 1.0)
        band = math.sin(ang * 11.0)
        base = mix(pal['base'], pal['frill'], 0.5 + 0.5 * band)
        rim = smooth(max(abs(lx - (w - 1) / 2.0) / max(1.0, w / 2.0), 1.0 - t), 0.78, 1.0)
        col = mix(base, shade(pal['frill'], 1.25), rim * 0.7)
        return shade(col, (1 + noise) * edge)
    if kind == 'dark':
        sp = scale_pattern(lx + seed % 7, ly + seed % 5, pal['scale'])
        return shade(pal['dark'], (0.85 + 0.25 * sp) * (1 + noise) * edge)

    # --- skorka ('skin', 'belly', 'jaw_up', 'jaw_low') ---
    if kind == 'jaw_up' and face == 'bottom':
        return pixel_color('mouth', face, lx, ly, w, h, pal, seed, x, y)
    if kind == 'jaw_low' and face == 'top':
        return pixel_color('mouth', face, lx, ly, w, h, pal, seed, x, y)

    if kind == 'belly':
        base = pal['belly']
    elif face == 'top':
        base = shade(pal['base'], 1.10)
    elif face == 'bottom':
        base = shade(pal['belly'], 0.90)
    else:
        base = mix(pal['base'], pal['belly'], smooth(t, 0.55, 1.0) * pal.get('belly_amt', 0.9))
        base = shade(base, 1.04 - 0.10 * t)  # ambient occlusion pod brzuchem
    sp = scale_pattern(lx + seed % 7, ly + seed % 5, pal['scale'])
    col = shade(base, 0.80 + 0.30 * sp)
    col = shade(col, 1 + noise)

    if pal.get('stripes') and face != 'bottom' and kind != 'belly' and (t < 0.62 or face == 'top'):
        val = math.sin((lx * 0.55 + ly * 0.35 + (seed % 17) * 0.37) * pal['stripe_freq'])
        if val > 0.55:
            col = mix(col, pal['dark'], pal['stripe_amt'])
    if pal.get('spots') and face != 'bottom' and t < 0.7:
        cell = 4
        if hash2(lx // cell, ly // cell, seed + 5) < 0.22:
            ccx = (lx // cell) * cell + cell / 2.0
            ccy = (ly // cell) * cell + cell / 2.0
            if (lx - ccx) ** 2 + (ly - ccy) ** 2 < (cell * 0.55) ** 2:
                col = mix(col, pal['dark'], 0.6)
    if pal.get('wrinkle') and face not in ('top', 'bottom') and h >= 6:
        if hash2(0, ly, seed + 9) < 0.13 and (lx + int(hash2(ly, 3, seed) * 7)) % 7 < 5:
            col = shade(col, 0.80)
    return shade(col, edge)


def paint_model(m):
    img = Image.new('RGBA', (m.tex, m.tex), (0, 0, 0, 0))
    px = img.load()
    seed_base = sum(ord(ch) for ch in m.name)
    for k, (x0, y0) in m.pos.items():
        _name, w, h, d = k
        kind = m.items[k]['kind']
        seed = (seed_base * 31 + sum(ord(ch) for ch in k[0])) & 0xFFFF
        for face, (fx, fy, fw, fh) in faces_of(x0, y0, w, h, d).items():
            for ly in range(fh):
                for lx in range(fw):
                    col = pixel_color(kind, face, lx, ly, fw, fh, m.palette, seed, fx + lx, fy + ly)
                    px[fx + lx, fy + ly] = col + (255,)
    return img


# ----------------------------------------------------------------------------
# Wspolna budowa glowy
# ----------------------------------------------------------------------------
def add_head(m, parent, py, pz, P, F):
    hw, hh, hd = P['head']
    sw, sh, sd = P['snout']
    tooth = P['tooth']
    m.bone('head', parent, (0, py, pz))
    ov = rnd(hd * 0.3)
    hz0 = pz - hd + ov
    m.cube('head', (-hw / 2, py, hz0), (hw, hh, hd), 'skin', 'skull')
    snout_front = hz0 - sd + 2
    m.cube('head', (-sw / 2, py + 1, snout_front), (sw, sh, sd), 'jaw_up', 'snout')
    # zeby gornej szczeki
    nt = P['teeth_up']
    span = (hz0 + max(2, hd // 4)) - snout_front
    step = span / float(max(1, nt))
    for i in range(nt):
        tz = snout_front + 1 + i * step
        for sx in (-1, 1):
            tx = (sw / 2 - 1) if sx > 0 else -sw / 2
            m.cube('head', (tx, py + 1 - tooth, tz), (1, tooth, 1), 'ivory', 'tooth')
    # nozdrza
    nx = max(1, sw // 4)
    for sx in (-1, 1):
        m.cube('head', ((nx if sx > 0 else -nx - 1), py + sh, snout_front - 1), (1, 1, 1), 'nostril', 'nostril')
    if hw >= 12:
        m.cube('head', (-(hw + 2) / 2, py + 1, hz0 + hd // 2 - 2), (hw + 2, max(1, hh - 6), max(2, hd // 2)), 'skin', 'cheek')
        for sx in (-1, 1):
            bx = (hw / 2 - 4) if sx > 0 else -hw / 2
            m.cube('head', (bx, py + hh - 1, hz0 + 3), (4, 2, max(3, hd // 4)), 'skin', 'brow')
    # oczy (osobne kosci, zeby mrugac)
    es = F.get('eye', (2, 3, 3))
    for side, sx in (('l', 1), ('r', -1)):
        ex = sx * (hw / 2.0) - es[0] / 2.0
        ey = py + hh - es[1] - max(1, hh // 8)
        ez = hz0 + F.get('eye_z', max(2, hd // 4))
        m.bone('eye_' + side, 'head', (sx * hw / 2.0, ey + es[1] / 2.0, ez + es[2] / 2.0))
        m.cube('eye_' + side, (ex, ey, ez), es, 'eye', 'eye')
    # dolna szczeka
    m.bone('jaw_lower', 'head', (0, py + 2, hz0 + hd - 4))
    lw = max(2, sw - 2)
    ljh = P['lj_h']
    ljd = (hz0 + hd - 2) - (snout_front + 2)
    ljd -= ljd % 2
    m.big('jaw_lower', (-lw / 2, py + 2 - ljh, snout_front + 2), (lw, ljh, ljd), 'jaw_low', 'jaw', limit=70)
    nl = P['teeth_low']
    stepl = (ljd * 0.7) / float(max(1, nl))
    for i in range(nl):
        tz = snout_front + 3 + i * stepl
        for sx in (-1, 1):
            tx = (lw / 2 - 1) if sx > 0 else -lw / 2
            m.cube('jaw_lower', (tx, py + 2, tz), (1, max(1, tooth - 1), 1), 'ivory', 'tooth_low')
    if lw >= 4 and ljd >= 8:
        m.cube('jaw_lower', (-lw / 2 + 1, py + 2, snout_front + 6), (lw - 2, 1, max(1, min(10, ljd - 8))), 'tongue', 'tongue')
    return hz0, snout_front


def add_tail(m, parent, py, pz, P, F):
    tn = P['tail_n']
    tw0, th0, tl = P['tail_w'], P['tail_h'], P['tail_len']
    for i in range(1, tn + 1):
        f = (i - 1) / float(tn)
        w = max(2, rnd(tw0 * (1 - 0.85 * f)))
        h = max(2, rnd(th0 * (1 - 0.80 * f)))
        name = 'tail%d' % i
        m.bone(name, parent, (0, py, pz))
        m.cube(name, (-w / 2.0, py - h / 2.0, pz), (w, h, tl + 1), 'skin', None)
        if F.get('tail_spikes') and i <= tn - 2:
            m.cube(name, (-1, py + h / 2.0, pz + 1), (2, max(2, rnd(h * 0.4) + 2), 2), 'spike', 'tspike')
        if F.get('feathers') and i >= tn - 2:
            for sx in (-1, 1):
                m.cube(name, ((w / 2.0) if sx > 0 else -w / 2.0 - 5, py - 0.5, pz), (5, 1, tl + 2), 'feather',
                       'tfeather%d' % i, rot=[0, 0, sx * 10], pivot=[sx * w / 2.0, py, pz])
        parent = name
        pz += tl
        py += P['tail_step']


# ----------------------------------------------------------------------------
# Budowa: teropody dwunozne
# ----------------------------------------------------------------------------
def build_biped(name, pal, P, F):
    m = Model(name, pal)
    m.bone('root', None, (0, 0, 0))
    hip = P['hip_y']
    bw, bh, bd = P['body']
    zf = -rnd(bd * 0.6)
    m.bone('body', 'root', (0, hip, 0))
    m.big('body', (-bw / 2.0, hip - rnd(bh * 0.35), zf), (bw, bh, bd), 'skin', 'body')
    if bw >= 8:
        m.big('body', (-(bw - 4) / 2.0, hip - rnd(bh * 0.35) - 1, zf + 4), (bw - 4, 2, bd - 8), 'belly', 'belly')
    body_top = hip + rnd(bh * 0.65)

    cw, ch, cd = P['chest']
    chest_front = zf - cd + 4
    m.bone('chest', 'body', (0, body_top - 6, zf + 4))
    m.cube('chest', (-cw / 2.0, body_top + 2 - ch, chest_front), (cw, ch, cd), 'skin', 'chest')

    # szyja
    nw, nh, nd = P['neck']
    py = body_top - 4
    pz = chest_front + 6
    parent = 'chest'
    for i in range(P['neck_n']):
        w = max(2, nw - (i // 2) * P['neck_taper'])
        name_n = 'neck%d' % (i + 1)
        m.bone(name_n, parent, (0, py, pz))
        m.cube(name_n, (-w / 2.0, py, pz - nd / 2.0), (w, nh, nd), 'skin', 'neck')
        if F.get('spikes'):
            m.cube(name_n, (-1, py + nh, pz - 1), (2, max(3, nh // 2), 3), 'spike', 'nspike')
        parent = name_n
        py += P['neck_rise']
        pz -= P['neck_fwd']

    hz0, snout_front = add_head(m, parent, py, pz, P, F)
    hw, hh, hd = P['head']
    if F.get('crest'):
        for i in range(3):
            m.cube('head', (-0.5, py + hh - 1, hz0 + hd - 3 - i * 2), (1, max(2, hh // 2 + i), 2), 'feather', 'crest%d' % i,
                   rot=[-20, 0, 0], pivot=[0, py + hh, hz0 + hd - 3 - i * 2])

    # ogon
    rear = zf + bd
    add_tail(m, 'body', hip + rnd(bh * 0.3), rear - 3, P, F)

    # kolce grzbietowe
    if F.get('spikes'):
        n = max(3, bd // 9)
        for i in range(n):
            m.cube('body', (-1, body_top, zf + 5 + i * (bd - 12) / float(n)), (2, max(4, rnd(bh * 0.22)), 3),
                   'spike', 'bspike')

    # nogi
    tw_, _a, td_ = P['thigh']
    sw_, _b, sd_ = P['shin']
    fw_, _c, fd_ = P['foot']
    toe_w, toe_d = P['toe'][0], P['toe'][2]
    toe_h = P['toe_h']
    th = rnd(hip * 0.42)
    sh = rnd(hip * 0.36)
    knee_y = hip - th + 2
    ankle_y = knee_y - sh + 2
    fh = max(2, ankle_y - toe_h)
    for side, sx in (('l', 1), ('r', -1)):
        x = sx * P['leg_x']
        t = 'thigh_' + side
        m.bone(t, 'body', (x, hip, 0))
        m.cube(t, (x - tw_ / 2.0, hip - th, -td_ / 2.0), (tw_, th, td_), 'skin', 'thigh')
        mh = max(2, rnd(th * 0.6))
        m.cube(t, (x - (tw_ + 2) / 2.0, hip - mh, -td_ / 2.0 - 1), (tw_ + 2, mh, td_ + 2), 'skin', 'thighm')
        s = 'shin_' + side
        m.bone(s, t, (x, knee_y, 0))
        m.cube(s, (x - sw_ / 2.0, knee_y - sh, 1), (sw_, sh, sd_), 'skin', 'shin')
        f = 'foot_' + side
        m.bone(f, s, (x, ankle_y, 1 + sd_ / 2.0))
        m.cube(f, (x - fw_ / 2.0, toe_h, 2), (fw_, fh, fd_), 'skin', 'foot')
        for j, dx in enumerate((-(toe_w + 1), 0, toe_w + 1)):
            tb = 'toe_%s%d' % (side, j + 1)
            m.bone(tb, f, (x + dx, toe_h, 2))
            m.cube(tb, (x + dx - toe_w / 2.0, 0, 2 - toe_d), (toe_w, toe_h, toe_d + 1), 'skin', 'toe')
            m.cube(tb, (x + dx - 0.5, 0, 2 - toe_d - P['claw']), (1, max(1, toe_h - 1), P['claw']), 'claw', 'tclaw')
        if F.get('sickle'):
            sb = 'sickle_' + side
            m.bone(sb, f, (x, toe_h + 1, 1))
            sl = F['sickle']
            m.cube(sb, (x - 0.5, toe_h + 1, 1 - sl), (1, 2, sl), 'claw', 'sickle')

    # rece
    A = P['arm']
    ax = P['arm_x']
    ay = body_top + 2 - rnd(ch * 0.45)
    az = chest_front + 6
    for side, sx in (('l', 1), ('r', -1)):
        x = sx * ax
        uw, uh, ud = A['up']
        lw, lh, ld = A['lo']
        hw_, hh_, hd_ = A['hand']
        u = 'upper_arm_' + side
        m.bone(u, 'chest', (x, ay, az))
        m.cube(u, (x - uw / 2.0, ay - uh, az - ud / 2.0), (uw, uh, ud), 'skin', 'uarm')
        ey = ay - uh + 1
        lo = 'lower_arm_' + side
        m.bone(lo, u, (x, ey, az))
        m.cube(lo, (x - lw / 2.0, ey - lh, az - ld / 2.0 - 2), (lw, lh, ld), 'skin', 'larm')
        hy = ey - lh + 1
        hd_b = 'hand_' + side
        m.bone(hd_b, lo, (x, hy, az - 2))
        m.cube(hd_b, (x - hw_ / 2.0, hy - hh_, az - 2 - hd_ / 2.0 - 1), (hw_, hh_, hd_), 'dark', 'hand')
        nc = A['claws']
        spacing = max(1.0, hw_ / float(nc))
        for i in range(nc):
            cx = x + (i - (nc - 1) / 2.0) * spacing - 0.5
            cl = A['claw']
            m.cube(hd_b, (cx, hy - hh_ - cl[1] + 1, az - 2 - hd_ / 2.0 - 1 - cl[2] + 1), (1, cl[1], cl[2]),
                   'claw', 'aclaw')
        if F.get('feathers'):
            wb = 'wing_' + side
            m.bone(wb, lo, (x, ey, az))
            for i in range(4):
                m.cube(wb, (x + sx * (lw / 2.0) - 0.5, ey - lh - 2, az - 1 + i * 2), (1, max(3, lh + 1), 3), 'feather',
                       'wingf', rot=[0, 0, sx * 12], pivot=[x + sx * lw / 2.0, ey, az + i * 2])
    return m


# ----------------------------------------------------------------------------
# Budowa: czworonogi
# ----------------------------------------------------------------------------
def add_quad_legs(m, P, hip, zf, rear, bw):
    lw, ld = P['leg']
    uh = P['leg_upper']
    fh = P['foot_h']
    fw, fd = P['foot_wd']
    lh = hip - uh + 4 - fh
    nails = P['nails']
    zs = {'f': zf + ld / 2.0 + 4, 'r': rear - ld / 2.0 - 4}
    for fr in ('f', 'r'):
        for side, sx in (('l', 1), ('r', -1)):
            x = sx * (bw / 2.0 - lw / 2.0 - P.get('leg_in', 0))
            z = zs[fr]
            tag = fr + side
            u = 'leg_' + tag
            m.bone(u, 'body', (x, hip, z))
            m.cube(u, (x - lw / 2.0, hip - uh, z - ld / 2.0), (lw, uh, ld), 'skin', 'legu')
            s = 'shin_' + tag
            m.bone(s, u, (x, hip - uh + 2, z))
            m.cube(s, (x - (lw - 2) / 2.0, hip - uh + 2 - lh, z - (ld - 2) / 2.0), (lw - 2, lh, ld - 2), 'skin',
                   'legl')
            f = 'foot_' + tag
            ankle = hip - uh + 2 - lh + 2
            m.bone(f, s, (x, ankle, z))
            m.cube(f, (x - fw / 2.0, 0, z - fd / 2.0), (fw, max(2, ankle), fd), 'skin', 'foot')
            for j in range(nails):
                dx = (j - (nails - 1) / 2.0) * (fw / float(nails))
                m.cube(f, (x + dx - 1, 0, z - fd / 2.0 - 1), (2, 2, 2), 'claw', 'nail')
            if fr == 'f':
                m.cube(u, (x - (lw + 2) / 2.0 + (1 if side == 'l' else -1), hip - rnd(uh * 0.7), z - ld / 2.0 - 1),
                       (lw + 2, rnd(uh * 0.7), ld + 2), 'skin', 'muscle')
            else:
                m.cube(u, (x - (lw + 2) / 2.0, hip - rnd(uh * 0.7), z - ld / 2.0 - 1), (lw + 2, rnd(uh * 0.7), ld + 2),
                       'skin', 'muscle')


def build_quad(name, pal, P, F):
    m = Model(name, pal)
    m.bone('root', None, (0, 0, 0))
    hip = P['hip_y']
    bw, bh, bd = P['body']
    zf = -bd // 2
    rear = bd - bd // 2
    m.bone('body', 'root', (0, hip, 0))
    m.big('body', (-bw / 2.0, hip - rnd(bh * 0.45), zf), (bw, bh, bd), 'skin', 'body')
    m.big('body', (-(bw - 6) / 2.0, hip - rnd(bh * 0.45) - 1, zf + 6), (bw - 6, 2, bd - 12), 'belly', 'belly')
    body_top = hip + rnd(bh * 0.55)
    # grzbiet
    m.big('body', (-(bw - 8) / 2.0, body_top - 2, zf + 8), (bw - 8, 4, bd - 16), 'skin', 'back')
    add_quad_legs(m, P, hip, zf, rear, bw)

    # szyja
    nw, nh, nd = P['neck']
    py = hip + rnd(bh * 0.45) - 6
    pz = zf + 8
    parent = 'body'
    for i in range(P['neck_n']):
        w = max(4, nw - (i // 2) * P['neck_taper'])
        nn = 'neck%d' % (i + 1)
        m.bone(nn, parent, (0, py, pz))
        m.cube(nn, (-w / 2.0, py, pz - nd / 2.0), (w, nh, nd), 'skin', 'neck')
        parent = nn
        py += P['neck_rise']
        pz -= P['neck_fwd']

    hz0, snout_front = add_head(m, parent, py, pz, P, F)
    hw, hh, hd = P['head']

    if F.get('triceratops'):
        # dziob
        bk_w, bk_h, bk_d = 9, 10, 10
        m.cube('head', (-bk_w / 2.0, py - 1, snout_front - bk_d + 4), (bk_w, bk_h, bk_d), 'horn', 'beak')
        m.cube('head', (-3.5, py - 4, snout_front - bk_d + 3), (7, 4, 4), 'horn', 'beakhook')
        m.cube('jaw_lower', (-3.5, py - 2, snout_front - 2), (7, 4, 6), 'horn', 'beaklow')
        # rog nosowy (schodkowy)
        for k, sz in enumerate((4, 3, 3, 2)):
            m.cube('head', (-sz / 2.0, py + P['snout'][1] + 1 + k * 2, snout_front + 4 - k * 2), (sz, 3, sz), 'horn',
                   None)
        # rogi nad oczami (schodkowe, do przodu)
        for sx in (-1, 1):
            for k, sz in enumerate((5, 4, 4, 3, 2, 1)):
                x0 = sx * (hw / 2.0 - 2) - sz / 2.0
                m.cube('head', (x0, py + hh - 3 + k * 2, hz0 + 8 - 7 * (k + 1)), (sz, sz, 8), 'horn', None)
        # kryza
        m.bone('frill', 'head', (0, py + hh - 4, hz0 + hd - 4))
        fw_, fh_ = P['frill']
        base_y = py + hh - 10
        m.cube('frill', (-fw_ / 2.0, base_y, hz0 + hd - 3), (fw_, fh_, 3), 'frill', 'plate')
        m.cube('frill', (-(fw_ - 8) / 2.0, base_y + 4, hz0 + hd), (fw_ - 8, fh_ - 4, 2), 'frill', 'plate2')
        nsp = 9
        for i in range(nsp):
            a = math.radians(-80 + i * 160.0 / (nsp - 1))
            cx = (fw_ / 2.0) * math.sin(a)
            cy = base_y + 8 + (fh_ - 8) * math.cos(a)
            m.cube('frill', (cx - 1.5, cy - 1, hz0 + hd - 3), (3, 4, 3), 'horn', 'fspike')
        for sx in (-1, 1):
            for j in range(3):
                m.cube('head', ((hw / 2.0 - 2) if sx > 0 else -hw / 2.0 + 1, py - 1, hz0 + 6 + j * 4), (1, 2, 1),
                       'ivory', 'cheektooth')
    if F.get('brachio'):
        m.cube('head', (-3, py + P['snout'][1] + 1, snout_front + 1), (6, 3, 5), 'skin', 'nosebump')

    # ogon
    add_tail(m, 'body', hip + rnd(bh * 0.2), rear - 4, P, F)
    return m


# ----------------------------------------------------------------------------
# Animacje
# ----------------------------------------------------------------------------
def S(t, T, ph=0.0):
    return math.sin(2 * math.pi * t / T + ph)


class Anim:
    def __init__(self, bones, length, loop):
        self.bones = bones
        self.length = length
        self.loop = loop
        self.tracks = {}

    def _set(self, bone, channel, d):
        self.tracks.setdefault(bone, {}).setdefault(channel, {}).update(d)

    def track(self, bone, channel, fn, step=None):
        if bone not in self.bones:
            return
        step = step or (0.05 if self.length <= 1.3 else 0.1)
        n = max(2, int(round(self.length / step)))
        d = {}
        for i in range(n + 1):
            t = self.length * i / float(n)
            d['%g' % round(t, 3)] = [round(float(v), 3) for v in fn(t)]
        self._set(bone, channel, d)

    def keys(self, bone, channel, points):
        if bone not in self.bones:
            return
        d = {}
        for t, v in points:
            d['%g' % round(t, 3)] = [round(float(x), 3) for x in v]
        self._set(bone, channel, d)

    def json(self):
        out = {'animation_length': self.length, 'bones': {}}
        if self.loop:
            out['loop'] = True
        for b, chans in self.tracks.items():
            out['bones'][b] = {}
            for ch, d in chans.items():
                out['bones'][b][ch] = {k: d[k] for k in sorted(d, key=float)}
        return out


def rot_x(vals, times):
    return [(t, [v, 0, 0]) for t, v in zip(times, vals)]


def blink(a, length):
    pts = [(0, [1, 1, 1]), (length * 0.60, [1, 1, 1]), (length * 0.63, [1, 0.1, 1]),
           (length * 0.67, [1, 1, 1]), (length, [1, 1, 1])]
    for e in ('eye_l', 'eye_r'):
        a.keys(e, 'scale', pts)


def neck_names(bones):
    return sorted([b for b in bones if b.startswith('neck')])


def tail_names(bones):
    return sorted([b for b in bones if b.startswith('tail')], key=lambda s: int(s[4:]))


def tail_wave(a, T, amp, ph0=0.0, lag=0.6):
    for i, tb in enumerate(tail_names(a.bones), start=1):
        a.track(tb, 'rotation', lambda t, i=i: [0.8 * S(t, T / 2.0, -lag * i), amp * (0.5 + 0.12 * i) * S(t, T, ph0 - lag * i), 0])


def biped_idle(bones, nm, T=4.0):
    a = Anim(bones, T, True)
    a.track('body', 'position', lambda t: [0, 0.5 * S(t, T), 0])
    a.track('chest', 'rotation', lambda t: [1.5 * S(t, T, 0.3), 0, 0])
    a.track('chest', 'scale', lambda t: [1 + 0.012 * S(t, T), 1 + 0.022 * S(t, T), 1 + 0.012 * S(t, T)])
    for i, nb in enumerate(neck_names(bones)):
        a.track(nb, 'rotation', lambda t, i=i: [1.0 * S(t, T, 0.4 + 0.3 * i), 2.0 * S(t, T, 0.5 * i), 0])
    a.track('head', 'rotation', lambda t: [1.5 * S(t, T, 0.9), 3.0 * S(t, T, 0.2), 0])
    a.track('jaw_lower', 'rotation', lambda t: [1.0 + 1.0 * max(0.0, S(t, T / 2.0)), 0, 0])
    tail_wave(a, T, 2.0)
    for s in ('l', 'r'):
        a.track('upper_arm_' + s, 'rotation', lambda t: [3.0 * S(t, T, 0.8), 0, 0])
    blink(a, T)
    return a


def biped_walk(bones, nm, T, amp, run=False):
    a = Anim(bones, T, True)
    lean = 8.0 if run else 1.5
    bob = 1.6 if run else 1.0
    a.track('body', 'position', lambda t: [0, bob * S(t, T / 2.0, 0.0), 0])
    a.track('body', 'rotation', lambda t: [lean, 0, (3.0 if run else 2.5) * S(t, T)])
    a.track('chest', 'rotation', lambda t: [0.5 * S(t, T / 2.0), 0, 0])
    for i, nb in enumerate(neck_names(bones)):
        a.track(nb, 'rotation', lambda t, i=i: [-lean * 0.45 + 1.5 * S(t, T / 2.0, 0.6), 2.0 * S(t, T, 0.4 * i), 0])
    a.track('head', 'rotation', lambda t: [-lean * 0.5 + 1.5 * S(t, T / 2.0, 0.9), 3.0 * S(t, T, 0.3), 0])
    a.track('jaw_lower', 'rotation', lambda t: [4.0 if run else 1.0, 0, 0])
    for side, ph in (('l', 0.0), ('r', math.pi)):
        a.track('thigh_' + side, 'rotation', lambda t, ph=ph: [amp * S(t, T, ph), 0, 0])
        a.track('shin_' + side, 'rotation',
                lambda t, ph=ph: [amp * 0.9 * max(0.0, -S(t, T, ph + 0.35)) + 4.0, 0, 0])
        a.track('foot_' + side, 'rotation',
                lambda t, ph=ph: [-amp * 0.5 * S(t, T, ph) - amp * 0.45 * max(0.0, -S(t, T, ph + 0.35)), 0, 0])
        a.track('upper_arm_' + side, 'rotation',
                lambda t, ph=ph: [-amp * (0.45 if run else 0.25) * S(t, T, ph), 0, 0])
        a.track('lower_arm_' + side, 'rotation', lambda t: [(30.0 if run else 8.0), 0, 0])
    tail_wave(a, T, 6.0 if run else 4.0, lag=0.5)
    blink(a, T)
    return a


def biped_attack(bones, nm, claws=False):
    L = 0.8
    a = Anim(bones, L, False)
    a.keys('jaw_lower', 'rotation', rot_x([0, 36, 46, -3, 0], [0, 0.15, 0.35, 0.45, L]))
    a.keys('head', 'rotation', rot_x([0, -14, -18, 16, 0], [0, 0.15, 0.35, 0.45, L]))
    for nb in neck_names(bones):
        a.keys(nb, 'rotation', rot_x([0, -5, -6, 9, 0], [0, 0.15, 0.35, 0.45, L]))
    a.keys('chest', 'rotation', rot_x([0, -3, -4, 5, 0], [0, 0.15, 0.35, 0.45, L]))
    a.keys('body', 'position', [(0, [0, 0, 0]), (0.15, [0, 0, 2]), (0.45, [0, 0, -5]), (L, [0, 0, 0])])
    a.keys('body', 'rotation', rot_x([0, -3, -3, 6, 0], [0, 0.15, 0.35, 0.45, L]))
    for i, tb in enumerate(tail_names(bones), start=1):
        a.keys(tb, 'rotation', rot_x([0, 3, 3, -4, 0], [0, 0.15, 0.35, 0.45, L]))
    if claws:
        for s in ('l', 'r'):
            a.keys('upper_arm_' + s, 'rotation', rot_x([0, -35, -50, 45, 0], [0, 0.15, 0.3, 0.45, L]))
            a.keys('lower_arm_' + s, 'rotation', rot_x([0, 20, 30, 5, 0], [0, 0.15, 0.3, 0.45, L]))
        a.keys('thigh_l', 'rotation', rot_x([0, -10, -60, -20, 0], [0, 0.15, 0.4, 0.55, L]))
        a.keys('shin_l', 'rotation', rot_x([0, 40, 12, 20, 0], [0, 0.15, 0.4, 0.55, L]))
    return a


def biped_roar(bones, nm):
    L = 2.0
    a = Anim(bones, L, False)
    a.keys('head', 'rotation', rot_x([0, -32, -32, -32, 0], [0, 0.5, 1.0, 1.5, L]))
    a.keys('jaw_lower', 'rotation',
           rot_x([0, 42, 36, 44, 36, 44, 38, 0], [0, 0.6, 0.8, 1.0, 1.2, 1.4, 1.6, L]))
    for nb in neck_names(bones):
        a.keys(nb, 'rotation', rot_x([0, -10, -10, 0], [0, 0.5, 1.5, L]))
    a.keys('chest', 'rotation', rot_x([0, -6, -6, 0], [0, 0.6, 1.5, L]))
    a.keys('chest', 'scale', [(0, [1, 1, 1]), (0.6, [1.08, 1.1, 1.08]), (1.5, [1.08, 1.1, 1.08]), (L, [1, 1, 1])])
    a.keys('body', 'rotation', rot_x([0, -4, -4, 0], [0, 0.5, 1.5, L]))
    for s in ('l', 'r'):
        a.keys('upper_arm_' + s, 'rotation', rot_x([0, -20, -20, 0], [0, 0.5, 1.5, L]))
    for i, tb in enumerate(tail_names(bones), start=1):
        a.track(tb, 'rotation', lambda t, i=i: [0, 3.0 * S(t, 1.0, -0.5 * i), 0])
    return a


def quad_idle(bones, nm, T=4.0):
    a = Anim(bones, T, True)
    a.track('body', 'position', lambda t: [0, 0.4 * S(t, T), 0])
    a.track('body', 'scale', lambda t: [1 + 0.008 * S(t, T), 1 + 0.015 * S(t, T), 1])
    for i, nb in enumerate(neck_names(bones)):
        a.track(nb, 'rotation', lambda t, i=i: [1.2 * S(t, T, 0.3 + 0.25 * i), 2.0 * S(t, T, 0.4 * i), 0])
    a.track('head', 'rotation', lambda t: [2.0 * S(t, T, 0.9), 3.0 * S(t, T, 0.2), 0])
    a.track('jaw_lower', 'rotation', lambda t: [1.0 + 1.0 * max(0.0, S(t, T / 2.0)), 0, 0])
    tail_wave(a, T, 2.5)
    blink(a, T)
    return a


def quad_walk(bones, nm, T, amp, run=False):
    a = Anim(bones, T, True)
    bob = 1.2 if run else 0.8
    a.track('body', 'position', lambda t: [0, bob * S(t, T / 2.0), 0])
    a.track('body', 'rotation', lambda t: [(3.0 if run else 0.5), 0, 2.0 * S(t, T)])
    for i, nb in enumerate(neck_names(bones)):
        a.track(nb, 'rotation', lambda t, i=i: [(2.0 if run else 0.0) + 1.5 * S(t, T / 2.0, 0.6),
                                              (3.0 if not run else 2.0) * S(t, T, 0.35 * i), 0])
    a.track('head', 'rotation', lambda t: [1.5 * S(t, T / 2.0, 0.9), 2.0 * S(t, T, 0.3), 0])
    for tag, ph in (('fl', 0.0), ('rr', 0.0), ('fr', math.pi), ('rl', math.pi)):
        a.track('leg_' + tag, 'rotation', lambda t, ph=ph: [amp * S(t, T, ph), 0, 0])
        a.track('shin_' + tag, 'rotation', lambda t, ph=ph: [amp * 0.8 * max(0.0, -S(t, T, ph + 0.3)) + 2.0, 0, 0])
        a.track('foot_' + tag, 'rotation',
                lambda t, ph=ph: [-amp * 0.35 * S(t, T, ph) - amp * 0.4 * max(0.0, -S(t, T, ph + 0.3)), 0, 0])
    tail_wave(a, T, 5.0, lag=0.45)
    blink(a, T)
    return a


def tric_attack(bones, nm):
    L = 1.0
    a = Anim(bones, L, False)
    a.keys('head', 'rotation', rot_x([0, 24, 24, -28, 0], [0, 0.3, 0.5, 0.65, L]))
    for nb in neck_names(bones):
        a.keys(nb, 'rotation', rot_x([0, 12, 12, -10, 0], [0, 0.3, 0.5, 0.65, L]))
    a.keys('body', 'position', [(0, [0, 0, 0]), (0.3, [0, 0, 2]), (0.5, [0, 0, -8]), (0.8, [0, 0, -2]), (L, [0, 0, 0])])
    a.keys('body', 'rotation', rot_x([0, 2, 4, -3, 0], [0, 0.3, 0.5, 0.65, L]))
    for s in ('fl', 'fr'):
        a.keys('leg_' + s, 'rotation', rot_x([0, -20, 10, 0], [0, 0.3, 0.5, L]))
    for i, tb in enumerate(tail_names(bones), start=1):
        a.keys(tb, 'rotation', rot_x([0, -4, 4, 0], [0, 0.3, 0.6, L]))
    return a


def write_animations(nm, anims):
    data = {'format_version': '1.8.0', 'animations': {}}
    for key, a in anims.items():
        data['animations']['animation.%s.%s' % (nm, key)] = a.json()
    path = os.path.join(ASSETS, 'animations', nm + '.animation.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=1)
    return data


# ----------------------------------------------------------------------------
# Definicje dinozaurow
# ----------------------------------------------------------------------------
def scaled(P, s, **over):
    dims = ['hip_y', 'body', 'chest', 'neck', 'neck_rise', 'neck_fwd', 'head', 'snout', 'lj_h', 'tooth',
            'tail_w', 'tail_h', 'tail_len', 'thigh', 'shin', 'foot', 'leg_x', 'toe', 'toe_h', 'claw', 'arm_x']
    out = dict(P)
    for k in dims:
        v = P[k]
        if isinstance(v, tuple):
            out[k] = tuple(max(1, rnd(x * s)) for x in v)
        else:
            out[k] = max(1, rnd(v * s))
    out['arm'] = {
        'up': tuple(max(1, rnd(x * s)) for x in P['arm']['up']),
        'lo': tuple(max(1, rnd(x * s)) for x in P['arm']['lo']),
        'hand': tuple(max(1, rnd(x * s)) for x in P['arm']['hand']),
        'claws': P['arm']['claws'],
        'claw': tuple(max(1, rnd(x * s)) for x in P['arm']['claw']),
    }
    out.update(over)
    return out


REX = dict(hip_y=40, body=(26, 28, 44), chest=(22, 24, 20), neck_n=2, neck=(16, 14, 14), neck_rise=6, neck_fwd=7,
           neck_taper=2, head=(20, 16, 22), snout=(14, 9, 16), lj_h=5, tooth=4, teeth_up=6, teeth_low=5,
           tail_n=7, tail_w=22, tail_h=22, tail_len=11, tail_step=0,
           thigh=(14, 0, 16), shin=(8, 0, 10), foot=(8, 0, 10), leg_x=11, toe=(4, 0, 6), toe_h=3, claw=3,
           arm_x=9, arm=dict(up=(4, 8, 4), lo=(3, 6, 3), hand=(3, 3, 3), claws=2, claw=(1, 3, 2)))

VELO = dict(hip_y=9, body=(5, 6, 14), chest=(4, 5, 5), neck_n=3, neck=(3, 3, 3), neck_rise=2, neck_fwd=2,
            neck_taper=0, head=(4, 4, 5), snout=(3, 2, 4), lj_h=1, tooth=1, teeth_up=4, teeth_low=3,
            tail_n=7, tail_w=4, tail_h=4, tail_len=3, tail_step=0,
            thigh=(3, 0, 3), shin=(2, 0, 3), foot=(2, 0, 3), leg_x=3, toe=(1, 0, 2), toe_h=1, claw=1,
            arm_x=3, arm=dict(up=(1, 3, 1), lo=(1, 3, 1), hand=(1, 1, 2), claws=3, claw=(1, 1, 1)))

UTAH = dict(hip_y=17, body=(9, 11, 24), chest=(8, 9, 9), neck_n=3, neck=(5, 5, 5), neck_rise=3, neck_fwd=3,
            neck_taper=0, head=(7, 7, 9), snout=(5, 4, 7), lj_h=2, tooth=2, teeth_up=5, teeth_low=4,
            tail_n=7, tail_w=7, tail_h=7, tail_len=5, tail_step=0,
            thigh=(5, 0, 5), shin=(3, 0, 5), foot=(3, 0, 5), leg_x=5, toe=(2, 0, 3), toe_h=2, claw=2,
            arm_x=5, arm=dict(up=(2, 5, 2), lo=(2, 4, 2), hand=(2, 2, 2), claws=3, claw=(1, 2, 2)))

TRIC = dict(hip_y=20, body=(30, 26, 52), neck_n=2, neck=(20, 14, 12), neck_rise=1, neck_fwd=5, neck_taper=2,
            head=(22, 16, 26), snout=(14, 10, 12), lj_h=5, tooth=2, teeth_up=0, teeth_low=0,
            tail_n=6, tail_w=14, tail_h=14, tail_len=8, tail_step=0,
            leg=(10, 12), leg_upper=10, foot_h=5, foot_wd=(12, 14), nails=3, leg_in=0, frill=(30, 22))

BRACH = dict(hip_y=64, body=(46, 44, 92), neck_n=7, neck=(22, 18, 16), neck_rise=14, neck_fwd=3, neck_taper=2,
             head=(10, 9, 16), snout=(8, 7, 8), lj_h=3, tooth=2, teeth_up=4, teeth_low=3,
             tail_n=7, tail_w=26, tail_h=26, tail_len=12, tail_step=-1,
             leg=(16, 18), leg_upper=32, foot_h=5, foot_wd=(18, 20), nails=4, leg_in=2)


def palettes():
    ivory = (232, 226, 200)
    return {
        'trex': dict(base=(92, 104, 62), dark=(48, 56, 36), belly=(176, 166, 120), mouth=(170, 60, 70),
                     tongue=(200, 96, 104), ivory=ivory, eye=(232, 172, 40), scale=3, stripes=True, stripe_freq=0.9,
                     stripe_amt=0.55, wrinkle=True, horn=(150, 140, 110), claw=(60, 55, 45)),
        'brachiosaurus': dict(base=(116, 132, 104), dark=(80, 92, 70), belly=(184, 176, 140), mouth=(180, 90, 90),
                              tongue=(205, 110, 110), ivory=ivory, eye=(210, 160, 60), scale=4, stripes=True,
                              stripe_freq=0.5, stripe_amt=0.35, wrinkle=True, horn=(150, 140, 110), claw=(90, 84, 70)),
        'triceratops': dict(base=(139, 121, 84), dark=(88, 72, 50), belly=(198, 182, 142), mouth=(170, 70, 76),
                            tongue=(200, 100, 106), ivory=ivory, eye=(224, 150, 40), scale=3, stripes=True,
                            stripe_freq=0.7, stripe_amt=0.4, wrinkle=True, horn=(225, 215, 185),
                            frill=(176, 84, 58), claw=(70, 62, 48)),
        'velociraptor': dict(base=(122, 84, 50), dark=(46, 34, 26), belly=(204, 184, 142), mouth=(176, 66, 72),
                             tongue=(205, 100, 106), ivory=ivory, eye=(236, 190, 40), scale=2, stripes=True,
                             stripe_freq=1.1, stripe_amt=0.6, horn=(150, 140, 110),
                             feather=[(150, 98, 58), (70, 48, 36), (200, 150, 90)], claw=(40, 34, 28)),
        'utahraptor': dict(base=(152, 62, 40), dark=(40, 30, 28), belly=(220, 192, 152), mouth=(176, 66, 72),
                           tongue=(205, 100, 106), ivory=ivory, eye=(240, 180, 30), scale=2, stripes=True,
                           stripe_freq=0.95, stripe_amt=0.6, horn=(150, 140, 110),
                           feather=[(172, 72, 44), (40, 30, 28), (222, 172, 62)], claw=(40, 34, 28)),
        'indominus_rex': dict(base=(212, 212, 206), dark=(138, 138, 136), belly=(236, 233, 227), mouth=(150, 44, 54),
                              tongue=(180, 80, 90), ivory=ivory, eye=(205, 14, 14), scale=3, stripes=True,
                              stripe_freq=0.85, stripe_amt=0.55, wrinkle=True, spots=False, horn=(190, 190, 186),
                              spike=(172, 172, 170), claw=(80, 80, 80)),
    }


def build_all():
    pal = palettes()
    out = {}
    out['trex'] = build_biped('trex', pal['trex'], REX, {})
    out['velociraptor'] = build_biped('velociraptor', pal['velociraptor'], VELO,
                                      {'feathers': True, 'crest': True, 'sickle': 3, 'eye': (1, 1, 1), 'eye_z': 1})
    out['utahraptor'] = build_biped('utahraptor', pal['utahraptor'], UTAH,
                                    {'feathers': True, 'crest': True, 'sickle': 5, 'eye': (1, 2, 2), 'eye_z': 2})
    indo = scaled(REX, 1.15, neck_n=2, tooth=5, teeth_up=7, teeth_low=6, body=(32, 34, 52))
    indo['arm'] = dict(up=(5, 12, 5), lo=(4, 11, 4), hand=(4, 4, 5), claws=3, claw=(1, 5, 3))
    out['indominus_rex'] = build_biped('indominus_rex', pal['indominus_rex'], indo,
                                       {'spikes': True, 'tail_spikes': True})
    out['triceratops'] = build_quad('triceratops', pal['triceratops'], TRIC, {'triceratops': True})
    out['brachiosaurus'] = build_quad('brachiosaurus', pal['brachiosaurus'], BRACH, {'brachio': True})
    return out


def build_animations(models):
    res = {}
    b = set(models['trex'].bones)
    res['trex'] = {'idle': biped_idle(b, 'trex', 4.0), 'walk': biped_walk(b, 'trex', 1.6, 20),
                   'run': biped_walk(b, 'trex', 0.8, 34, True), 'attack': biped_attack(b, 'trex'),
                   'roar': biped_roar(b, 'trex')}
    b = set(models['velociraptor'].bones)
    res['velociraptor'] = {'idle': biped_idle(b, 'v', 3.0), 'walk': biped_walk(b, 'v', 0.8, 30),
                           'run': biped_walk(b, 'v', 0.4, 50, True), 'attack': biped_attack(b, 'v', True)}
    b = set(models['utahraptor'].bones)
    res['utahraptor'] = {'idle': biped_idle(b, 'u', 3.0), 'walk': biped_walk(b, 'u', 1.0, 28),
                         'run': biped_walk(b, 'u', 0.5, 46, True), 'attack': biped_attack(b, 'u', True)}
    b = set(models['indominus_rex'].bones)
    res['indominus_rex'] = {'idle': biped_idle(b, 'i', 4.0), 'walk': biped_walk(b, 'i', 1.5, 22),
                            'run': biped_walk(b, 'i', 0.7, 36, True), 'attack': biped_attack(b, 'i', True),
                            'roar': biped_roar(b, 'i')}
    b = set(models['triceratops'].bones)
    res['triceratops'] = {'idle': quad_idle(b, 't', 4.0), 'walk': quad_walk(b, 't', 1.4, 18),
                          'run': quad_walk(b, 't', 0.7, 32, True), 'attack': tric_attack(b, 't')}
    b = set(models['brachiosaurus'].bones)
    res['brachiosaurus'] = {'idle': quad_idle(b, 'b', 6.0), 'walk': quad_walk(b, 'b', 2.4, 14)}
    return res


# ----------------------------------------------------------------------------
# Podglad (sylwetki z boku i z przodu) i walidacja
# ----------------------------------------------------------------------------
KIND_COL = {'eye': (240, 190, 40), 'ivory': (240, 235, 210), 'claw': (200, 190, 160), 'horn': (225, 215, 185),
            'spike': (170, 170, 170), 'feather': (190, 130, 80), 'frill': (190, 100, 70), 'mouth': (180, 60, 70),
            'tongue': (200, 100, 110), 'nostril': (30, 25, 25), 'dark': (70, 60, 50)}


def rotate_pt(p, piv, rot):
    x, y, z = p[0] - piv[0], p[1] - piv[1], p[2] - piv[2]
    rx, ry, rz = [math.radians(a) for a in rot]
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    return (x + piv[0], y + piv[1], z + piv[2])


def hull(pts):
    pts = sorted(set(pts))
    if len(pts) <= 2:
        return pts

    def cross(o, a, b):
        return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0])
    lo, up = [], []
    for p in pts:
        while len(lo) >= 2 and cross(lo[-2], lo[-1], p) <= 0:
            lo.pop()
        lo.append(p)
    for p in reversed(pts):
        while len(up) >= 2 and cross(up[-2], up[-1], p) <= 0:
            up.pop()
        up.append(p)
    return lo[:-1] + up[:-1]


def render_view(m, view, size=380):
    cubes = []
    for b in m.bones.values():
        for c in b['cubes']:
            o, s = c['origin'], c['size']
            corners = [(o[0] + dx * s[0], o[1] + dy * s[1], o[2] + dz * s[2])
                       for dx in (0, 1) for dy in (0, 1) for dz in (0, 1)]
            if c['rot']:
                corners = [rotate_pt(p, c['pivot'], c['rot']) for p in corners]
            cubes.append((c, corners))
    if view == 'side':
        proj = lambda p: (p[2], -p[1])
        key = lambda cc: sum(p[0] for p in cc[1]) / 8.0
    else:
        proj = lambda p: (p[0], -p[1])
        key = lambda cc: -sum(p[2] for p in cc[1]) / 8.0
    allp = [proj(p) for _, cs in cubes for p in cs]
    minx, maxx = min(p[0] for p in allp), max(p[0] for p in allp)
    miny, maxy = min(p[1] for p in allp), max(p[1] for p in allp)
    scale = (size - 20) / max(maxx - minx, maxy - miny, 1)
    w = int((maxx - minx) * scale) + 20
    h = int((maxy - miny) * scale) + 20
    img = Image.new('RGB', (w, h), (30, 32, 36))
    dr = ImageDraw.Draw(img)
    base = m.palette['base']
    for c, cs in sorted(cubes, key=key):
        pts = hull([((proj(p)[0] - minx) * scale + 10, (proj(p)[1] - miny) * scale + 10) for p in cs])
        col = KIND_COL.get(c['kind'], base)
        if len(pts) >= 3:
            dr.polygon(pts, fill=col, outline=(15, 15, 15))
    return img


def validate(models, anims):
    ok = True
    for nm, m in models.items():
        for bname, b in m.bones.items():
            for c in b['cubes']:
                u, v = c['uv']
                w, h, d = c['size']
                if u + 2 * (d + w) > m.tex or v + d + h > m.tex:
                    print('!! UV poza tekstura:', nm, bname)
                    ok = False
        for an, a in anims.get(nm, {}).items():
            for bone in a.tracks:
                if bone not in m.bones:
                    print('!! animacja', nm, an, 'zna nieistniejaca kosc', bone)
                    ok = False
    return ok


def main():
    models = build_all()
    for m in models.values():
        m.pack()
    anims = build_animations(models)
    if not validate(models, anims):
        sys.exit(1)
    os.makedirs(os.path.join(ASSETS, 'geo'), exist_ok=True)
    os.makedirs(os.path.join(ASSETS, 'textures', 'entity'), exist_ok=True)
    os.makedirs(PREVIEW_DIR, exist_ok=True)
    previews = []
    print('%-15s %5s %6s %8s %6s  %s' % ('dinozaur', 'kosci', 'kostki', 'tekstura', 'UV%', 'animacje'))
    for nm, m in models.items():
        with open(os.path.join(ASSETS, 'geo', nm + '.geo.json'), 'w', encoding='utf-8') as f:
            json.dump(m.geo_json(), f, indent=1)
        paint_model(m).save(os.path.join(ASSETS, 'textures', 'entity', nm + '.png'))
        write_animations(nm, anims[nm])
        print('%-15s %5d %6d %5dx%-4d %5.0f%%  %s' % (nm, len(m.bones), m.cube_count(), m.tex, m.tex,
                                                     100.0 * m.used / (m.tex * m.tex), ', '.join(anims[nm].keys())))
        previews.append((nm, render_view(m, 'side'), render_view(m, 'front')))
    # arkusz podgladu
    pw = sum(max(s.width, f.width) for _, s, f in previews[:3]) + 40
    sheet_h = 0
    rows = [previews[:3], previews[3:]]
    rowh = [max(s.height for _, s, _f in r) + max(f.height for _, _s, f in r) + 30 for r in rows]
    sheet = Image.new('RGB', (max(sum(s.width + f.width + 10 for _, s, f in r) for r in rows) + 20, sum(rowh)),
                      (20, 22, 26))
    y = 0
    for r, rh in zip(rows, rowh):
        x = 10
        for nm, s, f in r:
            sheet.paste(s, (x, y + 10))
            sheet.paste(f, (x + s.width + 4, y + 10))
            x += s.width + f.width + 10
        y += rh
    sheet.save(os.path.join(PREVIEW_DIR, 'podglad_modeli.png'))
    print('Gotowe. Podglad: podglad/podglad_modeli.png')


if __name__ == '__main__':
    main()
