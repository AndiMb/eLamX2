#!/usr/bin/env python3
"""Erzeugt die SVG-Symbole von eLamX neben den gleichnamigen PNG- und GIF-Dateien.

Aufruf im Hauptordner:  python Resource/symbole.py

NetBeans lädt zu "x.png" automatisch "x.svg", im dunklen Design "x_dark.svg".
Jedes Motiv ist einmal gezeichnet (Raster 32 x 32) und wird in allen
gebrauchten Größen abgelegt.
"""
import math
import os

LIGHT = dict(ink='#262626', grey='#9a9a9a', soft='#c4c4c4', navy='#28156e', navy2='#6f6899', navy3='#9791bd',
             navyhi='#a9a4cc', logo='#0b0b6b', paper='#ffffff', edge='#8a8a8a', wm='#9a97bb', cut='#ffffff')
DARK = dict(ink='#d4d4d4', grey='#8c8c8c', soft='#6e6e6e', navy='#7768cf', navy2='#a298e0', navy3='#c3bcf0',
            navyhi='#d2ccf6', logo='#b9b8ea', paper='#f2f2f2', edge='#b0b0b0', wm='#77759a', cut='#3c3f41')


def grad(i, stops, x1=0, y1=0, x2=1, y2=0):
    s = ''.join(f'<stop offset="{o}" stop-color="{c}"/>' for o, c in stops)
    return f'<linearGradient id="{i}" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">{s}</linearGradient>'


def radial(i, stops, cx=.5, cy=.5, r=.5):
    s = ''.join(f'<stop offset="{o}" stop-color="{c}"/>' for o, c in stops)
    return f'<radialGradient id="{i}" cx="{cx}" cy="{cy}" r="{r}">{s}</radialGradient>'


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


# ---- Laminat, Werkstoff ------------------------------------------------------
STRIPS = (grad('sg', [(0, '#eef4cc'), (.45, '#cfe07a'), (1, '#a3c51c')])
          + grad('sb', [(0, '#e2f5ff'), (.5, '#a9defb'), (1, '#74c4f0')])
          + grad('sp', [(0, '#e9d8ee'), (.5, '#a97fbd'), (1, '#77408f')]))


def strips(x, y, w, h):
    t = h / 3
    return ''.join(rect(x, y + i * t, w, t, f'url(#{g})') for i, g in enumerate(('sg', 'sb', 'sp')))


def laminate(c):
    return STRIPS + strips(1, 4, 30, 24)


def laminates(c):
    return STRIPS + strips(9, 2, 22, 17) + rect(.2, 12.2, 23.6, 18.6, c['cut']) + strips(1, 13, 22, 17)


def layer(c):
    return STRIPS + rect(1, 11.5, 30, 9, 'url(#sb)')


def plus(c):
    d = 'M20.5 1.5h5v4.5h4.5v5h-4.5v4.5h-5v-4.5h-4.5v-5h4.5z'
    return path(d, '#ffffff', '#ffffff', 3.2) + path(d, '#1c8f1c')


def minus(c):
    d = 'M16.5 4.5h13.5v5h-13.5z'
    return path(d, '#ffffff', '#ffffff', 3.2) + path(d, '#1c8f1c')


BLOB = 'M10 5.5C14 5 16.5 2 21 3.2C24.5 4.2 23.8 8.4 26 11C28.4 13.8 30.6 15.6 28.8 19C27 22 24.4 21.4 21.6 24.6C19 27.6 17.4 30.2 14 28.8C10.6 27.4 10.8 23.8 7.6 21.4C4.6 19.2 1.6 18 2.6 14.4C3.6 10.8 6.4 6 10 5.5Z'


def blob(i, hi, base):
    return radial(i, [(0, hi), (.55, base), (1, base)], .42, .62, .62) + path(BLOB, f'url(#{i})')


def material(c):
    return blob('m', c['navyhi'], c['navy'])


def materials(c):
    return (group('translate(12 5) scale(.62)', blob('m1', c['navyhi'], c['navy']))
            + group('translate(0 1) scale(.62)', blob('m2', '#8fd0a4', '#1c9143'))
            + group('translate(4.5 11) scale(.64)', blob('m3', '#ffd2a4', '#ee7f1c')))


