"""Generador de portadas ilustradas para los juegos ficticios de VORTEX.

Cada escena se dibuja por capas (cielo, estrellas, nebulosa, sol, montañas,
silueta principal, niebla, partículas) con numpy + Pillow. No usa imágenes externas.
Uso: python3 arte.py <carpeta_salida>
"""
import math
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

FUENTES = '/usr/share/fonts/truetype/google-fonts/ofl/'
F_TITULO = FUENTES + 'anton/Anton-Regular.ttf'
F_TEXTO = None
for raiz, _, archivos in os.walk(FUENTES + 'montserrat'):
    for a in archivos:
        if a.startswith('Montserrat[') and a.endswith('.ttf'):
            F_TEXTO = os.path.join(raiz, a)


def hexrgb(h):
    h = h.lstrip('#')
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mezcla(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


# ------------------------------------------------------------------ capas base

def cielo(W, H, colores):
    """Degradado vertical con varios colores (lista de hex)."""
    cs = np.array([hexrgb(c) for c in colores], dtype=float)
    pos = np.linspace(0, 1, len(cs))
    y = np.linspace(0, 1, H)
    col = np.stack([np.interp(y, pos, cs[:, k]) for k in range(3)], axis=1)
    arr = np.repeat(col[:, None, :], W, axis=1)
    return Image.fromarray(arr.astype('uint8'), 'RGB').convert('RGBA')


def capa(W, H):
    return Image.new('RGBA', (W, H), (0, 0, 0, 0))


def estrellas(img, n, rnd, hasta=0.6, color=(255, 255, 255)):
    W, H = img.size
    c = capa(W, H)
    d = ImageDraw.Draw(c)
    for _ in range(n):
        x, y = rnd.random() * W, rnd.random() * H * hasta
        r = rnd.choice([0.6, 0.8, 1, 1, 1.4, 2]) * W / 600
        a = rnd.randint(90, 255)
        d.ellipse([x - r, y - r, x + r, y + r], fill=color + (a,))
    img.alpha_composite(c)


def nebulosa(img, rnd, colores, n=6, alpha=90):
    W, H = img.size
    c = capa(W, H)
    d = ImageDraw.Draw(c)
    for _ in range(n):
        col = hexrgb(rnd.choice(colores))
        x, y = rnd.random() * W, rnd.random() * H * 0.6
        r = (0.15 + rnd.random() * 0.3) * W
        d.ellipse([x - r, y - r * 0.6, x + r, y + r * 0.6], fill=col + (alpha,))
    img.alpha_composite(c.filter(ImageFilter.GaussianBlur(W / 12)))


def sol(img, cx, cy, r, color, brillo=1.0, franjas=False, fondo=None):
    W, H = img.size
    col = hexrgb(color)
    g = capa(W, H)
    dg = ImageDraw.Draw(g)
    R = r * 2.6
    dg.ellipse([cx - R, cy - R, cx + R, cy + R], fill=col + (int(120 * brillo),))
    img.alpha_composite(g.filter(ImageFilter.GaussianBlur(r * 0.9)))
    s = capa(W, H)
    ds = ImageDraw.Draw(s)
    ds.ellipse([cx - r, cy - r, cx + r, cy + r], fill=col + (255,))
    if franjas:  # sol synthwave: franjas recortadas
        fondo = fondo or (20, 10, 40)
        for i in range(7):
            yy = cy + r * (0.1 + i * 0.14)
            h = r * (0.03 + i * 0.022)
            ds.rectangle([cx - r, yy, cx + r, yy + h], fill=(0, 0, 0, 0))
    img.alpha_composite(s)


def ruido1d(n, rnd, octavas=5, rugosidad=0.5):
    total = np.zeros(n)
    amp, frec = 1.0, 2
    for _ in range(octavas):
        puntos = np.array([rnd.uniform(-1, 1) for _ in range(frec + 1)])
        x = np.linspace(0, frec, n)
        i = np.floor(x).astype(int).clip(0, frec - 1)
        t = x - i
        t = t * t * (3 - 2 * t)
        total += amp * (puntos[i] * (1 - t) + puntos[i + 1] * t)
        amp *= rugosidad
        frec *= 2
    return total / 1.6


def montanas(img, rnd, base, amplitud, color, rugosidad=0.5, pico=None, alpha=255):
    W, H = img.size
    alt = ruido1d(W, rnd, 6, rugosidad) * amplitud * H
    if pico:  # forma de volcan/pico en x=pico[0]
        px, ph = pico
        xs = np.arange(W)
        alt -= np.clip(1 - np.abs(xs - px * W) / (W * 0.35), 0, 1) ** 1.3 * ph * H
    puntos = [(x, base * H + alt[x]) for x in range(W)] + [(W, H), (0, H)]
    c = capa(W, H)
    ImageDraw.Draw(c).polygon(puntos, fill=hexrgb(color) + (alpha,))
    img.alpha_composite(c)
    return alt


def niebla(img, y, alto, color, alpha=150):
    W, H = img.size
    c = capa(W, H)
    ImageDraw.Draw(c).rectangle([0, y * H - alto * H / 2, W, y * H + alto * H / 2], fill=hexrgb(color) + (alpha,))
    img.alpha_composite(c.filter(ImageFilter.GaussianBlur(alto * H / 2.2)))


def rejilla(img, horizonte, color, alpha=200):
    W, H = img.size
    c = capa(W, H)
    d = ImageDraw.Draw(c)
    col = hexrgb(color) + (alpha,)
    hy = horizonte * H
    d.rectangle([0, hy, W, H], fill=(12, 4, 30, 255))
    w = max(1, int(W / 300))
    for i in range(-14, 15):
        d.line([(W / 2 + i * W * 0.02, hy), (W / 2 + i * W * 0.22, H)], fill=col, width=w)
    k = 1.0
    y = hy
    while y < H:
        d.line([(0, y), (W, y)], fill=col, width=w)
        k *= 1.32
        y = hy + (k - 1) * H * 0.012
    img.alpha_composite(c)
    brillo = capa(W, H)
    ImageDraw.Draw(brillo).rectangle([0, hy - H * 0.01, W, hy + H * 0.01], fill=hexrgb(color) + (200,))
    img.alpha_composite(brillo.filter(ImageFilter.GaussianBlur(H * 0.012)))


def particulas(img, rnd, n, color, desde=0.4, hasta=1.0, tam=2.5, blur=0):
    W, H = img.size
    c = capa(W, H)
    d = ImageDraw.Draw(c)
    for _ in range(n):
        x, y = rnd.random() * W, (desde + rnd.random() * (hasta - desde)) * H
        r = rnd.uniform(0.4, 1) * tam * W / 600
        d.ellipse([x - r, y - r, x + r, y + r], fill=hexrgb(color) + (rnd.randint(120, 255),))
    if blur:
        c = c.filter(ImageFilter.GaussianBlur(blur))
    img.alpha_composite(c)


def lluvia(img, rnd, n, color='#b8c7e6', alpha=70):
    W, H = img.size
    c = capa(W, H)
    d = ImageDraw.Draw(c)
    for _ in range(n):
        x, y = rnd.random() * W * 1.2, rnd.random() * H
        l = H * rnd.uniform(0.03, 0.07)
        d.line([(x, y), (x - l * 0.25, y + l)], fill=hexrgb(color) + (alpha,), width=1)
    img.alpha_composite(c)


def rayo(img, rnd, x0, color='#e6e9ff'):
    W, H = img.size
    c = capa(W, H)
    d = ImageDraw.Draw(c)
    x, y = x0 * W, 0
    puntos = [(x, y)]
    while y < H * 0.55:
        y += H * rnd.uniform(0.03, 0.06)
        x += W * rnd.uniform(-0.05, 0.05)
        puntos.append((x, y))
    d.line(puntos, fill=hexrgb(color) + (255,), width=max(2, int(W / 220)))
    glow = c.filter(ImageFilter.GaussianBlur(W / 60))
    img.alpha_composite(glow)
    img.alpha_composite(glow)
    img.alpha_composite(c)


def brillo_en(img, cx, cy, r, color, alpha=160):
    W, H = img.size
    c = capa(W, H)
    ImageDraw.Draw(c).ellipse([cx - r, cy - r, cx + r, cy + r], fill=hexrgb(color) + (alpha,))
    img.alpha_composite(c.filter(ImageFilter.GaussianBlur(r * 0.6)))


# ------------------------------------------------------------------ siluetas

def frailejones(img, rnd, n, color, base=0.86):
    W, H = img.size
    d = ImageDraw.Draw(img)
    col = hexrgb(color) + (255,)
    for _ in range(n):
        x = rnd.random() * W
        esc = rnd.uniform(0.5, 1.2) * min(W, H * 0.75) / 600
        y = base * H + rnd.uniform(-0.03, 0.08) * H
        tallo = 70 * esc
        d.rectangle([x - 5 * esc, y - tallo, x + 5 * esc, y], fill=col)
        for k in range(14):
            ang = math.pi + k * math.pi / 13
            L = 34 * esc
            d.polygon([(x, y - tallo), (x + math.cos(ang) * L, y - tallo + math.sin(ang) * L * 0.9),
                       (x + math.cos(ang + 0.12) * L * 0.8, y - tallo + math.sin(ang + 0.12) * L * 0.7)], fill=col)


def ciudad(img, rnd, base, color, ventanas, alto=0.35, densidad=1.0):
    W, H = img.size
    d = ImageDraw.Draw(img)
    x = 0
    col = hexrgb(color) + (255,)
    vc = hexrgb(ventanas)
    while x < W:
        w = rnd.uniform(0.05, 0.11) * W
        h = rnd.uniform(0.3, 1) * alto * H
        top = base * H - h
        d.rectangle([x, top, x + w, H], fill=col)
        if rnd.random() < 0.3:
            d.rectangle([x + w * 0.45, top - h * 0.18, x + w * 0.55, top], fill=col)
        paso = W / 90
        yy = top + paso
        while yy < H - paso:
            xx = x + paso * 0.8
            while xx < x + w - paso:
                if rnd.random() < 0.35 * densidad:
                    a = rnd.randint(140, 255)
                    d.rectangle([xx, yy, xx + paso * 0.5, yy + paso * 0.6], fill=vc + (a,))
                xx += paso
            yy += paso * 1.4
        x += w + rnd.uniform(0, 0.015) * W


def faro(img, cx, base, color, luz):
    W, H = img.size
    c = capa(W, H)
    d = ImageDraw.Draw(c)
    s = min(W, H * 0.75) / 600
    d.polygon([(0, H), (0, base * H), (cx - 120 * s, base * H - 20 * s), (cx + 160 * s, base * H + 10 * s), (W, base * H + 40 * s), (W, H)],
              fill=hexrgb(color) + (255,))
    tope = base * H - 330 * s
    d.polygon([(cx - 40 * s, base * H - 10 * s), (cx - 24 * s, tope), (cx + 24 * s, tope), (cx + 40 * s, base * H - 10 * s)], fill=hexrgb(color) + (255,))
    for k in range(4):
        y = base * H - 60 * s - k * 70 * s
        d.rectangle([cx - 34 * s + k * 4 * s, y - 14 * s, cx + 34 * s - k * 4 * s, y], fill=(230, 230, 235, 255))
    d.rectangle([cx - 30 * s, tope - 46 * s, cx + 30 * s, tope], fill=hexrgb(luz) + (255,))
    d.polygon([(cx - 36 * s, tope - 46 * s), (cx, tope - 80 * s), (cx + 36 * s, tope - 46 * s)], fill=hexrgb(color) + (255,))
    haz = capa(W, H)
    ImageDraw.Draw(haz).polygon([(cx, tope - 24 * s), (-W * 0.2, tope - 180 * s), (-W * 0.2, tope + 120 * s)], fill=hexrgb(luz) + (90,))
    ImageDraw.Draw(haz).polygon([(cx, tope - 24 * s), (W * 1.2, tope - 120 * s), (W * 1.2, tope + 60 * s)], fill=hexrgb(luz) + (50,))
    img.alpha_composite(haz.filter(ImageFilter.GaussianBlur(10 * s)))
    brillo_en(img, cx, tope - 24 * s, 70 * s, luz, 200)
    img.alpha_composite(c)


def casa(img, cx, base, color, luz):
    W, H = img.size
    d = ImageDraw.Draw(img)
    s = min(W, H * 0.75) / 600
    col = hexrgb(color) + (255,)
    w, h = 300 * s, 210 * s
    x0, y0 = cx - w / 2, base * H - h
    d.rectangle([x0, y0, x0 + w, base * H], fill=col)
    d.polygon([(x0 - 25 * s, y0), (cx, y0 - 150 * s), (x0 + w + 25 * s, y0)], fill=col)
    d.rectangle([x0 + w * 0.68, y0 - 140 * s, x0 + w * 0.8, y0 - 40 * s], fill=col)
    for (vx, vy) in [(0.18, 0.22), (0.62, 0.22)]:
        brillo_en(img, x0 + w * vx + 25 * s, y0 + h * vy + 25 * s, 40 * s, luz, 120)
        d.rectangle([x0 + w * vx, y0 + h * vy, x0 + w * vx + 50 * s, y0 + h * vy + 55 * s], fill=hexrgb(luz) + (255,))
    d.rectangle([cx - 10 * s, y0 - 95 * s, cx + 10 * s, y0 - 70 * s], fill=hexrgb(luz) + (255,))
    d.rectangle([cx - 28 * s, base * H - 90 * s, cx + 28 * s, base * H], fill=(8, 6, 10, 255))


def planeta(img, cx, cy, r, c1, c2, anillo=None):
    W, H = img.size
    brillo_en(img, cx, cy, r * 1.3, c1, 90)
    p = capa(W, H)
    d = ImageDraw.Draw(p)
    pasos = 40
    for i in range(pasos):
        t = i / pasos
        rr = r * (1 - t * 0.98)
        col = mezcla(hexrgb(c2), hexrgb(c1), t)
        off = r * 0.35 * t
        d.ellipse([cx - rr - off, cy - rr - off, cx + rr - off, cy + rr - off], fill=col + (255,))
    mask = capa(W, H)
    ImageDraw.Draw(mask).ellipse([cx - r, cy - r, cx + r, cy + r], fill=(255, 255, 255, 255))
    p.putalpha(mask.split()[3])
    img.alpha_composite(p)
    if anillo:
        a = capa(W, H)
        da = ImageDraw.Draw(a)
        for k in range(3):
            g = r * (1.5 + k * 0.12)
            da.ellipse([cx - g, cy - g * 0.22, cx + g, cy + g * 0.22], outline=hexrgb(anillo) + (200 - k * 50,), width=max(2, int(r / 25)))
        img.alpha_composite(a.rotate(-14, center=(cx, cy)))


def cubos(img, rnd, colores, n=9):
    W, H = img.size
    d = ImageDraw.Draw(img)
    s = min(W, H * 0.75) / 600
    lado = 70 * s
    posiciones = [(rnd.uniform(0.15, 0.85) * W, rnd.uniform(0.18, 0.7) * H) for _ in range(n)]
    for (x, y) in sorted(posiciones, key=lambda p: p[1]):
        l = lado * rnd.uniform(0.6, 1.3)
        c = hexrgb(rnd.choice(colores))
        top = [(x, y - l * 0.5), (x + l * 0.87, y), (x, y + l * 0.5), (x - l * 0.87, y)]
        izq = [(x - l * 0.87, y), (x, y + l * 0.5), (x, y + l * 1.5), (x - l * 0.87, y + l)]
        der = [(x + l * 0.87, y), (x, y + l * 0.5), (x, y + l * 1.5), (x + l * 0.87, y + l)]
        d.polygon(top, fill=mezcla(c, (255, 255, 255), 0.35) + (255,))
        d.polygon(izq, fill=c + (255,))
        d.polygon(der, fill=mezcla(c, (0, 0, 0), 0.35) + (255,))
        if rnd.random() < 0.45:  # "fantasma" cuantico
            g = capa(W, H)
            dx = rnd.uniform(-1, 1) * 120 * s
            ImageDraw.Draw(g).polygon([(px + dx, py - 60 * s) for (px, py) in top + der[2:] + izq[2:3]], outline=c + (150,), width=2)
            img.alpha_composite(g)


def balon(img, cx, cy, r, base='#f4f4f4', lineas='#1b1b1b', tipo='futbol'):
    W, H = img.size
    brillo_en(img, cx, cy, r * 1.4, '#ffffff', 60)
    d = ImageDraw.Draw(img)
    if tipo == 'futbol':
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=hexrgb(base) + (255,))
        pent = [(cx + r * 0.32 * math.cos(a), cy + r * 0.32 * math.sin(a)) for a in [math.radians(-90 + 72 * k) for k in range(5)]]
        d.polygon(pent, fill=hexrgb(lineas) + (255,))
        for (px, py) in pent:
            ang = math.atan2(py - cy, px - cx)
            d.line([(px, py), (cx + r * 0.78 * math.cos(ang), cy + r * 0.78 * math.sin(ang))], fill=hexrgb(lineas) + (255,), width=max(2, int(r / 22)))
            qx, qy = cx + r * 0.9 * math.cos(ang), cy + r * 0.9 * math.sin(ang)
            d.ellipse([qx - r * 0.16, qy - r * 0.16, qx + r * 0.16, qy + r * 0.16], fill=hexrgb(lineas) + (255,))
        sombra = capa(W, H)
        ImageDraw.Draw(sombra).ellipse([cx - r * 0.2, cy - r * 0.2, cx + r * 1.6, cy + r * 1.6], fill=(0, 0, 0, 80))
        mask = capa(W, H)
        ImageDraw.Draw(mask).ellipse([cx - r, cy - r, cx + r, cy + r], fill=(255, 255, 255, 255))
        sombra.putalpha(Image.fromarray(np.minimum(np.array(sombra.split()[3]), np.array(mask.split()[3]))))
        img.alpha_composite(sombra.filter(ImageFilter.GaussianBlur(r / 8)))
    else:  # baloncesto
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=hexrgb(base) + (255,))
        w = max(2, int(r / 20))
        d.line([(cx - r, cy), (cx + r, cy)], fill=hexrgb(lineas) + (255,), width=w)
        d.line([(cx, cy - r), (cx, cy + r)], fill=hexrgb(lineas) + (255,), width=w)
        d.arc([cx - r * 1.6, cy - r, cx - r * 0.3, cy + r], -60, 60, fill=hexrgb(lineas) + (255,), width=w)
        d.arc([cx + r * 0.3, cy - r, cx + r * 1.6, cy + r], 120, 240, fill=hexrgb(lineas) + (255,), width=w)


