"""Dibuja una portada (480x640, con el titulo) y un banner (800x450) DISTINTOS para cada juego generado
de la prueba de carga. Cada juego usa una escena de su categoria, su propia semilla y su propio tono de color,
asi que no hay dos imagenes iguales.
Uso: python generar_unicas.py juegos.tsv carpeta_salida
     juegos.tsv = titulo <TAB> categorias (la primera es la principal) <TAB> estudio
"""
import colorsys
import hashlib
import os
import random
import sys
import unicodedata
from multiprocessing import Pool

import numpy as np
from PIL import Image

import generar_portadas as gp

ESCENAS = {
    'accion': ['acero', 'neon', 'hechiceros', 'ceniza'],
    'aventura': ['paramo', 'faro', 'lumen', 'kepler'],
    'rpg': ['ceniza', 'lumen', 'hechiceros', 'muisca'],
    'estrategia': ['muisca', 'kepler', 'acero', 'granja'],
    'deportes': ['gol', 'basket', 'rally'],
    'carreras': ['rally', 'neon', 'paramo'],
    'terror': ['casa', 'estacion', 'faro'],
    'indie': ['cubos', 'granja', 'faro', 'paramo'],
    'puzzle': ['cubos', 'hechiceros', 'lumen'],
    'simulacion': ['granja', 'kepler', 'estacion'],
}


def slug(texto):
    t = unicodedata.normalize('NFD', texto)
    t = ''.join(ch for ch in t if unicodedata.category(ch) != 'Mn').lower()
    return ''.join(ch if ch.isalnum() else '-' for ch in t).strip('-').replace('--', '-')


def girar_tono(img, grados, saturacion):
    """Rota el tono (HSV) de toda la imagen: la misma escena queda de otro color."""
    arr = np.asarray(img.convert('RGB')).astype(np.float32) / 255.0
    r, g, b = arr[..., 0], arr[..., 1], arr[..., 2]
    mx, mn = arr.max(-1), arr.min(-1)
    d = mx - mn + 1e-6
    h = np.where(mx == r, (g - b) / d % 6, np.where(mx == g, (b - r) / d + 2, (r - g) / d + 4)) / 6.0
    s = np.where(mx > 0, (mx - mn) / (mx + 1e-6), 0)
    v = mx
    h = (h + grados / 360.0) % 1.0
    s = np.clip(s * saturacion, 0, 1)
    i = np.floor(h * 6).astype(int) % 6
    f = h * 6 - np.floor(h * 6)
    p, q, t = v * (1 - s), v * (1 - f * s), v * (1 - (1 - f) * s)
    rr = np.select([i == 0, i == 1, i == 2, i == 3, i == 4, i == 5], [v, q, p, p, t, v])
    gg = np.select([i == 0, i == 1, i == 2, i == 3, i == 4, i == 5], [t, v, v, q, p, p])
    bb = np.select([i == 0, i == 1, i == 2, i == 3, i == 4, i == 5], [p, p, t, v, v, q])
    return Image.fromarray((np.stack([rr, gg, bb], -1) * 255).clip(0, 255).astype('uint8'), 'RGB')


def dibujar(args):
    titulo, categoria, estudio, salida = args
    nombre = slug(titulo)
    semilla = int(hashlib.md5(titulo.encode('utf-8')).hexdigest()[:8], 16)
    rnd = random.Random(semilla)
    cat = slug(categoria)
    escena = rnd.choice(ESCENAS.get(cat, ESCENAS['indie']))
    grados = rnd.uniform(-75, 75)
    sat = rnd.uniform(0.85, 1.2)
    acento = '#%02x%02x%02x' % tuple(int(c * 255) for c in colorsys.hsv_to_rgb(rnd.random(), 0.7, 1.0))

    img, r1 = gp.escena(escena, 480, 640, semilla % 100000)
    img = gp.acabado(girar_tono(img, grados, sat), r1).convert('RGBA')
    gp.titulo(img, titulo, estudio, acento)
    gp.guardar(img, os.path.join(salida, nombre + '.jpg'), 80)

    ancha, r2 = gp.escena(escena, 800, 450, (semilla // 7) % 100000)
    gp.guardar(gp.acabado(girar_tono(ancha, grados, sat), r2, 0.45, 7), os.path.join(salida, nombre + '-ancha.jpg'), 76)
    return nombre


if __name__ == '__main__':
    filas = [l.rstrip('\n').split('\t') for l in open(sys.argv[1], encoding='utf-8') if l.strip()]
    salida = sys.argv[2]
    os.makedirs(salida, exist_ok=True)
    trabajos = [(f[0], f[1].split(',')[0].strip(), f[2], salida) for f in filas]
    with Pool() as pool:
        for n in pool.imap_unordered(dibujar, trabajos):
            pass
    print(len(trabajos), 'juegos dibujados en', salida)