def rod(i, base, mid, hi):
    return (grad(i, [(0, base), (.35, mid), (.8, hi), (1, mid)], 0, 0, 1, 1)
            + path('M3.7 20.3L19.9 3.6A6.2 6.2 0 0 1 28.6 12.4L12.3 28.7Z', f'url(#{i})')
            + circle(8, 24.5, 6.1, base))


def fibre(c):
    return rod('f', c['navy'], c['navy2'], c['navy3'])


def fibres(c):
    return (group('translate(4 -1.5) scale(.6)', rod('f2', '#1c9143', '#57b272', '#9ad3ab'))
            + group('translate(0 13) scale(.6)', rod('f1', c['navy'], c['navy2'], c['navy3']))
            + group('translate(13 9.5) scale(.6)', rod('f3', '#ee7f1c', '#f6a55c', '#fbcda1')))


def cube(front, top, side, op=1):
    o = f' opacity="{op}"'
    return (path('M2 10H23V31H2Z', front, extra=o) + path('M2 10L9.5 2H30.5L23 10Z', top, extra=o)
            + path('M23 10L30.5 2V23L23 31Z', side, extra=o))


def matrix(c):
    return cube(c['navy'], c['navy2'], c['navy3'])


def matrices(c):
    return (group('translate(2 0) scale(.55)', cube('#ee7f1c', '#f6a55c', '#fbcda1'))
            + group('translate(15 6.5) scale(.53)', cube(c['navy'], c['navy2'], c['navy3']))
            + group('translate(0 14) scale(.57)', cube('#1c9143', '#57b272', '#9ad3ab')))


def mmmaterial(c):
    return (cube(c['navy3'], c['navyhi'], c['navyhi'], .75)
            + group('translate(6.5 9.5) scale(.55)', rod('f', c['navy'], c['navy2'], c['navy2'])))


# ---- Berechnungen ------------------------------------------------------------
def calculator(c):
    b = (grad('cb', [(0, '#f4f4f6'), (1, '#c3c5cc')], 0, 0, 1, 1)
         + rect(5, 1.5, 22, 29, 'url(#cb)', '#777a82', 1.2, 2) + rect(8, 4.5, 16, 6, '#2f9a35', '#1f6b24', .8))
    for r in range(4):
        for k in range(4):
            col = '#e0705a' if (r, k) == (0, 3) else '#7f97cf' if r == 0 else '#8f939c'
            b += rect(8 + k * 4.25, 13.5 + r * 4.1, 3.1, 2.7, col, r=.6)
    return b


def lastply(c):
    return (STRIPS + strips(1, 5, 30, 24) + path('M12.5 3L10 9L13.5 13L9.5 18L13 23L10.5 30', stroke=c['cut'], w=2.8)
            + group('translate(16 .5) scale(.52)', rect(3, -.5, 26, 33, c['cut'], r=2) + calculator(c)))


def optimization(c):
    g = '#0f8a3c'
    return (STRIPS + strips(1, 1, 30, 30) + path('M9 26.5C2.5 21 3 8.5 10.5 5.6', stroke=g, w=2.2)
            + path('M15.2 4.6L8.8 1.4L10.4 9Z', g) + path('M20.5 5.5C28 5.5 29 13 22 15.6', stroke=g, w=2.2)
            + path('M16.4 16.4L23.4 11.6L23.4 19.6Z', g))


RAINBOW = [(0, '#0a3cf0'), (.22, '#0fb4f0'), (.42, '#17d96a'), (.62, '#8fe514'), (.8, '#ffe414'), (1, '#f2590d')]
SADDLE = 'M1 16C6 13 8 3.5 12.5 2.5C17 1.8 20 10 31 15.5C27 18.5 24.5 24 20 28C17 30.4 14.6 29.5 12.5 27C9.4 23.4 5.5 18.5 1 16Z'


def buckling(c):
    return (grad('r', RAINBOW, .3, 0, .62, 1) + path(SADDLE, 'url(#r)')
            + path('M8.3 9.8C13 12 18 17 24.6 23M4.4 14.4C10 16 14.5 20 18.3 29', stroke='#00000030', w=.8))


def vibration(c):
    return buckling(c) + path('M2.5 15.5C5 22 7.5 24.5 10 22C14.5 17.5 16.5 7 20.5 7.5C24 8 26 12.5 29 16.5', stroke='#dc1846', w=3)