def reflectores(img, color='#fff6d6'):
    W, H = img.size
    for x in (0.12, 0.88):
        c = capa(W, H)
        d = ImageDraw.Draw(c)
        d.polygon([(x * W, 0.05 * H), ((x - 0.25) * W, 0.75 * H), ((x + 0.25) * W, 0.75 * H)], fill=hexrgb(color) + (45,))
        img.alpha_composite(c.filter(ImageFilter.GaussianBlur(W / 40)))
        brillo_en(img, x * W, 0.06 * H, W * 0.05, color, 230)


def estadio(img, base, color):
    W, H = img.size
    d = ImageDraw.Draw(img)
    d.polygon([(0, base * H), (W * 0.2, base * H - H * 0.08), (W * 0.8, base * H - H * 0.08), (W, base * H), (W, H), (0, H)], fill=hexrgb(color) + (255,))
    for i in range(40):
        x = W * i / 40
        d.line([(x, base * H - H * 0.07), (x, base * H)], fill=(255, 255, 255, 25))


def carretera(img, color, linea, base=0.62):
    W, H = img.size
    c = capa(W, H)
    d = ImageDraw.Draw(c)
    pts_i, pts_d = [], []
    for k in range(40):
        t = k / 39
        y = base * H + t * (1 - base) * H
        cx = W * (0.55 + 0.25 * math.sin(t * 3.2 + 0.8) * (1 - t * 0.4))
        ancho = W * (0.02 + t * 0.55)
        pts_i.append((cx - ancho / 2, y))
        pts_d.append((cx + ancho / 2, y))
        if k % 4 == 0 and k < 39:
            d.line([(cx, y), (cx, y + H * 0.012 * (1 + t * 3))], fill=hexrgb(linea) + (255,), width=max(1, int(W / 250 * (1 + t * 3))))
    d2 = capa(W, H)
    ImageDraw.Draw(d2).polygon(pts_i + pts_d[::-1], fill=hexrgb(color) + (255,))
    img.alpha_composite(d2)
    img.alpha_composite(c)


