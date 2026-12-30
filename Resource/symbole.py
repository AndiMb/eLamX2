#!/usr/bin/env python3
"""Erzeugt die SVG-Symbole von eLamX neben den gleichnamigen PNG- und GIF-Dateien.

Aufruf im Hauptordner:  python Resource/symbole.py

NetBeans lädt zu "x.png" automatisch "x.svg", im dunklen Design "x_dark.svg".
Jedes Motiv ist einmal gezeichnet (Raster 32 x 32) und wird in allen
gebrauchten Größen abgelegt.
"""
import math
import os

# Farben mit fester Bedeutung: fib = Fasern und Struktur, res = Harz, red = Lasten und Versagen, green = Hinzufügen
LIGHT = dict(ink='#37474f', fib='#1e6fc4', fib2='#8dbdf0', res='#ffc247', res2='#ffe2a3', red='#d9363e', green='#2e9b4f',
             paper='#ffffff', mute='#90a4ae', tint='#dcebfa', metal='#cfd8dc', cut='#ffffff', logo='#0b0b6b')
DARK = dict(ink='#cfd8dc', fib='#5aa9f5', fib2='#2f6fb3', res='#e0a030', res2='#8a6726', red='#ff6b70', green='#4fc274',
            paper='#4b5357', mute='#90a4ae', tint='#35506b', metal='#66747b', cut='#3c3f41', logo='#b9b8ea')
W = 2.0  # Strichstärke im Raster 32 x 32


def path(d, fill='none', stroke=None, w=1.0, extra=''):
    s = f' stroke="{stroke}" stroke-width="{w}" stroke-linejoin="round" stroke-linecap="round"' if stroke else ''
    return f'<path d="{d}" fill="{fill}"{s}{extra}/>'


def rect(x, y, w, h, fill, stroke=None, sw=1.0, r=0):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ''
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}"{s}/>'


def circle(x, y, r, fill='none', stroke=None, sw=1.0):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ''
    return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{fill}"{s}/>'


def group(t, body):
    return f'<g transform="{t}">{body}</g>'


def text(x, y, size, s, fill, weight='normal', anchor='middle'):
    return (f'<text x="{x}" y="{y}" font-family="Arial, Helvetica, sans-serif" font-size="{size}" '
            f'font-weight="{weight}" text-anchor="{anchor}" fill="{fill}">{s}</text>')


def arrow(x1, y1, x2, y2, color, w, head):
    a = math.atan2(y2 - y1, x2 - x1)
    bx, by = x2 - head * math.cos(a), y2 - head * math.sin(a)
    px, py = -math.sin(a) * head * .55, math.cos(a) * head * .55
    return (path(f'M{x1:.2f} {y1:.2f}L{bx:.2f} {by:.2f}', stroke=color, w=w)
            + path(f'M{x2:.2f} {y2:.2f}L{bx + px:.2f} {by + py:.2f}L{bx - px:.2f} {by - py:.2f}Z', color))


# ---- Werkstoffe, Laminat, Berechnungen, Aktionen, Optionen


def st(c, d, col=None, w=W, fill='none'):
    return path(d, fill, col or c['ink'], w)


def dia(y, a=14, b=6.6):
    """Umriss einer Schicht in Schrägansicht mit Mittelpunkt (16, y)."""
    return f'M16 {y-b}L{16+a} {y}L16 {y+b}L{16-a} {y}Z'


def sheet(c, y, fill, a=14, b=6.6):
    return st(c, dia(y, a, b), fill=fill, w=1.8)


def stripes(c, y, col, w=1.7, a=14, b=6.6):
    # Fasern parallel zur Kante unten links -> oben rechts
    s = ''
    for t in (.25, .5, .75):
        x0, y0 = 16 - a + a*t, y + b*t
        s += path(f'M{x0:.2f} {y0:.2f}L{x0+a:.2f} {y0-b:.2f}', stroke=col, w=w)
    return s


def material(c):
    """Block aus Harz mit durchlaufenden Fasern."""
    y, h = 11.5, 9
    b = st(c, f'M2 {y}V{y+h}L16 {y+h+6.6}V{y+6.6}Z', fill=c['res'], w=1.8) + st(c, f'M30 {y}V{y+h}L16 {y+h+6.6}V{y+6.6}Z', fill=c['res'], w=1.8)
    b += sheet(c, y, c['res2']) + stripes(c, y, c['fib'], 2)
    for t in (.25, .5, .75):
        b += circle(2+14*t, y+6.6*t+h/2+.2, 1.7, c['fib'])
    return b


def materials(c):
    return group('translate(9.5 0) scale(.68)', material(c)) + group('translate(0 10) scale(.68)', material(c))