def deformation(c):
    return (grad('r', RAINBOW, 0, 0, 0, 1)
            + path('M2 6.5C6 11 8 12.6 12 12.4C15.5 12.2 17 7.5 19.5 4.5C23 8.5 27 11.5 30.5 15C27.5 17 25 24.5 20.6 26.4C16.6 28.2 11 26.6 8.6 23C6 19 4.6 12.5 2 6.5Z', 'url(#r)')
            + path('M12 12.4C14 17 16.5 22.5 20.6 26.4M6.4 10.6C8 16 10.6 21.6 13.6 26.4', stroke='#00000030', w=.8))


def cutout(c):
    return (rect(1, 1, 30, 30, '#19dd7e') + path('M10 1H22L18.5 12H13.5Z', '#14a6f0') + path('M10 31H22L18.5 20H13.5Z', '#14a6f0')
            + path('M14 4H18L17 12H15Z', '#0b45e6') + path('M14 28H18L17 20H15Z', '#0b45e6')
            + path('M1 11L7 16L1 21Z', '#4be8d2') + path('M31 11L25 16L31 21Z', '#4be8d2')
            + circle(16, 16, 6.4, '#c8e81c') + circle(16, 16, 5.1, c['cut']))


def pressurevessel(c):
    b = circle(16, 16, 14, stroke=c['ink'], sw=2) + circle(16, 16, 10.8, stroke=c['ink'], sw=1.4)
    for k in range(8):
        a = k * math.pi / 4
        b += arrow(16 + 3 * math.cos(a), 16 + 3 * math.sin(a), 16 + 9.8 * math.cos(a), 16 + 9.8 * math.sin(a), '#e8141c', 1.5, 4.6)
    return b


def springin(c):
    return path('M4 28V13C4 8.5 7 5.5 11.5 5L28 3.5L29 10L14.5 11.4C12.4 11.6 11 13 11 15V28Z', c['grey'], c['ink'], 1.8)


def polarchart(c):
    b = path('M16 2V30M2 16H30M6 6L26 26M26 6L6 26', stroke=c['soft'], w=.9)
    b += path('M16 16C6 10 10 3 16 2.5C22 3 26 10 16 16C26 10 29.5 10 29.5 16C29.5 22 22 26 16 16C22 26 22 29 16 29.5C10 29 6 22 16 16C6 22 2.5 22 2.5 16C2.5 10 10 6 16 16', stroke='#e04545', w=1.5)
    return b + path('M16 8L17.8 14.2L24 16L17.8 17.8L16 24L14.2 17.8L8 16L14.2 14.2Z', '#3a4fe0')


def carpetplot(c):
    return (path('M5 6L9 13L16 20.5L26 26.5M5 14.5L15 19M5 20L20 23.2M9 13V26M15 19.5V26', stroke=c['edge'], w=1.5)
            + arrow(5, 28, 5, .8, c['ink'], 1.8, 5.5) + arrow(3.5, 26.5, 31.2, 26.5, c['ink'], 1.8, 5.5))


def puck(c):
    return (grad('p', [(0, '#c9c9c9'), (.5, '#969696'), (1, '#6c6c6c')] if c is DARK else [(0, '#a5a5a5'), (.5, '#6d6d6d'), (1, '#474747')], 0, 0, .4, 1)
            + group('rotate(42 16 16)', '<ellipse cx="16" cy="16" rx="15.4" ry="5.6" fill="url(#p)"/>'
                    + path('M16 10.4C18.5 13 18.5 19 16 21.6M.8 16C10 18.6 22 18.6 31.2 16', stroke='#ffffff70', w=.9)))


def failurebody(c):
    return (path('M1 10L14 1.5L29.5 17.5L18.5 29.5Z', '#e2620c') + path('M1 10L6 5.5L16 1.2L30 17.5Z', '#6b8010')
            + path('M1 10L6 5.8L18.5 29.5Z', '#c79a08') + path('M6 5.8L30 17.5L18.5 29.5Z', '#e2620c')
            + path('M30 17.5L18.5 29.5L20.5 30.6L30.4 19.6Z', '#6e2408'))


# ---- Lasten, Steifen ---------------------------------------------------------
def plate(c, x=2, y=17, w=28, h=10, s=7):
    return path(f'M{x} {y + h}L{x + s} {y}H{x + w}L{x + w - s} {y + h}Z', c['grey'], c['ink'], 1.7)


RED = '#e31b23'


def pointload(c):
    return plate(c) + arrow(16, 2, 16, 22, RED, 2.6, 8)