def cupula(img, cx, base, color, luz):
    W, H = img.size
    d = ImageDraw.Draw(img)
    s = min(W, H * 0.75) / 600
    r = 150 * s
    d.pieslice([cx - r, base * H - r, cx + r, base * H + r], 180, 360, fill=hexrgb(color) + (255,))
    d.rectangle([cx + r * 0.9, base * H - 260 * s, cx + r * 0.96, base * H], fill=hexrgb(color) + (255,))
    brillo_en(img, cx + r * 0.93, base * H - 262 * s, 18 * s, '#ff3b3b', 255)
    for k in range(5):
        ang = math.radians(200 + k * 35)
        x, y = cx + r * 0.75 * math.cos(ang), base * H + r * 0.75 * math.sin(ang)
        brillo_en(img, x, y, 12 * s, luz, 220)
        d.ellipse([x - 6 * s, y - 6 * s, x + 6 * s, y + 6 * s], fill=hexrgb(luz) + (255,))


def circulo_magico(img, cx, cy, r, color):
    W, H = img.size
    c = capa(W, H)
    d = ImageDraw.Draw(c)
    col = hexrgb(color)
    w = max(2, int(r / 45))
    for k, f in enumerate([1, 0.86, 0.55]):
        d.ellipse([cx - r * f, cy - r * f * 0.42, cx + r * f, cy + r * f * 0.42], outline=col + (230,), width=w)
    pts = [(cx + r * 0.86 * math.cos(math.radians(-90 + 144 * k)), cy + r * 0.86 * 0.42 * math.sin(math.radians(-90 + 144 * k))) for k in range(6)]
    d.line(pts, fill=col + (230,), width=w)
    for k in range(16):
        a = math.radians(k * 22.5)
        x, y = cx + r * 0.93 * math.cos(a), cy + r * 0.93 * 0.42 * math.sin(a)
        d.rectangle([x - 4, y - 4, x + 4, y + 4], fill=col + (255,))
    glow = c.filter(ImageFilter.GaussianBlur(r / 14))
    img.alpha_composite(glow)
    img.alpha_composite(glow)
    img.alpha_composite(c)