def fibre(c):
    """Zwei Fasern mit sichtbarer Schnittfläche."""
    b = ''
    for x, y in ((8.5, 16.5), (15.5, 23.5)):
        b += path(f'M{x} {y}L{x+8.5} {y-8.5}', stroke=c['ink'], w=10.5) + path(f'M{x} {y}L{x+8.5} {y-8.5}', stroke=c['fib'], w=6.6)
        b += circle(x, y, 3.3, c['fib2'])
    return b


def drop(c):
    return st(c, 'M16 2.5C16 2.5 26 13.5 26 20A10 10 0 0 1 6 20C6 13.5 16 2.5 16 2.5Z', fill=c['res'], w=W) + path('M11 20.5A5.2 5.2 0 0 0 15.4 25.2', stroke=c['paper'] if c is LIGHT else '#fff0c8', w=2.2)


def matrix(c):
    return drop(c)


def matrices(c):
    return group('translate(11 0) scale(.64)', drop(c)) + group('translate(-1 10) scale(.68)', drop(c))


def fibres(c):
    return group('translate(10 -1) scale(.66)', fibre(c)) + group('translate(0 11) scale(.66)', fibre(c))


def micro(c):
    """Querschliff: Fasern in Harz, am Rand angeschnitten."""
    b = '<clipPath id="q"><rect x="3" y="3" width="26" height="26" rx="3"/></clipPath>' + rect(3, 3, 26, 26, c['res'], r=3)
    f = ''.join(circle(x, y, 4.3, c['fib']) for x, y in ((9.5, 16), (22.5, 16), (3, 5), (16, 5), (29, 5), (3, 27), (16, 27), (29, 27)))
    return b + f'<g clip-path="url(#q)">{f}</g>' + rect(3, 3, 26, 26, 'none', c['ink'], W, 3)


def stack(c, n=3, top=9, step=6.2):
    b = ''
    for i in reversed(range(n)):
        b += sheet(c, top + i*step, (c['fib2'], c['res'], c['tint'])[i % 3])
    return b


def laminate(c):
    return stack(c)


def laminates(c):
    return group('translate(9.5 -1) scale(.68)', stack(c)) + group('translate(0 10.5) scale(.68)', stack(c))


def layer(c):
    return sheet(c, 16, c['res2'], 14, 8) + stripes(c, 16, c['fib'], 2.2, 14, 8)

def badge(c, sign):
    col = c['green'] if sign == '+' else c['red']
    b = circle(24, 24, 9, c['cut']) + circle(24, 24, 7.4, col) + path('M20 24H28', stroke='#ffffff', w=2.6)
    return b + (path('M24 20V28', stroke='#ffffff', w=2.6) if sign == '+' else '')


def mark(m, s):
    return lambda c: group('translate(-.5 -.5) scale(.86)', m(c)) + badge(c, s)


# --- Berechnungen


def calc(c):
    b = rect(5, 2, 22, 28, c['paper'], c['ink'], W, 3) + rect(9, 6, 14, 5.5, c['fib2'], r=1)
    for r in range(3):
        for k in range(3):
            b += rect(9 + 5.2*k, 15 + 4.4*r, 3.4, 2.8, c['red'] if (r, k) == (2, 2) else c['ink'], r=.7)
    return b


def lpf(c):
    """Laminat mit Riss."""
    z = 'M17 1L13 8.5L18.5 14L13.5 20L17.5 25.5L15 31'
    return stack(c) + path(z, stroke=c['cut'], w=5) + path(z, stroke=c['red'], w=2.2)


def buckling(c):
    """Stab knickt unter Druck."""
    return (path('M2 22H30', stroke=c['mute'], w=1.4, extra=' stroke-dasharray="2 3"') + st(c, 'M9 22C12 22 12.5 8 16 8C19.5 8 20 22 23 22', c['fib'], 3)
            + arrow(1, 22, 9, 22, c['red'], 2.4, 6.5) + arrow(31, 22, 23, 22, c['red'], 2.4, 6.5))


def support(c, x, y):
    return st(c, f'M{x} {y}L{x-3.6} {y+6}H{x+3.6}Z', fill=c['metal'], w=1.6)


def deformation(c):
    return (path('M5 15H27', stroke=c['mute'], w=1.4, extra=' stroke-dasharray="2 3"') + st(c, 'M5 15C10 24 22 24 27 15', c['fib'], 3)
            + arrow(16, 2, 16, 20, c['red'], 2.4, 7) + support(c, 5, 17) + support(c, 27, 17))


def vibration(c):
    return (st(c, 'M4 16C9 2 13 2 16 16S23 30 28 16', c['fib'], 3) + path('M4 16C9 30 13 30 16 16S23 2 28 16', stroke=c['fib2'], w=2.2, extra=' stroke-dasharray="3 3.4"')
            + circle(4, 16, 2.6, c['ink']) + circle(28, 16, 2.6, c['ink']))