def lineload(c):
    return plate(c) + path('M5.5 4.5H26.5', stroke=RED, w=2.2) + arrow(5.5, 4.5, 5.5, 22, RED, 2.2, 8) + arrow(26.5, 4.5, 26.5, 22, RED, 2.2, 8)


def surfaceload(c):
    b = plate(c, 2, 19, 28, 10, 7) + path('M3 11L9 3H29L23 11Z', stroke=RED, w=1.8)
    for x, y, z in ((9, 3, 20), (29, 3, 20), (3, 11, 29), (23, 11, 29)):
        b += arrow(x, y, x, z, RED, 1.8, 7)
    return b


def i_stiffener(c):
    return rect(12, 2, 8, 28, c['grey'], c['ink'], 1.8)


def t_stiffener(c):
    return path('M12 2H20V23H30V30H2V23H12Z', c['grey'], c['ink'], 1.8)


def free_stiffener(c):
    return path('M5 4.5C10 .5 13 1.5 16 4C19 6.5 23 2.5 28 5.5C31.5 8 27.5 12 28.5 16C29 18 29.5 20 28 21C24 21.5 22 26 18 30C14 25.5 8 26 4.5 24C3 20 4.5 16 3.5 13C1.5 10 2 7 5 4.5Z', c['grey'], c['ink'], 1.8)


def legend(c):
    return rect(3, 3, 26, 26, 'none', c['ink'], 2.4) + path('M8 10H24M8 16H24M8 22H24', stroke=c['ink'], w=2)


# ---- Allgemeine Aktionen -----------------------------------------------------
def page(c, x=4, w=22):
    return (grad('pg', [(0, '#ffffff'), (1, '#dfe3ea')], 0, 0, 1, 1)
            + path(f'M{x} 2H{x + w - 6}L{x + w} 8V30H{x}Z', 'url(#pg)', '#8d95a3', 1.3)
            + path(f'M{x + w - 6} 2V8H{x + w}Z', '#c9cfd9', '#8d95a3', 1))


def pencil(tip, body, dark):
    return (path('M4 28L6 20.5L11.5 26Z', tip) + path('M6 20.5L21.5 5L27 10.5L11.5 26Z', body)
            + path('M8.6 23.2L24.2 7.7', stroke=dark, w=1.1) + path('M21.5 5L23.6 2.9A2 2 0 0 1 26.4 2.9L29.1 5.6A2 2 0 0 1 29.1 8.4L27 10.5Z', '#d8404a')
            + path('M4 28L4.8 25L7 27.2Z', '#333333'))


def edit_green(c):
    return pencil('#f1dcae', '#35c435', '#1f8f1f')


def edit_page(c):
    return page(c, 2, 21) + group('translate(9 8) scale(.76)', pencil('#f1dcae', '#f5b52a', '#c98510'))


def filenew(c):
    b = page(c, 4, 22)
    pts = []
    for k in range(16):
        r = 8 if k % 2 == 0 else 4.6
        a = k * math.pi / 8
        pts.append(f'{23 + r * math.sin(a):.2f} {23 - r * math.cos(a):.2f}')
    return b + path('M' + 'L'.join(pts) + 'Z', '#f39a1e', '#c96f06', .8) + circle(23, 23, 2.4, '#ffe9b0')


def fileopen(c):
    return (grad('fo', [(0, '#7db4f5'), (1, '#1f5fd0')], 0, 0, 0, 1)
            + path('M2 8H10L12.5 5H20V26H2Z', '#1c4fae') + rect(14, 3, 15, 15, '#d6e8fd', '#6f9fdc', 1.2)
            + path('M2 27L5 12H30L27 27Z', 'url(#fo)', '#1a4aa5', 1))


def save(c):
    s = '#cfd8e2' if c is DARK else '#132c42'
    return (path('M3 3H27L30 6V29H3Z', '#34648a', s, 1.4) + rect(8, 3.5, 17, 11, '#f7f9fb')
            + path('M10.5 7H22.5M10.5 10.8H22.5', stroke='#9aa7b3', w=1.3) + rect(9.5, 19, 14, 10, '#dfe6ec') + rect(11.5, 21, 4.5, 7, '#132c42'))


def export(c):
    return page(c, 3, 20) + path('M11 15.5H20V10.5L30.5 18.5L20 26.5V21.5H11Z', '#b3151b', '#ffffff', 1)