def cartas(img, cx, cy, color, borde):
    W, H = img.size
    s = min(W, H * 0.75) / 600
    for ang, dx in ((-18, -95), (0, 0), (18, 95)):
        c = capa(W, H)
        d = ImageDraw.Draw(c)
        w, h = 120 * s, 175 * s
        d.rounded_rectangle([cx + dx * s - w / 2, cy - h / 2, cx + dx * s + w / 2, cy + h / 2], radius=12 * s, fill=hexrgb(color) + (255,), outline=hexrgb(borde) + (255,), width=int(5 * s))
        d.ellipse([cx + dx * s - 30 * s, cy - 30 * s, cx + dx * s + 30 * s, cy + 30 * s], outline=hexrgb(borde) + (255,), width=int(4 * s))
        img.alpha_composite(c.rotate(-ang, center=(cx + dx * s, cy + 200 * s)))


def sol_muisca(img, cx, cy, r, color):
    W, H = img.size
    brillo_en(img, cx, cy, r * 1.5, color, 150)
    d = ImageDraw.Draw(img)
    col = hexrgb(color) + (255,)
    for k in range(16):
        a = math.radians(k * 22.5)
        a2 = a + math.radians(8)
        d.polygon([(cx + r * 0.95 * math.cos(a - 0.12), cy + r * 0.95 * math.sin(a - 0.12)),
                   (cx + r * 1.5 * math.cos(a), cy + r * 1.5 * math.sin(a)),
                   (cx + r * 0.95 * math.cos(a + 0.12), cy + r * 0.95 * math.sin(a + 0.12))], fill=col)
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=col)
    oscuro = mezcla(hexrgb(color), (60, 25, 0), 0.6) + (255,)
    w = max(3, int(r / 14))
    d.ellipse([cx - r * 0.78, cy - r * 0.78, cx + r * 0.78, cy + r * 0.78], outline=oscuro, width=w)
    d.ellipse([cx - r * 0.38, cy - r * 0.25, cx - r * 0.12, cy - r * 0.05], fill=oscuro)
    d.ellipse([cx + r * 0.12, cy - r * 0.25, cx + r * 0.38, cy - r * 0.05], fill=oscuro)
    d.rectangle([cx - r * 0.06, cy - r * 0.05, cx + r * 0.06, cy + r * 0.25], fill=oscuro)
    d.rectangle([cx - r * 0.3, cy + r * 0.38, cx + r * 0.3, cy + r * 0.46], fill=oscuro)