def cutout(c):
    return rect(3, 5, 26, 22, c['tint'], c['ink'], W, 1.5) + '<ellipse cx="16" cy="16" rx="7" ry="5" fill="%s" stroke="%s" stroke-width="2"/>' % (c['cut'], c['ink'])


def vessel(c):
    b = rect(2, 8, 28, 16, c['tint'], c['ink'], W, 8)
    for x, y in ((16, 8), (16, 24)):
        b += arrow(16, 16, x, y + (2 if y < 16 else -2), c['red'], 2, 5)
    return b + arrow(16, 16, 5, 16, c['red'], 2, 5) + arrow(16, 16, 27, 16, c['red'], 2, 5)


def springin(c):
    """Sollwinkel gestrichelt, Istwinkel kleiner."""
    return (path('M6 28V6H29', stroke=c['mute'], w=1.8, extra=' stroke-dasharray="3 3"') + st(c, 'M6 28V11Q6 6 10.6 8.2L27 17.5', c['fib'], 4)
            + arrow(28, 6.5, 26, 14.5, c['red'], 2.2, 6))


def bolted(c):
    """Zwei überlappende Teile im Schnitt mit Bolzen."""
    return (rect(2, 9, 20, 7, c['tint'], c['ink'], W) + rect(10, 16, 20, 7, c['tint'], c['ink'], W)
            + rect(13.5, 5, 5, 22, c['metal'], c['ink'], 1.8) + rect(11, 3, 10, 4, c['metal'], c['ink'], 1.8, 1) + rect(11, 25, 10, 4, c['metal'], c['ink'], 1.8, 1))


def bonded(c):
    """Zwei überlappende Teile im Schnitt, dazwischen die Klebschicht."""
    return (rect(2, 6, 20, 7, c['tint'], c['ink'], W) + rect(10, 19, 20, 7, c['tint'], c['ink'], W) + rect(10, 13, 12, 6, c['res'], c['ink'], W))


def profile(c):
    """I-Querschnitt"""
    return path('M5 4H27V10H19V22H27V28H5V22H13V10H5Z', c['tint'], c['ink'], W) + path('M8.5 7H23.5M16 7V25M8.5 25H23.5', stroke=c['fib'], w=1.8)


def optimization(c):
    return (st(c, 'M4 3V28H30') + st(c, 'M8 6C10 26 20 26 27 8', c['fib'], 2.8) + circle(16.6, 20.8, 4, c['red'], c['cut'], 1.4))


def polar(c):
    return (circle(16, 16, 13, c['paper'], c['mute'], 1.6) + path('M16 3V29M3 16H29', stroke=c['mute'], w=1.4)
            + path('M16 16C9 9 12 4.5 16 4.5S23 9 16 16C23 11 25 13 25 16S23 21 16 16C23 23 20 27.5 16 27.5S9 23 16 16C9 21 7 19 7 16S9 11 16 16Z', c['fib2'], c['fib'], 2))


def carpet(c):
    return (st(c, 'M4 3V28H30') + st(c, 'M8 6C12 9 20 18 28 23M8 13C12 15 17 19 22 24M8 20L15 24', c['fib'], 2)
            + st(c, 'M13 10V23M20 16.5V22', c['fib2'], 2))


def axes3(c, x=16, y=17):
    return st(c, f'M{x} {y}V2M{x} {y}L3 27M{x} {y}L29 27', c['mute'], 1.8)


def puck(c):
    """Bruchkörper der Einzelschicht."""
    return axes3(c) + group('rotate(-32 16 17)', '<ellipse cx="16" cy="17" rx="12" ry="6.4" fill="%s" stroke="%s" stroke-width="2"/><ellipse cx="16" cy="17" rx="3.6" ry="6.4" fill="none" stroke="%s" stroke-width="1.4"/>' % (c['fib2'], c['ink'], c['ink']))


def body(c):
    """Versagenskörper des Laminats."""
    return axes3(c) + st(c, 'M16 6L27 15L20 26L8 24L5 13Z', fill=c['res'], w=W) + st(c, 'M16 6L14 16L5 13M14 16L27 15M14 16L8 24M14 16L20 26', w=1.3)


# --- Datei und Aktionen


PAGE = 'M6 2.5H19L26 9.5V29.5H6Z'


def page(c):
    return st(c, PAGE, fill=c['paper']) + st(c, 'M19 2.5V9.5H26', w=1.8)


def filenew(c):
    return group('translate(-1.5 -.5) scale(.95)', page(c)) + badge(c, '+')