def snapshot(c):
    return (group('rotate(12 20 9)', rect(9, 2, 20, 14, '#ffffff', '#8d95a3', 1) + grad('ph', [(0, '#4e7fd6'), (1, '#bcd6f7')], 0, 0, 1, 1) + rect(11, 4, 16, 10, 'url(#ph)'))
            + grad('ca', [(0, '#f2f3f5'), (1, '#adb2bb')], 0, 0, 0, 1) + rect(6, 11, 7, 5, '#b9bec7', '#70757e', 1, 1)
            + rect(2, 14, 20, 15, 'url(#ca)', '#70757e', 1.2, 2) + circle(12, 21.5, 5, '#e8eaee', '#70757e', 1.2) + circle(12, 21.5, 2.8, '#3f66b8'))


def chart(c):
    return (rect(16, 1.5, 4, 14, c['soft'], c['ink'], 1) + rect(21.5, 9, 4, 9, c['edge'], c['ink'], 1) + rect(27, 5.5, 4, 12.5, c['grey'], c['ink'], 1)
            + circle(12, 20, 10.6, c['grey'], c['ink'], 1.5) + path('M12 20L3 25.6A10.6 10.6 0 0 1 14.8 9.8Z', '#5a5a5a', c['ink'], 1.3)
            + path('M12 20L14.8 9.8A10.6 10.6 0 0 1 22.6 20Z', c['soft'], c['ink'], 1.3))


def blue(c):
    return ('#6fa8ff', '#a9ccff') if c is DARK else ('#1f4fc4', '#5aa0f2')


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


def wrench(c):
    return (grad('wr', [(0, '#d5d7da'), (1, '#80848a')], 0, 0, 1, 1)
            + path('M21 2.5A8 8 0 0 0 13.4 13.2L3.4 23.8A3.4 3.4 0 0 0 8.4 28.6L18.8 18.4A8 8 0 0 0 29.4 10.6L24.6 14L19.8 12.4L18.4 7.6Z', 'url(#wr)', '#5b5f65', 1.2))


def format_icon(c):
    return (grad('fm', [(0, '#2b5079'), (.5, '#6f97bf'), (1, '#24466c')], 0, 0, 1, 1) + rect(.5, .5, 31, 31, 'url(#fm)', r=4)
            + text(16, 20.5, 13, '#,##', '#ffffff', 'bold'))


def welcome(c):
    return (rect(1.5, 4, 29, 24, '#ffffff', c['ink'], 2) + rect(3, 5.5, 26, 6, '#cf1f2a') + rect(3, 11.5, 9, 15, '#3f5f9e')
            + path('M15 16H16.5M19 16H26M15 21.5H16.5M19 21.5H26', stroke='#444444', w=1.8))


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


def background(c):
    f = c['wm']
    return (group('translate(16 6) scale(.235)', ilr(f, 28, 30)) + text(150, 238, 22, 'TU Dresden', f)
            + text(150, 264, 16, 'Lehrstuhl für Luftfahrzeugtechnik', f) + text(150, 289, 16, 'http://tu-dresden.de/mw/ilr/lft', f))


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


def view_options(c):
    return (f'<text x="16" y="23.5" font-family="Arial, Helvetica, sans-serif" font-size="22" font-weight="bold" text-anchor="middle" '
            f'fill="#1494e4" stroke="{c["ink"]}" stroke-width="1">3D</text>')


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
    return button(group('translate(17 26) scale(1.5)', material(c)) + arrow(70, 50, 86, 50, c['edge'], 3, 9)
                  + group('translate(92 28) scale(1.35)', wrench(c)), 150, 100, c)


def with_mark(motif, mark):
    return lambda c: group('translate(0 3) scale(.9)', motif(c)) + mark(c)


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

# Datei ohne Endung, Motiv, Breite [, Höhe, Raster]
FILES = []


def add(motif, *files, size=16, height=None, box=(32, 32)):
    for f in files:
        FILES.append((f, motif, size, height or size, box))


def both(motif, *files):
    add(motif, *files)
    add(motif, *(f + '24' for f in files), size=24)