def tanques(img, base, color):
    W, H = img.size
    d = ImageDraw.Draw(img)
    s = min(W, H * 0.75) / 600
    for (x, esc) in ((0.28, 1.0), (0.72, 0.75)):
        cx = x * W
        e = esc * s
        y = base * H
        d.rounded_rectangle([cx - 110 * e, y - 50 * e, cx + 110 * e, y], radius=20 * e, fill=hexrgb(color) + (255,))
        d.polygon([(cx - 60 * e, y - 50 * e), (cx - 40 * e, y - 95 * e), (cx + 50 * e, y - 95 * e), (cx + 70 * e, y - 50 * e)], fill=hexrgb(color) + (255,))
        d.rectangle([cx + 40 * e, y - 82 * e, cx + 190 * e, y - 70 * e], fill=hexrgb(color) + (255,))


def granja(img, base, color, rnd):
    W, H = img.size
    d = ImageDraw.Draw(img)
    s = min(W, H * 0.75) / 600
    for k in range(9):
        y = base * H + k * 22 * s
        d.line([(0, y + 30 * s), (W, y)], fill=hexrgb(color) + (255,), width=int(8 * s))
    for _ in range(14):
        x, y = rnd.random() * W, base * H + rnd.random() * 0.12 * H
        r = rnd.uniform(8, 18) * s
        brillo_en(img, x, y - r, r * 1.6, rnd.choice(['#7cff9e', '#7ce0ff', '#d58cff']), 160)
        d.ellipse([x - r * 0.5, y - r * 1.6, x + r * 0.5, y - r * 0.6], fill=hexrgb(rnd.choice(['#7cff9e', '#7ce0ff', '#d58cff'])) + (255,))
        d.line([(x, y - r * 0.6), (x, y)], fill=(40, 90, 60, 255), width=int(3 * s))


def corredor(img, cx, base, color, estela):
    W, H = img.size
    s = min(W, H * 0.75) / 600
    c = capa(W, H)
    d = ImageDraw.Draw(c)
    for k in range(6):
        y = base * H - 90 * s + k * 14 * s
        d.line([(cx - 40 * s, y), (cx - (230 + k * 30) * s, y + 6 * s)], fill=hexrgb(estela) + (160 - k * 18,), width=int(5 * s))
    img.alpha_composite(c.filter(ImageFilter.GaussianBlur(3 * s)))
    d = ImageDraw.Draw(img)
    col = hexrgb(color) + (255,)
    d.ellipse([cx - 16 * s, base * H - 190 * s, cx + 16 * s, base * H - 158 * s], fill=col)
    d.polygon([(cx - 14 * s, base * H - 158 * s), (cx + 18 * s, base * H - 150 * s), (cx + 6 * s, base * H - 90 * s), (cx - 22 * s, base * H - 96 * s)], fill=col)
    d.line([(cx - 8 * s, base * H - 95 * s), (cx - 50 * s, base * H - 40 * s), (cx - 30 * s, base * H)], fill=col, width=int(13 * s))
    d.line([(cx, base * H - 95 * s), (cx + 40 * s, base * H - 55 * s), (cx + 75 * s, base * H - 70 * s)], fill=col, width=int(13 * s))
    d.line([(cx - 4 * s, base * H - 150 * s), (cx - 45 * s, base * H - 115 * s)], fill=col, width=int(10 * s))
    d.line([(cx + 8 * s, base * H - 148 * s), (cx + 50 * s, base * H - 175 * s)], fill=col, width=int(10 * s))


# ------------------------------------------------------------------ acabado

def acabado(img, rnd, vineta=0.55, grano=10):
    W, H = img.size
    arr = np.array(img.convert('RGB')).astype(float)
    yy, xx = np.mgrid[0:H, 0:W]
    dist = np.sqrt(((xx - W / 2) / (W / 2)) ** 2 + ((yy - H / 2) / (H / 2)) ** 2)
    arr *= (1 - vineta * np.clip(dist - 0.55, 0, 1) ** 1.5)[..., None]
    arr += np.random.default_rng(rnd.randint(0, 10 ** 6)).normal(0, grano, arr.shape)
    return Image.fromarray(np.clip(arr, 0, 255).astype('uint8'), 'RGB')


def ajustar_texto(draw, texto, fuente_ruta, ancho_max, tam_max, tam_min=20):
    tam = tam_max
    while tam > tam_min:
        f = ImageFont.truetype(fuente_ruta, tam)
        if draw.textlength(texto, font=f) <= ancho_max:
            return f
        tam -= 2
    return ImageFont.truetype(fuente_ruta, tam_min)