def fileopen(c):
    return st(c, 'M3 26V6H12L15 9.5H26V13', fill=c['res2']) + st(c, 'M3 26L8 13H31L26 26Z', fill=c['res'])


def save(c):
    return st(c, 'M4 4H23L28 9V28H4Z', fill=c['fib2']) + rect(9.5, 4, 11, 7.5, c['paper'], c['ink'], 1.6) + rect(8.5, 17, 15, 11, c['paper'], c['ink'], 1.6)


def export(c):
    return group('translate(-3 0)', page(c)) + path('M12 19H25', stroke=c['cut'], w=7) + arrow(11, 19, 31, 19, c['fib'], 3, 8)


def snapshot(c):
    return st(c, 'M3 9H10L12 5H20L22 9H29V27H3Z', fill=c['metal']) + circle(16, 17.5, 5.8, c['fib2'], c['ink'], W)


def edit(c):
    return st(c, 'M4 28L6 20L21.5 4.5L27.5 10.5L12 26Z', fill=c['res']) + st(c, 'M18 8L24 14M6 20L12 26', w=1.7)


# --- Optionen


def fmt(c):
    return rect(1.5, 6, 29, 20, c['paper'], c['ink'], W, 3) + text(16, 21, 13.5, '1,23', c['ink'], 'bold')


def opt3d(c):
    return st(c, 'M16 3L28 9.5V22.5L16 29L4 22.5V9.5Z', fill=c['fib2']) + path('M16 3L28 9.5L16 16L4 9.5Z', c['tint'], c['ink'], 2) + st(c, 'M16 16V29')


def chart(c):
    return st(c, 'M4 3V28H30') + rect(8, 17, 5, 11, c['fib2'], c['ink'], 1.5) + rect(15.5, 11, 5, 17, c['res'], c['ink'], 1.5) + rect(23, 6, 5, 22, c['fib'], c['ink'], 1.5)


def matdb(c):
    e = lambda y, f: '<ellipse cx="16" cy="%s" rx="11.5" ry="4.2" fill="%s" stroke="%s" stroke-width="2"/>' % (y, f, c['ink'])
    return st(c, 'M4.5 7V25A11.5 4.2 0 0 0 27.5 25V7', fill=c['res']) + st(c, 'M4.5 13A11.5 4.2 0 0 0 27.5 13M4.5 19A11.5 4.2 0 0 0 27.5 19') + e(7, c['res2'])


def gear(c):
    p = []
    for k in range(32):
        r = 13.5 if k % 4 in (0, 1) else 10; a = (k-.5)*math.pi/16; p.append(f'{16+r*math.cos(a):.1f} {16+r*math.sin(a):.1f}')
    return st(c, 'M' + 'L'.join(p) + 'Z', fill=c['metal'], w=1.8) + circle(16, 16, 4.4, c['cut'], c['ink'], 1.8)


def window(c):
    return rect(2, 4, 28, 24, c['paper'], c['ink'], W, 2) + path('M3 5H29V10H3Z', c['fib2']) + st(c, 'M2 10H30M12 10V28')


def misc(c):
    return ''.join(st(c, f'M3 {y}H29') + circle(x, y, 3.8, f, c['ink'], 1.8) for y, x, f in ((7, 11, c['fib2']), (16, 21, c['res']), (25, 13, c['fib2'])))


# ---- Lasten, Steifen ---------------------------------------------------------
def plate(c, x=2, y=17, w=28, h=10, s=7):
    return path(f'M{x} {y + h}L{x + s} {y}H{x + w}L{x + w - s} {y + h}Z', c['tint'], c['ink'], W)


def pointload(c):
    return plate(c) + arrow(16, 2, 16, 22, c['red'], 2.6, 8)


def lineload(c):
    return plate(c) + path('M5.5 4.5H26.5', stroke=c['red'], w=2.2) + arrow(5.5, 4.5, 5.5, 22, c['red'], 2.2, 8) + arrow(26.5, 4.5, 26.5, 22, c['red'], 2.2, 8)


def surfaceload(c):
    b = plate(c, 2, 19, 28, 10, 7) + path('M3 11L9 3H29L23 11Z', stroke=c['red'], w=1.8)
    for x, y, z in ((9, 3, 20), (29, 3, 20), (3, 11, 29), (23, 11, 29)):
        b += arrow(x, y, x, z, c['red'], 1.8, 7)
    return b


def i_stiffener(c):
    return rect(12, 2, 8, 28, c['metal'], c['ink'], 1.8)


def t_stiffener(c):
    return path('M12 2H20V23H30V30H2V23H12Z', c['metal'], c['ink'], 1.8)