both(carpetplot, 'CarpetPlots/src/de/elamx/carpetplots/resources/carpetplot')
both(cutout, P + '_Cutout_UI/src/de/elamx/clt/cutoutui/resources/cutout')
both(lastply, P + '_LastPlyFailure_UI/src/de/elamx/clt/calculation/lastplyfailureui/resources/LastPlyFailureAnalysis')
both(optimization, P + '_Optimization_UI/src/de/elamx/clt/optimizationui/resources/optimization')
both(buckling, PLATE + 'buckling')
both(deformation, PLATE + 'deformation')
both(vibration, PLATE + 'vibration')
both(pressurevessel, P + '_PressureVessel_UI/src/de/elamx/clt/pressurevesselui/resources/pressurevessel')
both(springin, P + '_Spring-In_UI/src/de/elamx/clt/springinui/resources/springin')
both(calculator, CALC + 'kcalc')
both(polarchart, CALC + 'polarchart')
both(puck, FAIL + 'puck')
both(fileopen, FAIL + 'fileopen', FILE + 'fileopen', MAT + 'resources/fileopen')
both(filenew, FILE + 'filenew')
both(save, FILE + 'save')
both(edit_page, VIEW + 'edit', MICRO + 'edit')
both(with_mark(laminate, plus), ACT + 'addlaminate', EDIT + 'addlaminate')
both(with_mark(laminate, minus), ACT + 'deletelaminate')
both(with_mark(material, plus), ACT + 'addmaterial')
both(with_mark(material, minus), ACT + 'deletematerial')
both(export, ACT + 'export')
both(snapshot, ACT + 'snapshot')
both(with_mark(fibre, plus), MICRO + 'addfibre')
both(with_mark(fibre, minus), MICRO + 'deletefibre')
both(with_mark(matrix, plus), MICRO + 'addmatrix')
both(with_mark(matrix, minus), MICRO + 'deletematrix')
both(with_mark(mmmaterial, plus), MICRO + 'addmicromechanicmaterial')
both(mmmaterial, MICRO + 'micromechanics')

add(failurebody, 'LaminateFailureBody/src/de/elamx/laminatfailurebody/resources/laminatversagenskoerper')
add(failurebody, FAIL + 'laminatversagenskoerper24', 'LaminateFailureBody/src/de/elamx/laminatfailurebody/resources/laminatversagenskoerper24', size=24)
add(pointload, P + '_3DView/src/de/elamx/clt/view3d/resources/force', PLATE + 'force', size=24)
add(legend, PLATE + 'legend24', size=24)
add(edit_green, PLATE + 'edit')
add(logo, CALC + 'ilr_icon16', FILE + 'ilr_icon16', EDIT + 'ilr_icon16', VIEW + 'eLamX-File-Logo')
add(laminate, VIEW + 'laminate', EDIT + 'laminate')
add(laminates, VIEW + 'laminates')
add(layer, EDIT + 'layer')
add(material, VIEW + 'material')
add(material, MAT + 'resources/material32', size=32)
add(materials, VIEW + 'materials')
add(bottom, EDIT + 'bottom')
add(loop, EDIT + 'loop')
add(rotate, EDIT + 'rotate_16')
add(wrench, MAT + 'configure')
add(fibre, MICRO + 'fibre')
add(fibres, MICRO + 'fibres')
add(matrix, MICRO + 'matrix')
add(matrices, MICRO + 'matrices')
add(mmmaterial, MICRO + 'mmmaterial')
add(welcome, START + 'welcome')
add(chart, 'JFreeChart/src/org/jfree/resources/chart_icon32', size=32)
add(format_icon, 'Core/src/de/elamx/core/globalproperties/icon32x32', size=32)
add(background, 'Core/src/de/elamx/core/resources/bg_logo', size=300, box=(300, 300))

for name in ('x-y', 'x-z', 'y-z'):
    add(plane(name.replace('-', '')), V3D + name, size=24)
add(diagonal, V3D + 'diag', size=24)
add(fit, V3D + 'fit', size=24)
add(net, V3D + 'net', size=24)
add(view_options, V3D + '3dproperties32', size=32)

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
add(step(with_mark(material, plus)), START + 'NewMaterial', size=100, height=80, box=(100, 80))
add(step(with_mark(laminate, plus)), START + 'NewLaminate', size=100, height=80, box=(100, 80))
add(step_import, START + 'ImportMaterial', size=150, height=100, box=(150, 100))


def main():
    os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
    count = 0
    for name, motif, w, h, box in FILES:
        if not (os.path.exists(name + '.png') or os.path.exists(name + '.gif')):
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