def titulo(img, texto, estudio, acento):
    W, H = img.size
    # sombra degradada abajo para leer el titulo
    sombra = capa(W, H)
    ds = ImageDraw.Draw(sombra)
    for k in range(60):
        y = H * 0.58 + k * H * 0.42 / 60
        ds.rectangle([0, y, W, y + H * 0.42 / 60 + 1], fill=(0, 0, 0, int(220 * (k / 60) ** 1.3)))
    img.alpha_composite(sombra)
    d = ImageDraw.Draw(img)
    palabras = texto.upper().split()
    # partir en dos lineas si es largo
    lineas = [texto.upper()]
    if len(texto) > 13 and len(palabras) > 1:
        mejor = None
        for i in range(1, len(palabras)):
            a, b = ' '.join(palabras[:i]), ' '.join(palabras[i:])
            dif = abs(len(a) - len(b))
            if mejor is None or dif < mejor[0]:
                mejor = (dif, [a, b])
        lineas = mejor[1]
    margen = W * 0.08
    fuentes = [ajustar_texto(d, l, F_TITULO, W - 2 * margen, int(W * 0.17)) for l in lineas]
    tam = min(f.size for f in fuentes)
    f = ImageFont.truetype(F_TITULO, tam)
    alto_linea = tam * 1.05
    y = H - margen * 0.9 - alto_linea * len(lineas) - tam * 0.1
    # linea de acento
    d.rectangle([margen, y - tam * 0.35, margen + W * 0.14, y - tam * 0.35 + max(3, W / 120)], fill=hexrgb(acento) + (255,))
    for l in lineas:
        d.text((margen + 3, y + 3), l, font=f, fill=(0, 0, 0, 180))
        d.text((margen, y), l, font=f, fill=(255, 255, 255, 255))
        y += alto_linea
    if F_TEXTO:
        fe = ImageFont.truetype(F_TEXTO, int(W * 0.032))
        try:
            fe.set_variation_by_name('Bold')
        except Exception:
            pass
        d.text((margen, margen * 0.8), estudio.upper(), font=fe, fill=(255, 255, 255, 215))


# ------------------------------------------------------------------ escenas