def free_stiffener(c):
    return path('M5 4.5C10 .5 13 1.5 16 4C19 6.5 23 2.5 28 5.5C31.5 8 27.5 12 28.5 16C29 18 29.5 20 28 21C24 21.5 22 26 18 30C14 25.5 8 26 4.5 24C3 20 4.5 16 3.5 13C1.5 10 2 7 5 4.5Z', c['metal'], c['ink'], 1.8)


def legend(c):
    return rect(3, 3, 26, 26, 'none', c['ink'], 2.4) + path('M8 10H24M8 16H24M8 22H24', stroke=c['ink'], w=2)


# ---- Laminateditor
def blue(c):
    return c['fib'], c['fib2']


def bottom(c):
    d, l = blue(c)
    return path('M11 2H21V13H27.5L16 25L4.5 13H11Z', l, d, 2) + path('M3 29.3H29', stroke=d, w=2.6)


def loop(c):
    d, l = blue(c)
    a = 'M3 13C5 5.5 14 2.5 21 6L23.5 2.5L29 12L18 13L20 9.8C15 7.4 9.5 8.6 7.5 13.6Z'
    return path(a, l, d, 1.4) + group('rotate(180 16 16)', path(a, l, d, 1.4))


def rotate(c):
    d, l = blue(c)
    return (path('M5.5 13A11.2 11.2 0 1 1 9 24.6', stroke=d, w=3.2) + path('M1 10L11.6 10.6L4.6 18.6Z', d)
            + path('M16 11V21M11 16H21', stroke=l, w=1.8))


def database_import(c):
    return (group('translate(-.5 -.5) scale(.86)', matdb(c)) + circle(24, 24, 9, c['cut']) + circle(24, 24, 7.4, c['fib'])
            + path('M24 19.6V28M20.6 24.8L24 28.2L27.4 24.8', stroke='#ffffff', w=2.4))


LOGO = ('M1120.26 18.52c0,0 -539.7,214.84 -671.2,276.33 -131.5,61.49 -162.98,82.23 -213.73,112.98 -50.75,30.74 -97.79,65.56 -124.46,88.16 '
        '-27.04,22.6 -45.19,43.71 -57.04,57.79 -11.85,14.45 -16.67,20.74 -21.11,28.52 -4.45,7.78 -10,19.63 -11.11,26.3 -1.11,6.3 -3.7,15.93 '
        '-2.96,24.45 1.11,8.15 4.45,16.67 9.63,27.04 5.19,10.37 20,24.45 32.23,34.08 12.22,9.63 31.12,20 49.64,27.41 18.15,7.78 48.9,16.67 '
        '71.86,23.34 22.97,6.67 53.71,14.08 82.23,19.63 28.15,5.19 68.9,10.74 106.31,14.82 37.78,4.07 104.46,8.89 144.83,11.11 40.38,2.59 '
        '73.71,4.07 124.09,5.56 50.38,1.48 212.99,1.85 212.99,1.85')


def ilr(color, w, letters):
    """Logo wie in ILRLogo_weiss.svg, Raster 1139 x 816."""
    return (path(LOGO, stroke=color, w=w) + path('M457.58 666.75L498.7 487.47M529.81 665.64L585.37 423.76M601.67 666.75L642.79 487.47', stroke=color, w=letters)
            + circle(513, 424, letters * .75, color) + circle(695, 491, letters * .75, color))


def logo(c):
    return group('translate(0 4.6) scale(.0281)', ilr(c['logo'], 76, 44))


# ---- 3D-Ansicht ---------------------------------------------------------------
def plane(name):
    return lambda c: (arrow(5, 28, 5, 3, c['ink'], 1.8, 8) + arrow(4.1, 27.1, 31, 27.1, c['ink'], 1.8, 8)
                      + text(20, 14, 18, name, c['ink']))


def diagonal(c):
    return arrow(11, 21, 11, 2, c['ink'], 1.8, 8) + arrow(11, 21, 31, 21, c['ink'], 1.8, 8) + arrow(11, 21, 1.5, 31, c['ink'], 1.8, 8)


def fit(c):
    return ''.join(arrow(16, 16, x, y, c['ink'], 1.8, 9) for x in (2, 30) for y in (2, 30))


def net(c):
    return path('M8 1.5V30.5M24 1.5V30.5M1 8H31M1 24H31', stroke=c['ink'], w=2)


# ---- Randbedingungen (120 x 54) ----------------------------------------------
def bearing(c, x, y):
    k = c['ink']
    b = circle(x, y, 3.2, stroke=k, sw=1) + path(f'M{x} {y + 3.2}L{x - 12.5} {y + 23}H{x + 12.5}Z', stroke=k, w=1)
    return b + ''.join(path(f'M{x - 14 + i * 5} {y + 34}L{x - 8 + i * 5} {y + 27}', stroke=k, w=1) for i in range(5))


