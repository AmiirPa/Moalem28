#!/usr/bin/env python3
"""WCAG contrast check of the v2.3.2 theme (mirrors ui/theme/Theme.kt tinted() + Colorful.kt harmony).
Compose lerp() works in Oklab; it is approximated here with standard Oklab (D65). fixContrast uses a plain
sRGB mix in Kotlin (mixSrgb) and is mirrored exactly. Run: python3 tools/contrast_check.py"""
import colorsys, math, json, sys

def hexc(h): return ((h >> 16 & 255) / 255, (h >> 8 & 255) / 255, (h & 255) / 255)
def lin(c): return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4
def ung(c): return 12.92 * c if c <= 0.0031308 else 1.055 * c ** (1 / 2.4) - 0.055
def lum(c): r, g, b = map(lin, c); return 0.2126 * r + 0.7152 * g + 0.0722 * b
def contrast(a, b):
    la, lb = lum(a), lum(b); return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
def clamp(x): return min(1.0, max(0.0, x))

def to_oklab(c):
    r, g, b = map(lin, c)
    l = 0.4122214708*r + 0.5363325363*g + 0.0514459929*b
    m = 0.2119034982*r + 0.6806995451*g + 0.1073969566*b
    s = 0.0883024619*r + 0.2817188376*g + 0.6299787005*b
    l, m, s = [math.copysign(abs(x) ** (1/3), x) for x in (l, m, s)]
    return (0.2104542553*l + 0.7936177850*m - 0.0040720468*s,
            1.9779984951*l - 2.4285922050*m + 0.4505937099*s,
            0.0259040371*l + 0.7827717662*m - 0.8086757660*s)
def from_oklab(L, a, b):
    l = (L + 0.3963377774*a + 0.2158037573*b) ** 3
    m = (L - 0.1055613458*a - 0.0638541728*b) ** 3
    s = (L - 0.0894841775*a - 1.2914855480*b) ** 3
    r = 4.0767416621*l - 3.3077115913*m + 0.2309699292*s
    g = -1.2684380046*l + 2.6097574011*m - 0.3413193965*s
    bb = -0.0041960863*l - 0.7034186147*m + 1.7076147010*s
    return tuple(clamp(ung(clamp(x))) for x in (r, g, bb))
def lerp(a, b, t):  # Compose Color lerp (Oklab)
    A, B = to_oklab(a), to_oklab(b)
    return from_oklab(*[x + (y - x) * t for x, y in zip(A, B)])
def mix_srgb(a, b, t): return tuple(x + (y - x) * t for x, y in zip(a, b))

WHITE, BLACK, INK = (1, 1, 1), (0, 0, 0), hexc(0x141414)
def readable_on(bg): return INK if contrast(bg, INK) >= contrast(bg, WHITE) else WHITE
def fix(c, bg, mn=4.5):
    if contrast(c, bg) >= mn: return c
    tgt = WHITE if lum(bg) < 0.5 else BLACK
    t, out = 0.0, c
    while contrast(out, bg) < mn and t < 1:
        t = min(1.0, t + 0.03); out = mix_srgb(c, tgt, t)
    return out
def shift(c, deg, sat):
    h, s, v = colorsys.rgb_to_hsv(*c)
    h = ((h * 360 + deg) % 360) / 360
    return colorsys.hsv_to_rgb(h, clamp(s * sat), v)
HUE = [0, 16, -16, 28, -28, 8, -8, 0]; SAT = [1, .92, .92, .85, .85, .5, 1, .32]
def harmony(p, bg): return [fix(shift(p, HUE[i], SAT[i]), bg) for i in range(8)]
def container(c, dark, bg): return lerp(bg, c, 0.24 if dark else 0.14)
def on_container(c, dark, bg):
    cont = container(c, dark, bg)
    return fix(lerp(c, WHITE, .55) if dark else lerp(c, BLACK, .5), cont)

BASE = {
    False: dict(bg=0xFAFAF8, onbg=0x1B1C1B, onsv=0x63676A, err=0xB0412F, onerr=0xFFFFFF, sch=0xEFF0EE),
    True: dict(bg=0x121413, onbg=0xE4E6E4, onsv=0xA4AAA7, err=0xEFA594, onerr=0x3B0D05, sch=0x1F2221),
}
PALETTES = [("firooze", 0x00796B, 0x6FDCCB), ("lajvard", 0x2747C4, 0x9DB4FF), ("zomorrod", 0x1B8A3A, 0x8BE0A0),
            ("banafsh", 0x7B3FD0, 0xD0B0FF), ("golbahi", 0xC2185B, 0xFF9EC2), ("narenji", 0xC2410C, 0xFFB27A),
            ("kahroba", 0x8F5F00, 0xFFCF5C), ("anari", 0xB3261E, 0xFF9C93), ("nili", 0x3949AB, 0xA9B4FF),
            ("ghahve", 0x795548, 0xE0BBA8), ("zoghal", 0x37474F, 0xB0BEC5),
            ("custom-default", 0x00897B, None)]