def escena(nombre, W, H, semilla):
    rnd = random.Random(semilla)
    vertical = H > W

    def b(v, d=0.12):
        # en portadas verticales las siluetas suben para que el titulo no las tape
        return v - d if vertical else v
    if nombre == 'paramo':
        img = cielo(W, H, ['#203a4f', '#6e8fa3', '#d9c7a5'])
        sol(img, W * 0.72, H * 0.3, W * 0.08, '#fff0c9', 0.7)
        montanas(img, rnd, 0.45, 0.08, '#566f80', 0.55)
        niebla(img, 0.5, 0.12, '#c9d4d9', 150)
        montanas(img, rnd, 0.6, 0.06, '#3a5160', 0.5)
        niebla(img, 0.66, 0.1, '#b7c5cc', 140)
        montanas(img, rnd, 0.8, 0.04, '#1d2b25', 0.45)
        frailejones(img, rnd, 16, '#14201b', b(0.86, 0.08))
        niebla(img, 0.92, 0.12, '#9fb0b6', 70)
    elif nombre == 'neon':
        img = cielo(W, H, ['#0b0221', '#3b0a5c', '#ff2e88'])
        estrellas(img, 120, rnd, 0.45)
        sol(img, W * 0.5, H * 0.46, W * 0.24, '#ffb13b', 1.2, franjas=True)
        ciudad(img, rnd, 0.6, '#14061f', '#ff4fd8', 0.22, 0.6)
        rejilla(img, 0.6, '#ff2ec4')
        corredor(img, W * 0.5, b(0.86, 0.1), '#0b0221', '#2ef2ff')
    elif nombre == 'ceniza':
        img = cielo(W, H, ['#120504', '#4a120a', '#d9461b'])
        nebulosa(img, rnd, ['#ff6a00', '#7a1405'], 5, 70)
        montanas(img, rnd, 0.62, 0.07, '#2a0c08', 0.5, pico=(0.5, 0.28))
        brillo_en(img, W * 0.5, H * 0.33, W * 0.12, '#ff7a1a', 230)
        particulas(img, rnd, 140, '#ffb347', 0.1, 0.9, 2.6, 1)
        montanas(img, rnd, 0.82, 0.04, '#0d0403', 0.5)
        castillo = capa(W, H)
        dc = ImageDraw.Draw(castillo)
        s = min(W, H * 0.75) / 600
        for (x, h) in ((0.18, 170), (0.26, 230), (0.34, 150)):
            dc.rectangle([x * W - 22 * s, 0.82 * H - h * s, x * W + 22 * s, 0.86 * H], fill=(10, 3, 2, 255))
            dc.polygon([(x * W - 30 * s, 0.82 * H - h * s), (x * W, 0.82 * H - (h + 60) * s), (x * W + 30 * s, 0.82 * H - h * s)], fill=(10, 3, 2, 255))
        img.alpha_composite(castillo)
    elif nombre == 'gol':
        img = cielo(W, H, ['#020d1c', '#06315a', '#0d6b3a'])
        reflectores(img)
        estadio(img, 0.72, '#0a1f12')
        balon(img, W * 0.5, H * 0.45, W * 0.17)
        particulas(img, rnd, 80, '#ffe082', 0.05, 0.7, 2.2)
    elif nombre == 'kepler':
        img = cielo(W, H, ['#020611', '#0c2547', '#7cc7e8'])
        estrellas(img, 220, rnd, 0.7)
        nebulosa(img, rnd, ['#2b6cb0', '#7f5af0'], 4, 60)
        planeta(img, W * 0.68, H * 0.26, W * 0.2, '#d6f1ff', '#2a5a8c', anillo='#bfe6ff')
        montanas(img, rnd, 0.7, 0.05, '#cfe6f2', 0.6)
        montanas(img, rnd, 0.82, 0.04, '#8fb3c9', 0.5)
        cupula(img, W * 0.3, b(0.86, 0.14), '#1b2b3a', '#9ff0ff')
    elif nombre == 'casa':
        img = cielo(W, H, ['#05060a', '#141826', '#2a2238'])
        sol(img, W * 0.75, H * 0.2, W * 0.07, '#e8e4d0', 0.6)
        lluvia(img, rnd, 260)
        montanas(img, rnd, 0.78, 0.03, '#0b0b10', 0.5)
        casa(img, W * 0.5, b(0.8, 0.08), '#07070b', '#ffcf6e')
        niebla(img, 0.86, 0.12, '#3b3550', 120)
    elif nombre == 'cubos':
        img = cielo(W, H, ['#120b3a', '#3a1c8f', '#00b3c7'])
        estrellas(img, 60, rnd, 0.9)
        cubos(img, rnd, ['#ff5ca8', '#ffd23f', '#3be8b0', '#7a5cff'], 10)
    elif nombre == 'acero':
        img = cielo(W, H, ['#0b0f14', '#2b3640', '#6b5b45'])
        nebulosa(img, rnd, ['#1a2128', '#3c4650'], 7, 120)
        rayo(img, rnd, 0.7)
        lluvia(img, rnd, 220, '#9fb0c0', 60)
        montanas(img, rnd, 0.78, 0.03, '#141a1f', 0.5)
        particulas(img, rnd, 60, '#ff9a3c', 0.55, 0.85, 2.2, 1)
        tanques(img, b(0.86, 0.14), '#0a0d10')
    elif nombre == 'rally':
        img = cielo(W, H, ['#ff9a5a', '#ffc98f', '#a8d1e7'])
        sol(img, W * 0.3, H * 0.3, W * 0.09, '#fff4d6', 0.8)
        montanas(img, rnd, 0.48, 0.1, '#8e6f7e', 0.55)
        montanas(img, rnd, 0.6, 0.07, '#5b4a5c', 0.5)
        montanas(img, rnd, 0.68, 0.04, '#2f4031', 0.5)
        carretera(img, '#2b2b30', '#f3e6b5', 0.62)
        particulas(img, rnd, 50, '#e8d3b0', 0.7, 1.0, 3, 2)
    elif nombre == 'lumen':
        img = cielo(W, H, ['#1d1b4b', '#5b3f8c', '#f2c6a0'])
        nebulosa(img, rnd, ['#ffd27a', '#ff9ec7', '#9bd0ff'], 8, 80)
        ciudad(img, rnd, 0.72, '#251b40', '#ffe7a3', 0.4, 1.2)
        particulas(img, rnd, 120, '#fff2c4', 0.1, 0.8, 3, 2)
        brillo_en(img, W * 0.5, H * 0.3, W * 0.1, '#fff2c4', 200)
    elif nombre == 'granja':
        img = cielo(W, H, ['#07142b', '#2d1b5e', '#ff8fb1'])
        estrellas(img, 160, rnd, 0.6)
        planeta(img, W * 0.3, H * 0.24, W * 0.13, '#ffd29a', '#c2185b')
        planeta(img, W * 0.78, H * 0.14, W * 0.05, '#c6f7ff', '#3949ab')
        montanas(img, rnd, 0.68, 0.03, '#2a1450', 0.5)
        img2 = capa(W, H)
        ImageDraw.Draw(img2).rectangle([0, 0.7 * H, W, H], fill=(30, 15, 60, 255))
        img.alpha_composite(img2)
        granja(img, 0.74, '#3d2475', rnd)
    elif nombre == 'estacion':
        img = cielo(W, H, ['#04070d', '#0e2236', '#5d7c93'])
        estrellas(img, 140, rnd, 0.5)
        aurora = capa(W, H)
        da = ImageDraw.Draw(aurora)
        for k in range(5):
            y0 = H * (0.18 + k * 0.03)
            da.line([(x, y0 + math.sin(x / W * 6 + k) * H * 0.04) for x in range(0, W, 4)], fill=(80, 255, 180, 120), width=int(W * 0.03))
        img.alpha_composite(aurora.filter(ImageFilter.GaussianBlur(W / 40)))
        montanas(img, rnd, 0.72, 0.04, '#dde8ef', 0.6)
        montanas(img, rnd, 0.84, 0.02, '#9fb4c2', 0.4)
        cupula(img, W * 0.55, b(0.85, 0.15), '#1a222b', '#ffb347')
        particulas(img, rnd, 160, '#ffffff', 0.0, 1.0, 1.8)
    elif nombre == 'hechiceros':
        img = cielo(W, H, ['#0a0420', '#2a0b4a', '#14062b'])
        nebulosa(img, rnd, ['#7b2ff7', '#00d4ff'], 6, 80)
        circulo_magico(img, W * 0.5, H * 0.72, W * 0.4, '#53e3ff')
        cartas(img, W * 0.5, H * 0.4, '#1c0f3a', '#c9a6ff')
        particulas(img, rnd, 100, '#c9a6ff', 0.1, 0.9, 2.5, 1)
    elif nombre == 'basket':
        img = cielo(W, H, ['#140b05', '#4a2410', '#c2621f'])
        reflectores(img, '#ffe0b0')
        piso = capa(W, H)
        dp = ImageDraw.Draw(piso)
        dp.rectangle([0, 0.74 * H, W, H], fill=(120, 62, 28, 255))
        for k in range(12):
            dp.line([(W * k / 12, 0.74 * H), (W * (k / 12 - 0.2), H)], fill=(90, 44, 18, 255), width=2)
        img.alpha_composite(piso)
        s = min(W, H * 0.75) / 600
        d = ImageDraw.Draw(img)
        d.rectangle([W * 0.7 - 70 * s, H * 0.18, W * 0.7 + 70 * s, H * 0.18 + 95 * s], fill=(240, 240, 240, 255), outline=(30, 30, 30, 255), width=int(4 * s))
        d.ellipse([W * 0.7 - 40 * s, H * 0.18 + 90 * s, W * 0.7 + 40 * s, H * 0.18 + 105 * s], outline=(255, 90, 20, 255), width=int(6 * s))
        balon(img, W * 0.42, H * 0.47, W * 0.14, '#e8731f', '#2a1207', 'basket')
    elif nombre == 'faro':
        img = cielo(W, H, ['#0a1630', '#24446b', '#d08a62'])
        estrellas(img, 80, rnd, 0.35)
        mar = capa(W, H)
        dm = ImageDraw.Draw(mar)
        dm.rectangle([0, 0.7 * H, W, H], fill=(14, 30, 52, 255))
        for k in range(30):
            y = 0.7 * H + k * (0.3 * H / 30)
            dm.line([(rnd.random() * W, y), (rnd.random() * W, y)], fill=(255, 220, 180, 50), width=2)
        img.alpha_composite(mar)
        faro(img, W * 0.62, 0.78, '#0b1324', '#ffe9a8')
    elif nombre == 'muisca':
        img = cielo(W, H, ['#1a0b02', '#5a2a06', '#2d5a3a'])
        nebulosa(img, rnd, ['#ffb300', '#ff6f00'], 4, 60)
        sol_muisca(img, W * 0.5, H * 0.36, W * 0.17, '#f5b72a')
        montanas(img, rnd, 0.72, 0.05, '#203b25', 0.5)
        montanas(img, rnd, 0.84, 0.03, '#0f1f12', 0.4)
        particulas(img, rnd, 80, '#ffd36b', 0.1, 0.7, 2.2, 1)
    else:
        raise ValueError(nombre)
    return img, rnd