def clamp(c, x, y, side):
    k = c['ink']
    return (path(f'M{x} {y - 14}V{y + 14}', stroke=k, w=1)
            + ''.join(path(f'M{x} {y - 14 + i * 5}L{x + side * 7} {y - 9 + i * 5}', stroke=k, w=1) for i in range(5)))


def boundary(name):
    def draw(c):
        y = {'CC': 27, 'CF': 27, 'FF': 27}.get(name, 14)
        l, r = name[0], name[1]
        x0, x1 = 16, 104
        b = rect(x0, y - 1.7, x1 - x0, 3.4, c['cut'] if c is DARK else '#ffffff', c['ink'], 1)
        for side, x, s in ((l, x0, -1), (r, x1, 1)):
            if side == 'C':
                b += clamp(c, x, y, s)
            elif side == 'S':
                b += bearing(c, x, y + 5)
        return b
    return draw


# ---- Maßbilder der Steifen ---------------------------------------------------
def hatch(c):
    return (f'<pattern id="h" width="6" height="6" patternUnits="userSpaceOnUse"><path d="M-1 7L7 -1M-1 1L1 -1M5 7L7 5" stroke="{c["ink"]}" stroke-width="1"/></pattern>')


def dim(c, x1, y1, x2, y2):
    k, mx, my = c['ink'], (x1 + x2) / 2, (y1 + y2) / 2
    t = (0, 9) if y1 == y2 else (9, 0)
    return (arrow(mx, my, x1, y1, k, 1, 8) + arrow(mx, my, x2, y2, k, 1, 8)
            + ''.join(path(f'M{x - t[0]} {y - t[1]}L{x + t[0]} {y + t[1]}', stroke=k, w=1) for x, y in ((x1, y1), (x2, y2))))


def sub(c, x, y, a, b):
    return text(x, y, 19, a, c['ink'], anchor='end') + text(x + 1, y + 5, 13, b, c['ink'], anchor='start')


def dim_small(c, x1, x2, y):
    k = c['ink']
    return (arrow(x1 - 28, y, x1, y, k, 1, 8) + arrow(x2 + 28, y, x2, y, k, 1, 8)
            + path(f'M{x1} {y - 9}V{y + 9}M{x2} {y - 9}V{y + 9}', stroke=k, w=1))


def axes(c, x, y):
    k = c['ink']
    return (path(f'M{x} {y - 130}V{y}', stroke=k, w=1, extra=' stroke-dasharray="9 4 2 4"') + arrow(x, y, x, y - 34, k, 1.4, 9)
            + arrow(x, y, x + 32, y, k, 1.4, 9) + text(x - 21, y - 22, 19, 'z`', k))


def i_dimensions(c):
    return (hatch(c) + rect(123, 91, 20, 124, 'url(#h)', c['ink'], 1.2) + axes(c, 133, 215) + dim(c, 87, 92, 87, 214)
            + dim_small(c, 123, 143, 59) + sub(c, 131, 27, 't', '1') + sub(c, 58, 152, 'w', '1'))


def t_dimensions(c):
    return (hatch(c) + path('M98 53H220V77H167V198H151V77H98Z', 'url(#h)', c['ink'], 1.2) + axes(c, 159, 198) + dim(c, 98, 36, 220, 36)
            + sub(c, 161, 26, 'w', '1') + dim(c, 74, 78, 74, 197) + sub(c, 52, 138, 'w', '2')
            + arrow(74, 38, 74, 53, c['ink'], 1, 8) + arrow(74, 92, 74, 78, c['ink'], 1, 8) + path('M65 53H83', stroke=c['ink'], w=1)
            + sub(c, 45, 68, 't', '1') + dim_small(c, 151, 167, 215) + sub(c, 198, 222, 't', '2'))


# ---- Erste Schritte (Schaltflächen des Startbildschirms) ---------------------
def button(body, w, h, c):
    fill, line = ('#4c5052', '#6a6e70') if c is DARK else ('#f2f4f7', '#a9b2bd')
    return rect(1, 1, w - 2, h - 2, fill, line, 1.4, 8) + body


def step(motif):
    return lambda c: button(group('translate(26 16) scale(1.5)', motif(c)), 100, 80, c)


def step_import(c):
    return button(group('translate(17 26) scale(1.5)', matdb(c)) + arrow(70, 50, 86, 50, c['mute'], 3, 9)
                  + group('translate(91 28) scale(1.4)', material(c)), 150, 100, c)