def scheme(accent_in, dark):
    b = BASE[dark]; bg0 = hexc(b["bg"]); onbg = hexc(b["onbg"])
    bg = lerp(bg0, accent_in, 0.03 if dark else 0.018)
    card = lerp(bg0, accent_in, 0.08 if dark else 0.055)
    acc = fix(accent_in, card)
    mix = lambda t: lerp(bg0, acc, t)
    sec = fix(shift(acc, 0, .55), card); ter = fix(shift(acc, 14, .75), card)
    pc = mix(.26 if dark else .16); sc = lerp(bg0, sec, .22 if dark else .14); tc = lerp(bg0, ter, .22 if dark else .14)
    onc = lambda c, k: fix(lerp(c, WHITE, .6) if dark else lerp(c, BLACK, .55), k)
    return dict(bg=bg, onbg=onbg, onsv=hexc(b["onsv"]), primary=acc, onPrimary=readable_on(acc),
                pc=pc, onpc=onc(acc, pc), sec=sec, onSec=readable_on(sec), sc=sc, onsc=onc(sec, sc),
                ter=ter, onTer=readable_on(ter), tc=tc, ontc=onc(ter, tc),
                surfC=mix(.08 if dark else .055), surfCH=hexc(b["sch"]), err=hexc(b["err"]), onerr=hexc(b["onerr"]),
                outline=fix(lerp(bg, onbg, .38), bg, 3), outlineV=fix(lerp(bg, onbg, .18), bg, 1.6),
                harmony=harmony(acc, mix(.08 if dark else .055)), moved=contrast(accent_in, card) < 4.5)

PAIRS = [  # (label, fg, bg, minimum)
    ("onBackground/bg", "onbg", "bg", 4.5), ("onSurfaceVariant/bg", "onsv", "bg", 4.5),
    ("primary/bg", "primary", "bg", 4.5), ("onPrimary/primary", "onPrimary", "primary", 4.5),
    ("onPrimaryContainer/primaryContainer (table header)", "onpc", "pc", 4.5),
    ("secondary/bg", "sec", "bg", 4.5), ("onSecondaryContainer/secondaryContainer", "onsc", "sc", 4.5),
    ("tertiary/bg", "ter", "bg", 4.5), ("onTertiaryContainer/tertiaryContainer", "ontc", "tc", 4.5),
    ("onBackground/surfaceContainer (table body)", "onbg", "surfC", 4.5),
    ("onBackground/surfaceContainerHigh (zebra)", "onbg", "surfCH", 4.5),
    ("primary/surfaceContainer (cards)", "primary", "surfC", 4.5), ("secondary/surfaceContainer", "sec", "surfC", 4.5),
    ("tertiary/surfaceContainer", "ter", "surfC", 4.5),
    ("error/bg", "err", "bg", 4.5), ("outline/bg (non-text)", "outline", "bg", 3.0),
]
rows, worst = [], {}
for name, light, darkc in PALETTES:
    for dark in (False, True):
        acc = hexc(light) if not dark else (hexc(darkc) if darkc else lerp(hexc(light), WHITE, .45))
        s = scheme(acc, dark)
        r = {"palette": name, "mode": "dark" if dark else "light", "accent_moved_by_fixer": s["moved"]}
        for lab, f, b, mn in PAIRS:
            v = contrast(s[f], s[b]); r[lab] = round(v, 2); worst[lab] = min(worst.get(lab, 99), v)
        hv = [contrast(h, s["bg"]) for h in s["harmony"]]
        hs = [contrast(h, s["surfC"]) for h in s["harmony"]]
        oc = [contrast(on_container(h, dark, s["bg"]), container(h, dark, s["bg"])) for h in s["harmony"]]
        for lab, vals in (("harmony/bg min", hv), ("harmony/surfaceContainer min", hs), ("onContainerOf/containerOf min (pills, badges, headers)", oc)):
            r[lab] = round(min(vals), 2); worst[lab] = min(worst.get(lab, 99), min(vals))
        r["outlineVariant/bg"] = round(contrast(s["outlineV"], s["bg"]), 2)
        rows.append(r)