# ------------------------------------------------------------------ escenas genericas por categoria

GENERICAS = {
    'accion': ['acero', 'neon'], 'aventura': ['paramo', 'faro'], 'rpg': ['ceniza', 'lumen'],
    'estrategia': ['muisca', 'kepler'], 'deportes': ['gol', 'basket'], 'carreras': ['rally', 'neon'],
    'terror': ['casa', 'estacion'], 'indie': ['cubos', 'granja'], 'puzzle': ['cubos', 'hechiceros'],
    'simulacion': ['granja', 'kepler'],
}

JUEGOS = [
    ('ecos-del-paramo', 'Ecos del Páramo', 'Nébula Forge', 'paramo', '#d9c7a5'),
    ('neon-runner-2099', 'Neón Runner 2099', 'Nébula Forge', 'neon', '#2ef2ff'),
    ('reino-de-ceniza', 'Reino de Ceniza', 'Aurora Bits', 'ceniza', '#ff7a1a'),
    ('gol-de-oro-26', 'Gol de Oro 26', 'Volcán Studios', 'gol', '#ffd23f'),
    ('colonia-kepler', 'Colonia Kepler', 'Fiordo Interactive', 'kepler', '#9ff0ff'),
    ('la-casa-del-fondo', 'La Casa del Fondo', 'Pixel Cóndor', 'casa', '#ffcf6e'),
    ('bloques-cuanticos', 'Bloques Cuánticos', 'Andes Arcade', 'cubos', '#3be8b0'),
    ('tormenta-de-acero', 'Tormenta de Acero', 'Volcán Studios', 'acero', '#ff9a3c'),
    ('rally-cordillera', 'Rally Cordillera', 'Andes Arcade', 'rally', '#ff9a5a'),
    ('cronicas-de-lumen', 'Crónicas de Lumen', 'Aurora Bits', 'lumen', '#ffe7a3'),
    ('granja-estelar', 'Granja Estelar', 'Pixel Cóndor', 'granja', '#7cff9e'),
    ('silencio-en-la-estacion', 'Silencio en la Estación', 'Fiordo Interactive', 'estacion', '#50ffb4'),
    ('duelo-de-hechiceros', 'Duelo de Hechiceros', 'Nébula Forge', 'hechiceros', '#53e3ff'),
    ('arena-basket-pro', 'Arena Basket Pro', 'Volcán Studios', 'basket', '#e8731f'),
    ('el-ultimo-faro', 'El Último Faro', 'Andes Arcade', 'faro', '#ffe9a8'),
    ('imperio-muisca', 'Imperio Muisca', 'Pixel Cóndor', 'muisca', '#f5b72a'),
]


def guardar(img, ruta, calidad=84):
    img.convert('RGB').save(ruta, 'JPEG', quality=calidad, optimize=True, progressive=True)


def main(salida):
    os.makedirs(os.path.join(salida, 'juegos'), exist_ok=True)
    os.makedirs(os.path.join(salida, 'genericas'), exist_ok=True)
    for i, (slug, nombre, estudio, esc, acento) in enumerate(JUEGOS):
        img, rnd = escena(esc, 600, 800, 1000 + i)
        img = acabado(img, rnd).convert('RGBA')
        titulo(img, nombre, estudio, acento)
        guardar(img, os.path.join(salida, 'juegos', slug + '.jpg'))
        ancha, rnd2 = escena(esc, 1280, 720, 2000 + i)
        guardar(acabado(ancha, rnd2, 0.45, 7), os.path.join(salida, 'juegos', slug + '-ancha.jpg'), 82)
        print('ok', slug)
    for cat, escenas in GENERICAS.items():
        for k, esc in enumerate(escenas):
            for v in range(2):
                img, rnd = escena(esc, 480, 640, hash((cat, k, v)) % 100000 + 7)
                guardar(acabado(img, rnd), os.path.join(salida, 'genericas', f'{cat}-{k * 2 + v + 1}.jpg'), 80)
                ancha, rnd2 = escena(esc, 960, 540, hash((cat, k, v, 'a')) % 100000 + 9)
                guardar(acabado(ancha, rnd2, 0.45, 7), os.path.join(salida, 'genericas', f'{cat}-{k * 2 + v + 1}-ancha.jpg'), 78)
        print('ok genericas', cat)


if __name__ == '__main__':
    main(sys.argv[1])
