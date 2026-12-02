"""Convierte cada recuadro de la imagen promocional en:
   <slug>.jpg        portada vertical 600x800 (tarjetas de la tienda)
   <slug>-ancha.jpg  banner 1280x720 (carrusel y ficha del juego)
Uso: python recortar.py fuente.png carpeta_salida
"""
import sys
from PIL import Image, ImageFilter, ImageEnhance, ImageDraw

COLS = [(18, 414), (429, 829), (843, 1243), (1257, 1654)]
FILAS = [(229, 381), (390, 534), (543, 686), (694, 840)]
SLUGS = ['ecos-del-paramo', 'neon-runner-2099', 'reino-de-ceniza', 'gol-de-oro-26',
         'colonia-kepler', 'la-casa-del-fondo', 'bloques-cuanticos', 'tormenta-de-acero',
         'rally-cordillera', 'cronicas-de-lumen', 'granja-estelar', 'silencio-en-la-estacion',
         'duelo-de-hechiceros', 'arena-basket-pro', 'el-ultimo-faro', 'imperio-muisca']
MARGEN = 4


def cubrir(img, w, h):
    """Escala y recorta para llenar w x h sin deformar."""
    esc = max(w / img.width, h / img.height)
    r = img.resize((round(img.width * esc), round(img.height * esc)), Image.LANCZOS)
    x, y = (r.width - w) // 2, (r.height - h) // 2
    return r.crop((x, y, x + w, y + h))


def ajustar_ancho(img, w):
    r = img.resize((w, round(img.height * w / img.width)), Image.LANCZOS)
    return r.filter(ImageFilter.UnsharpMask(radius=1.2, percent=60, threshold=2))


def degradado(w, h, arriba, abajo):
    m = Image.new('L', (1, h))
    for y in range(h):
        t = y / (h - 1)
        m.putpixel((0, y), int(arriba + (abajo - arriba) * t))
    return m.resize((w, h))


def portada(t):
    W, H = 600, 800
    fondo = cubrir(t.crop((int(t.width * .45), 0, t.width, t.height)), W, H).filter(ImageFilter.GaussianBlur(5))
    fondo = ImageEnhance.Brightness(fondo).enhance(.75)
    negro = Image.new('RGB', (W, H), (8, 10, 20))
    fondo = Image.composite(negro, fondo, degradado(W, H, 40, 230))
    frente = ajustar_ancho(t, W)
    y = H - frente.height - 40
    sombra = Image.new('L', (W, H), 0)
    ImageDraw.Draw(sombra).rectangle((0, y - 30, W, y + frente.height + 30), fill=170)
    fondo = Image.composite(negro, fondo, sombra.filter(ImageFilter.GaussianBlur(25)))
    fondo.paste(frente, (0, y))
    return fondo


def banner(t):
    W, H = 1280, 720
    fondo = cubrir(t, W, H).filter(ImageFilter.GaussianBlur(18))
    fondo = ImageEnhance.Brightness(fondo).enhance(.55)
    frente = ajustar_ancho(t, W)
    fondo.paste(frente, (0, (H - frente.height) // 2))
    return fondo


if __name__ == '__main__':
    fuente = Image.open(sys.argv[1]).convert('RGB')
    salida = sys.argv[2]
    for f, (y0, y1) in enumerate(FILAS):
        for c, (x0, x1) in enumerate(COLS):
            t = fuente.crop((x0 + MARGEN, y0 + MARGEN, x1 - MARGEN, y1 - MARGEN))
            slug = SLUGS[f * 4 + c]
            portada(t).save(f'{salida}/{slug}.jpg', quality=88)
            banner(t).save(f'{salida}/{slug}-ancha.jpg', quality=88)
            print('ok', slug)