json.dump({"rows": rows, "worst": {k: round(v, 2) for k, v in worst.items()}}, open(sys.argv[1] if len(sys.argv) > 1 else "/dev/stdout", "w"), ensure_ascii=False, indent=1)
print("\nWORST ACROSS ALL PALETTES x light/dark:", file=sys.stderr)
for k, v in worst.items(): print(f"  {v:5.2f}  {k}", file=sys.stderr)
print("\nPer palette (light | dark): primary/bg, onPrimary/primary, header, harmony/bg, harmony/surfC, onContainer:", file=sys.stderr)
for i in range(0, len(rows), 2):
    a, b = rows[i], rows[i + 1]
    f = lambda r: f"{r['primary/bg']:5.2f} {r['onPrimary/primary']:5.2f} {r['onPrimaryContainer/primaryContainer (table header)']:5.2f} {r['harmony/bg min']:5.2f} {r['harmony/surfaceContainer min']:5.2f} {r['onContainerOf/containerOf min (pills, badges, headers)']:5.2f}" + (" *" if r['accent_moved_by_fixer'] else "")
    print(f"  {a['palette']:15s} {f(a)} | {f(b)}", file=sys.stderr)

# ---------------------------------------------------------------- SmallPhone layer (ui/smallphone/HTheme.kt, v2.4.3)
# Solid colours only (no blending), so the pairs are checked exactly as drawn.
H_HUES = [(0x1565C0, 0x7DBBFF), (0x2E7D32, 0x7DD87F), (0xC62828, 0xFF8A80), (0x6A1B9A, 0xD59CFF), (0x00695C, 0x4FD8C4),
          (0xBF360C, 0xFFAB80), (0xAD1457, 0xFF80B8), (0x283593, 0xA5AEFF), (0x8B4513, 0xFFC266), (0x00727F, 0x5CE1EE)]
H_MODES = {
    "light": dict(bg=0xFFFFFF, ink=0x111111, ink2=0x3A3A3A, line=0x6B6B6B, accent=0x00695C, ok=0x1B7A2B, bad=0xC62828,
                  mark=0xFFE433, onMark=0x111111, tip=0xB45F00, okText=0x1B7A2B, badText=0xC62828),
    "dark": dict(bg=0x000000, ink=0xFFFFFF, ink2=0xD6D6D6, line=0x9A9A9A, accent=0x00695C, ok=0x1B7A2B, bad=0xC62828,
                 mark=0xFFE433, onMark=0x111111, tip=0xFFB74D, okText=0x7DD87F, badText=0xFF8A80),
}
FOCUS_FRAME = 0x111111
print("\nSMALLPHONE LAYER (solid colours, exact):", file=sys.stderr)
h_fail = 0
for mode, m in H_MODES.items():
    bg = hexc(m["bg"]); W = WHITE
    checks = [("ink/bg", m["ink"], m["bg"], 4.5), ("ink2/bg (secondary text)", m["ink2"], m["bg"], 4.5),
              ("line/bg (borders, non-text)", m["line"], m["bg"], 3.0), ("white/accent (top bar, tabs)", 0xFFFFFF, m["accent"], 4.5),
              ("white/ok band", 0xFFFFFF, m["ok"], 4.5), ("white/bad band", 0xFFFFFF, m["bad"], 4.5),
              ("ok text/bg", m["okText"], m["bg"], 4.5), ("bad text/bg", m["badText"], m["bg"], 4.5),
              ("onMark/mark (highlight, focused text)", m["onMark"], m["mark"], 4.5), ("focus frame/mark", FOCUS_FRAME, m["mark"], 3.0),
              ("focus frame/bg", FOCUS_FRAME if mode == "light" else m["mark"], m["bg"], 3.0), ("tip/bg (نکته تستی)", m["tip"], m["bg"], 4.5)]
    for i, (band, dtext) in enumerate(H_HUES):
        checks.append((f"white/hue{i} band", 0xFFFFFF, band, 4.5))
        checks.append((f"hue{i} text/bg", band if mode == "light" else dtext, m["bg"], 4.5))
    for lab, f, b, mn in checks:
        v = contrast(hexc(f), hexc(b)); ok = v >= mn; h_fail += 0 if ok else 1
        print(f"  {mode:5s} {v:5.2f} {'OK ' if ok else 'LOW'} (≥{mn}) {lab}", file=sys.stderr)
print(f"  SmallPhone pairs below minimum: {h_fail}", file=sys.stderr)
if h_fail: sys.exit(1)
