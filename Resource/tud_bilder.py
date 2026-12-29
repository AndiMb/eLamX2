#!/usr/bin/env python3
"""Erzeugt Startbild, Updatebild, Fensterhintergrund und die Logos der Startseite
nach dem Corporate Design der TU Dresden.

Aufruf im Hauptordner:  python Resource/tud_bilder.py
Braucht fonttools, pymupdf und pillow. Die Logos in Resource/tud stammen
unverändert aus dem Logo-Set der TU Dresden.
"""
import base64
import io
import re

import pymupdf
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont
from PIL import Image

BLUE, DARK_BLUE = '#00008c', '#00005a'
WELCOME = 'WelcomeScreen/src/de/elamx/welcome/resources/'
BRANDING = 'branding/core/core.jar/org/netbeans/core/startup/'
UPDATER = 'branding/modules/ext/updater.jar/org/netbeans/updater/resources/'
BACKGROUND = 'Core/src/de/elamx/core/resources/bg_logo'
FONTS = {w: TTFont(WELCOME + f'NotoSans-{w}.ttf') for w in ('Regular', 'SemiBold')}

# Die beiden Elemente der Shape, Raster und Lage wie in der Bildmarke
SHAPE = ('74.27 51.26 54.71 54.71 54.71 37.14 35.15 17.58 57.67 17.58 74.27 34.18',
         '17.58 40.58 37.14 37.14 37.14 54.71 56.70 74.27 34.18 74.27 17.58 57.67')


def text(x, y, size, s, fill, weight='Regular'):
    """Text als Umriss, damit er ohne installierte Hausschrift überall gleich aussieht."""
    font = FONTS[weight]
    glyphs, cmap, k = font.getGlyphSet(), font.getBestCmap(), size / font['head'].unitsPerEm
    d = ''
    for ch in s:
        g = glyphs[cmap[ord(ch)]]
        pen = SVGPathPen(glyphs, ntos=lambda v: f'{v:.2f}'.rstrip('0').rstrip('.'))
        g.draw(TransformPen(pen, (k, 0, 0, -k, x, y)))
        d += pen.getCommands()
        x += g.width * k
    return f'<path d="{d}" fill="{fill}"/>'


def width(size, s, weight='Regular'):
    font = FONTS[weight]
    return sum(font.getGlyphSet()[font.getBestCmap()[ord(c)]].width for c in s) * size / font['head'].unitsPerEm


def logo(color, language):
    """Offizielles Logo ohne Kopf; die Farbe steht direkt an den Pfaden statt in einer Stilregel."""
    s = open(f'Resource/tud/TUD_Logo_RGB_horizontal_{color}_{language}.svg', encoding='utf-8').read()
    fill = re.search(r'fill:\s*([^;]+);', s).group(1)
    body = re.search(r'</defs>(.*)</svg>', s, re.S).group(1)
    w, h = map(float, re.search(r'viewBox="0 0 (\S+) (\S+)"', s).groups())
    return body.replace('class="cls-1"', f'fill="{fill}"').strip(), w, h


def place(body, x, y, k):
    return f'<g transform="translate({x} {y}) scale({k})">{body}</g>'


def shape(x, y, k, fill):
    return place(''.join(f'<polygon points="{p}" fill="{fill}"/>' for p in SHAPE), x, y, k)


def svg(w, h, body):
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">{body}</svg>\n'


def write(path, s):
    open(path, 'w', encoding='utf-8', newline='\n').write(s)


def image(s, scale=1):
    """Rendert vierfach und verkleinert."""
    page = pymupdf.open(stream=s.encode(), filetype='svg')[0]
    w, h = (int(v) for v in re.search(r'width="(\d+)" height="(\d+)"', s).groups())
    k = 4 * scale * w / page.rect.width
    png = page.get_pixmap(matrix=pymupdf.Matrix(k, k), alpha=True).tobytes('png')
    return Image.open(io.BytesIO(png)).resize((w * scale, h * scale), Image.LANCZOS)


PARTNER = 'Resource/deutsche_aircraft_weiss.png'
PARTNER_BOX = (20, 157, 150, 21)


def splash(h, with_partner):
    body, _, _ = logo('weiss', 'en')
    s = (f'<rect width="500" height="{h}" fill="{BLUE}"/>' + shape(200, -88, 4.5, DARK_BLUE)
         + place(body, 9, 5, .62)
         + text(19, 108, 34, 'eLamX²', '#ffffff', 'SemiBold')
         + text(20, 131, 14.5, 'expandable Laminate eXplorer', '#ffffff'))
    if with_partner:
        x, y, w, height = PARTNER_BOX
        data = base64.b64encode(open(PARTNER, 'rb').read()).decode()
        s += f'<image x="{x}" y="{y}" width="{w}" height="{height}" href="data:image/png;base64,{data}"/>'
    return svg(500, h, s)


def background(color, fill):
    body, w, _ = logo(color, 'de')
    k = 1.25
    left = 150 - (w - 2 * 17.58) * k / 2
    s = 'Professur für Luftfahrzeugtechnik'
    size = 15.5 * (w - 2 * 17.58) * k / width(15.5, s)
    return svg(300, 300, place(body, left - 17.58 * k, 75, k) + text(left, 210, size, s, fill))


for language in ('de', 'en'):
    body, w, h = logo('weiss', language)
    write(WELCOME + ('TUD_Logo_weiss_de.svg' if language == 'de' else 'TUD_Logo_weiss.svg'),
          svg(round(w * .9), round(h * .9), place(body, 0, 0, .9)))
write(BACKGROUND + '.svg', background('blau', BLUE))
write(BACKGROUND + '_dark.svg', background('weiss', '#ffffff'))
image(background('blau', BLUE)).save(BACKGROUND + '.png', optimize=True)

write('Resource/splashscreen_logos.svg', splash(229, True))
start = image(splash(229, False))
x, y, w, h = PARTNER_BOX
start.alpha_composite(Image.open(PARTNER).convert('RGBA').resize((w, h), Image.LANCZOS), (x, y))
start.save('Resource/splashscreen_logos.png', optimize=True)
image(splash(166, False)).save('Resource/splashscreen.png', optimize=True)
for name in ('splash.gif', 'splash_dark.gif'):
    start.convert('RGB').quantize(256, dither=Image.Dither.NONE).save(BRANDING + name)
image(splash(166, False)).convert('RGB').quantize(256, dither=Image.Dither.NONE).save(UPDATER + 'updatersplash.gif')