def draping(c):
    """Kuppel, über die sich ein Gewebe legt."""
    b = st(c, 'M2 25C6 25 6.5 21 7.5 16.5C9 9.5 12 5 16 5S23 9.5 24.5 16.5C25.5 21 26 25 30 25L25 29.5H7Z', fill=c['fib2'], w=1.8)
    b += path('M16 5V29.5M10 9.5C11 16 11 23 9.5 29.5M22 9.5C21 16 21 23 22.5 29.5', stroke=c['fib'], w=1.7)
    b += path('M9 12.5C13 15 19 15 23 12.5M7 19.5C12 22.5 20 22.5 25 19.5', stroke=c['fib'], w=1.7)
    return b


def coupon(c):
    """Verteilung der Messwerte, links davon die abgesicherte Festigkeit."""
    b = path('M2 27C9 27 11 5 18 5S25 27 31 27Z', c['fib2'], c['fib'], 1.8)
    b += path('M9 2V30', stroke=c['ink'], w=2.2, extra=' stroke-dasharray="4 3"')
    return b + ''.join(circle(x, 22, 1.7, c['ink']) for x in (14, 18, 22))


P = 'Classical_Laminated_Plate_Theory'
STIFF = 'AdditionalStiffeners/src/de/elamx/clt/plate/AdditionalStiffeners/resources/'
PLATE = P + '_Plate_UI/src/de/elamx/clt/plateui/resources/'
CALC = P + '_UI/src/de/elamx/clt/calculation/resources/'
FILE = 'File_Support/src/de/elamx/filesupport/resources/'
VIEW = 'File_View/src/de/elamx/fileview/resources/'
ACT = 'GlobalActions/src/de/elamx/actions/resources/'
EDIT = 'LaminatEditor/src/de/elamx/laminateditor/resources/'
FAIL = 'FailureCriterionView3D/src/de/elamx/failureview3d/resources/'
MICRO = 'MicromechanicsUI/src/de/elamx/micromechanicsui/resources/'
V3D = 'View3DSuite/View3D/src/de/view3d/resources/'
START = 'WelcomeScreen/src/de/elamx/welcome/resources/'
MAT = 'MaterialDatabase/src/de/elamx/materialdb/'

# Ersetzt die Symbole, die NetBeans für seine eigenen Optionsseiten mitbringt
OPTIONS = 'branding/modules/org-netbeans-'
MISC = 'Core/src/org/netbeans/modules/options/resources/advanced'

# Datei ohne Endung, Motiv, Breite [, Höhe, Raster]
FILES = []


def add(motif, *files, size=16, height=None, box=(32, 32)):
    for f in files:
        FILES.append((f, motif, size, height or size, box))


def both(motif, *files):
    add(motif, *files)
    add(motif, *(f + '24' for f in files), size=24)


both(carpet, 'CarpetPlots/src/de/elamx/carpetplots/resources/carpetplot')
both(draping, 'Draping_UI/src/de/elamx/drapingui/resources/draping')
both(bolted, 'Joints_UI/src/de/elamx/jointsui/resources/bolted')
both(bonded, 'Joints_UI/src/de/elamx/jointsui/resources/bonded')
both(coupon, 'CouponTests_UI/src/de/elamx/coupontestsui/resources/coupontest')
both(profile, 'Profile_UI/src/de/elamx/profileui/resources/profile')
both(cutout, P + '_Cutout_UI/src/de/elamx/clt/cutoutui/resources/cutout')
both(lpf, P + '_LastPlyFailure_UI/src/de/elamx/clt/calculation/lastplyfailureui/resources/LastPlyFailureAnalysis')
both(optimization, P + '_Optimization_UI/src/de/elamx/clt/optimizationui/resources/optimization')
both(buckling, PLATE + 'buckling')
both(deformation, PLATE + 'deformation')
both(vibration, PLATE + 'vibration')
both(vessel, P + '_PressureVessel_UI/src/de/elamx/clt/pressurevesselui/resources/pressurevessel')
both(springin, P + '_Spring-In_UI/src/de/elamx/clt/springinui/resources/springin')
both(calc, CALC + 'kcalc')
both(polar, CALC + 'polarchart')
both(puck, FAIL + 'puck')
both(fileopen, FAIL + 'fileopen', FILE + 'fileopen', MAT + 'resources/fileopen')
both(filenew, FILE + 'filenew')
both(save, FILE + 'save')
both(edit, VIEW + 'edit', MICRO + 'edit')
both(mark(laminate, '+'), ACT + 'addlaminate', EDIT + 'addlaminate')
both(mark(laminate, '-'), ACT + 'deletelaminate')
both(mark(material, '+'), ACT + 'addmaterial')
both(mark(material, '-'), ACT + 'deletematerial')
both(export, ACT + 'export')
both(snapshot, ACT + 'snapshot')
both(mark(fibre, '+'), MICRO + 'addfibre')
both(mark(fibre, '-'), MICRO + 'deletefibre')
both(mark(matrix, '+'), MICRO + 'addmatrix')
both(mark(matrix, '-'), MICRO + 'deletematrix')
both(mark(micro, '+'), MICRO + 'addmicromechanicmaterial')
both(micro, MICRO + 'micromechanics')

