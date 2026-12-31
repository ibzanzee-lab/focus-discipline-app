"""Draws every FDX logo file from one set of shapes.

Run from the repository root:  python3 tools/brand.py
Needs fontTools (for the descriptor letters) and Montserrat, which is free under the
SIL Open Font License. The files it writes are committed, so the app build never runs this.
"""
import pathlib
import sys

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

BURGUNDY, CRIMSON, WARM_WHITE, CHARCOAL = "#850D22", "#E51D3B", "#FFF9F5", "#242124"
FONT = "/usr/share/fonts/truetype/google-fonts/ofl/montserrat/Montserrat[wght].ttf"

# The symbol: a forward chevron in two strokes, the lower one stepping ahead. 84 x 80.
UPPER = "M0,0H32L68,36H36Z"
STEP = "M52,44H84L48,80H16Z"

# The wordmark: straight stems and 45 degree cuts to match the symbol. 220 x 80.
F = "M0,0H56V18H20V31H50V49H20V80H0Z"
D = "M66,0H104L136,32V48L104,80H66ZM86,18V62H96L116,42V38L96,18Z"
X = "M146,0H170L183,22L196,0H220L196,40L220,80H196L183,58L170,80H146L170,40Z"
WORD = F + D + X


def descriptor_path(width=220.0, cap=12.0):
    """FOCUS & DISCIPLINE as outlines, spaced to be exactly as wide as the wordmark."""
    font = instantiateVariableFont(TTFont(FONT), {"wght": 600})
    glyphs, cmap = font.getGlyphSet(), font.getBestCmap()
    text = "FOCUS & DISCIPLINE"
    names = [cmap[ord(c)] for c in text]
    scale = cap / font["OS/2"].sCapHeight
    natural = sum(glyphs[n].width for n in names) * scale
    tracking = (width - natural) / (len(names) - 1)
    pen = SVGPathPen(glyphs, lambda v: f"{v:.2f}".rstrip("0").rstrip("."))
    x = 0.0
    for name in names:
        glyphs[name].draw(TransformPen(pen, (scale, 0, 0, -scale, x, cap)))
        x += glyphs[name].width * scale + tracking
    return pen.getCommands()


def svg(width, height, body, pad=0, background=None):
    w, h = width + 2 * pad, height + 2 * pad
    bg = f'<rect x="{-pad}" y="{-pad}" width="{w}" height="{h}" fill="{background}"/>' if background else ""
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{-pad} {-pad} {w} {h}" '
            f'width="{w * 4}" height="{h * 4}">{bg}{body}</svg>\n')


def path(d, fill, rule=""):
    extra = ' fill-rule="evenodd"' if rule else ""
    return f'<path d="{d}" fill="{fill}"{extra}/>'


def symbol(top):
    return path(UPPER, top) + path(STEP, CRIMSON)


def compact(top, ink):
    return symbol(top) + f'<g transform="translate(108,0)">{path(WORD, ink, True)}</g>'


def full(top, ink, descriptor):
    # The symbol spans the height of the wordmark and descriptor together.
    scale = 108 / 80
    left = 84 * scale + 26
    return (f'<g transform="scale({scale})">{symbol(top)}</g>'
            f'<g transform="translate({left},0)">{path(WORD, ink, True)}'
            f'<g transform="translate(0,96)">{path(descriptor, ink)}</g></g>'), left + 220


def vector(width, height, vw, vh, shapes, group=None):
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             '<!-- Written by tools/brand.py. -->',
             '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
             f'    android:width="{width}dp"', f'    android:height="{height}dp"',
             f'    android:viewportWidth="{vw}"', f'    android:viewportHeight="{vh}">']
    indent = "    "
    if group:
        scale, tx, ty = group
        lines.append(f'    <group android:scaleX="{scale}" android:scaleY="{scale}" '
                     f'android:translateX="{tx}" android:translateY="{ty}">')
        indent = "        "
    for d, colour in shapes:
        rule = ' android:fillType="evenOdd"' if d == WORD else ""
        lines.append(f'{indent}<path android:fillColor="{colour}"{rule} android:pathData="{d}" />')
    if group:
        lines.append("    </group>")
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


def main():
    root = pathlib.Path(__file__).resolve().parent.parent
    brand = root / "docs" / "brand"
    res = root / "app" / "src" / "main" / "res" / "drawable"
    descriptor = descriptor_path()

    for name, top, ink, bg in [("light", BURGUNDY, CHARCOAL, WARM_WHITE),
                               ("dark", WARM_WHITE, WARM_WHITE, "#1B1518")]:
        body, width = full(top, ink, descriptor)
        (brand / f"fdx-full-{name}.svg").write_text(svg(width, 108, body, 28, bg))
        (brand / f"fdx-compact-{name}.svg").write_text(svg(328, 80, compact(top, ink), 24, bg))
        (brand / f"fdx-symbol-{name}.svg").write_text(svg(84, 80, symbol(top), 16, bg))
    # Phones show the middle 72 x 72 of an adaptive icon, so the preview does the same.
    icon = (f'<rect x="18" y="18" width="72" height="72" rx="16" fill="{BURGUNDY}"/>'
            f'<g transform="translate(33,34) scale(0.5)">{symbol(WARM_WHITE)}</g>')
    (brand / "fdx-icon.svg").write_text(
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="18 18 72 72" width="432" height="432">'
        f'{icon}</svg>\n')

    # App drawables. Colours are set by the theme where the file is tinted.
    (res / "fdx_mark_upper.xml").write_text(vector(84, 80, 84, 80, [(UPPER, "#FF000000")]))
    (res / "fdx_mark_step.xml").write_text(vector(84, 80, 84, 80, [(STEP, "#FF000000")]))
    (res / "fdx_wordmark.xml").write_text(vector(220, 80, 220, 80, [(WORD, "#FF000000")]))
    (res / "fdx_descriptor.xml").write_text(vector(220, 12, 220, 12, [(descriptor, "#FF000000")]))
    (res / "ic_launcher_foreground.xml").write_text(vector(
        108, 108, 108, 108,
        [(UPPER, "@color/warm_white"), (STEP, "@color/crimson")], (0.5, 33, 34)))
    (res / "fdx_splash_mark.xml").write_text(vector(
        84, 80, 84, 80, [(UPPER, "@color/splash_mark"), (STEP, "@color/crimson")]))
    # Android 12 and later crops the splash icon to a circle, so it needs wide margins.
    (res / "fdx_splash_icon.xml").write_text(vector(
        288, 288, 288, 288,
        [(UPPER, "@color/splash_mark"), (STEP, "@color/crimson")], (1.4, 85.2, 88)))
    (res / "ic_notification.xml").write_text(vector(
        24, 24, 24, 24, [(UPPER, "#FFFFFFFF"), (STEP, "#FFFFFFFF")], (0.26, 1.08, 1.6)))
    print("Brand files written.")


if __name__ == "__main__":
    sys.exit(main())