add(body, 'LaminateFailureBody/src/de/elamx/laminatfailurebody/resources/laminatversagenskoerper')
add(body, FAIL + 'laminatversagenskoerper24', 'LaminateFailureBody/src/de/elamx/laminatfailurebody/resources/laminatversagenskoerper24', size=24)
add(pointload, P + '_3DView/src/de/elamx/clt/view3d/resources/force', PLATE + 'force', size=24)
add(legend, PLATE + 'legend24', size=24)
add(edit, PLATE + 'edit')
add(logo, CALC + 'ilr_icon16', FILE + 'ilr_icon16', EDIT + 'ilr_icon16', VIEW + 'eLamX-File-Logo')
add(laminate, VIEW + 'laminate', EDIT + 'laminate')
add(laminates, VIEW + 'laminates')
add(layer, EDIT + 'layer')
add(material, VIEW + 'material')
add(matdb, MAT + 'resources/material32', size=32)
add(materials, VIEW + 'materials')
add(bottom, EDIT + 'bottom')
add(loop, EDIT + 'loop')
add(rotate, EDIT + 'rotate_16')
add(database_import, MAT + 'configure')
add(fibre, MICRO + 'fibre')
add(fibres, MICRO + 'fibres')
add(matrix, MICRO + 'matrix')
add(matrices, MICRO + 'matrices')
add(micro, MICRO + 'mmmaterial')
add(window, START + 'welcome')
add(chart, 'JFreeChart/src/org/jfree/resources/chart_icon32', size=32)
add(fmt, 'Core/src/de/elamx/core/globalproperties/icon32x32', size=32)
add(gear, OPTIONS + 'core-ui.jar/org/netbeans/core/ui/options/general/generalOptions', size=32)
add(window, OPTIONS + 'core-windows.jar/org/netbeans/core/windows/options/appearance32', size=32)
# Dieses Symbol lädt NetBeans ohne Branding; ein SVG gleichen Namens in einem eigenen Modul hat Vorrang vor dem PNG
add(misc, MISC, size=32)

for name in ('x-y', 'x-z', 'y-z'):
    add(plane(name.replace('-', '')), V3D + name, size=24)
add(diagonal, V3D + 'diag', size=24)
add(fit, V3D + 'fit', size=24)
add(net, V3D + 'net', size=24)
add(opt3d, V3D + '3dproperties32', size=32)

for name, motif in (('PointLoad', pointload), ('LineLoad_const_full', lineload), ('SurfaceLoad_const_full', surfaceload),
                    ('FreieEingabeVersteifung', free_stiffener)):
    add(motif, PLATE + name, size=64)
    add(motif, PLATE + name + '16')
for name, motif in (('IVersteifung', i_stiffener), ('TVersteifung', t_stiffener)):
    add(motif, STIFF + name, size=64)
    add(motif, STIFF + name + '16')
for name in ('CC', 'CF', 'FF', 'SC', 'SF', 'SS'):
    add(boundary(name), PLATE + name, size=120, height=54, box=(120, 54))
add(i_dimensions, STIFF + 'I-Stringer', size=264, height=228, box=(264, 228))
add(t_dimensions, STIFF + 'T-Stringer', size=265, height=235, box=(265, 235))
add(step(mark(material, '+')), START + 'NewMaterial', size=100, height=80, box=(100, 80))
add(step(mark(laminate, '+')), START + 'NewLaminate', size=100, height=80, box=(100, 80))
add(step_import, START + 'ImportMaterial', size=150, height=100, box=(150, 100))


def main():
    os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
    count = 0
    for name, motif, w, h, box in FILES:
        if name.startswith(OPTIONS) or name == MISC:
            os.makedirs(os.path.dirname(name), exist_ok=True)
        elif not (os.path.exists(name + '.png') or os.path.exists(name + '.gif')):
            raise SystemExit(f'{name}: keine PNG- oder GIF-Datei dazu')
        bodies = [motif(LIGHT), motif(DARK)]
        for suffix, body in zip(('', '_dark'), bodies):
            if suffix and body == bodies[0]:
                continue
            with open(name + suffix + '.svg', 'w', encoding='utf-8', newline='\n') as f:
                f.write(f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {box[0]} {box[1]}">{body}</svg>\n')
            count += 1
    print(count, 'Dateien')


if __name__ == '__main__':
    main()
