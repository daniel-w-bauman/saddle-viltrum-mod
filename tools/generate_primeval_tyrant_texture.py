#!/usr/bin/env python3
"""Generate the Primeval Tyrant entity texture.

The tyrant's model is far too large to fit vanilla's 64x64 entity sheets, so its
skin is generated instead of hand-painted. This script owns the authoritative
cube table: it packs every cube's UV net into a single 256x256 sheet, paints a
countershaded theropod hide onto it, and prints the resulting texOffs values.

Those values are transcribed into PrimevalTyrantModel.createBodyLayer(). Run

    python3 tools/generate_primeval_tyrant_texture.py --check

to re-derive the packing and verify the Java model still agrees with it.

Usage:
    python3 tools/generate_primeval_tyrant_texture.py          # write the PNG
    python3 tools/generate_primeval_tyrant_texture.py --check  # verify only
"""

import argparse
import os
import re
import struct
import sys
import zlib

TEXTURE_SIZE = 256

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEXTURE_PATH = os.path.join(
    REPO_ROOT,
    "src/main/resources/assets/saddlefree_horses/textures/entity/primeval_tyrant.png",
)
MODEL_PATH = os.path.join(
    REPO_ROOT,
    "src/client/java/dev/daniel/saddlefreehorses/client/PrimevalTyrantModel.java",
)

# --- palette -----------------------------------------------------------------

DORSAL = (58, 74, 45)          # dark olive back
FLANK = (86, 106, 60)          # mid olive flank
VENTRAL = (176, 160, 112)      # pale sandy belly
STRIPE = (38, 50, 30)          # near-black banding
CREST = (122, 60, 42)          # rust red ridge and brows
CREST_DARK = (88, 41, 29)
BONE = (226, 219, 194)         # teeth and claws
BONE_DARK = (176, 168, 142)
GUM = (104, 44, 44)            # mouth interior
EYE = (232, 168, 42)           # amber sclera
PUPIL = (18, 16, 14)
HORN = (74, 62, 46)            # toe / finger skin

# --- cube table --------------------------------------------------------------
# (name, width, height, depth, style). Width/height/depth must match the
# addBox() dimensions in PrimevalTyrantModel exactly, or --check fails.

CUBES = [
    ("ribcage",         20, 21, 32, "hide_striped"),
    ("pelvis",          16, 19, 16, "hide_striped"),
    ("ridge",            4,  7, 42, "crest"),
    ("neck",            12, 13, 13, "hide_striped"),
    ("skull",           11, 11, 12, "head"),
    ("snout",            8,  8, 10, "snout"),
    ("brow",             2,  3,  7, "crest"),
    ("upper_teeth",      8,  2,  9, "teeth"),
    ("jaw",              9,  5, 12, "maw"),
    ("lower_teeth",      7,  2, 10, "teeth"),
    ("thigh",           12, 22, 17, "hide_striped"),
    ("shin",             8,  9, 12, "hide"),
    ("foot",            10,  3, 16, "foot"),
    ("toe",             10,  2,  4, "claw"),
    ("arm",              4, 11,  5, "hide"),
    ("hand",             4,  3,  5, "claw"),
    ("tail",            14, 17, 22, "hide_striped"),
    ("tail_ridge",       3,  4, 18, "crest"),
    ("tail_mid",        10, 12, 20, "hide_striped"),
    ("tail_mid_ridge",   3,  3, 16, "crest"),
    ("tail_tip",         7,  8, 18, "hide_striped"),
]


def net_size(w, h, d):
    """Size of a cube's unwrapped UV net, per ModelPart.Cube's layout."""
    return 2 * d + 2 * w, d + h


def pack():
    """Shelf-pack every cube net into the sheet. Returns {name: (u, v)}."""
    ordered = sorted(CUBES, key=lambda c: net_size(c[1], c[2], c[3])[1], reverse=True)
    offsets = {}
    shelf_y = 0
    shelf_x = 0
    shelf_h = 0
    for name, w, h, d, _style in ordered:
        nw, nh = net_size(w, h, d)
        if nw > TEXTURE_SIZE:
            raise SystemExit("cube %s is %dpx wide, wider than the sheet" % (name, nw))
        if shelf_x + nw > TEXTURE_SIZE:
            shelf_y += shelf_h
            shelf_x = 0
            shelf_h = 0
        if shelf_y + nh > TEXTURE_SIZE:
            raise SystemExit("ran out of texture space packing %s" % name)
        offsets[name] = (shelf_x, shelf_y)
        shelf_x += nw
        shelf_h = max(shelf_h, nh)
    return offsets


# --- painting ----------------------------------------------------------------


def noise(x, y, spread):
    """Stable per-texel jitter so the hide reads as scaly rather than flat."""
    n = (x * 73856093) ^ (y * 19349663)
    n = (n ^ (n >> 13)) & 0xFFFF
    return (n % (2 * spread + 1)) - spread


def lerp(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def shade(base, amount):
    return tuple(max(0, min(255, c + amount)) for c in base)


def hide_color(t, x, y):
    """Countershading: dark along the spine, pale under the belly."""
    if t < 0.5:
        base = lerp(DORSAL, FLANK, t / 0.5)
    else:
        base = lerp(FLANK, VENTRAL, (t - 0.5) / 0.5)
    return shade(base, noise(x, y, 7))


class Sheet:
    def __init__(self, size):
        self.size = size
        self.px = bytearray(size * size * 4)

    def put(self, x, y, rgb, alpha=255):
        if not (0 <= x < self.size and 0 <= y < self.size):
            raise SystemExit("painted outside the sheet at %d,%d" % (x, y))
        i = (y * self.size + x) * 4
        self.px[i] = rgb[0]
        self.px[i + 1] = rgb[1]
        self.px[i + 2] = rgb[2]
        self.px[i + 3] = alpha


# Face keys: "top"/"bottom" are the model's min-y / max-y faces (world up/down),
# "front"/"back" are -z / +z, "right"/"left" are -x / +x.

def face_rects(u, v, w, h, d):
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }


def vertical_t(face, fy, fh):
    """0.0 at the top of the creature, 1.0 underneath it."""
    if face == "top":
        return 0.0
    if face == "bottom":
        return 1.0
    return fy / max(1, fh - 1)


def paint_cube(sheet, name, w, h, d, style, u, v):
    for face, (rx, ry, rw, rh) in face_rects(u, v, w, h, d).items():
        for fy in range(rh):
            for fx in range(rw):
                x, y = rx + fx, ry + fy
                sheet.put(x, y, texel(style, face, fx, fy, rw, rh, x, y, w, h, d))


def texel(style, face, fx, fy, rw, rh, x, y, w, h, d):
    t = vertical_t(face, fy, rh)

    if style == "crest":
        base = CREST if t < 0.62 else CREST_DARK
        # Notched top edge reads as a row of plates rather than a slab.
        if face in ("left", "right") and (fx // 3) % 2 == 0 and fy < 2:
            base = CREST_DARK
        return shade(base, noise(x, y, 6))

    if style == "teeth":
        # Alternating columns separate the individual fangs.
        base = BONE if (fx % 3) != 2 else BONE_DARK
        if face in ("top", "bottom") and t < 0.5:
            base = GUM
        return shade(base, noise(x, y, 5))

    if style == "claw":
        if face == "front" or (face in ("top", "bottom") and fy < rh // 2):
            return shade(BONE if (fx // 3) % 2 == 0 else BONE_DARK, noise(x, y, 5))
        return shade(HORN, noise(x, y, 6))

    if style == "maw":
        # Roof of the mouth faces up, into the skull.
        if face == "top":
            return shade(GUM, noise(x, y, 6))
        return hide_color(t, x, y)

    base = hide_color(t, x, y)

    if style in ("hide_striped", "snout", "head") and face != "bottom":
        # Bands run across the back and down the flanks, fading before the belly.
        along = fx if face in ("top", "bottom") else fx
        if (along // 4) % 3 == 0 and t < 0.66:
            base = lerp(base, STRIPE, 0.55 - 0.45 * (t / 0.66))
            base = shade(base, noise(x, y, 5))

    if style == "foot":
        if face == "bottom":
            return shade(HORN, noise(x, y, 5))
        if face == "front":
            return shade(BONE if (fx // 3) % 2 == 0 else BONE_DARK, noise(x, y, 5))

    if style == "snout" and face == "top" and fy < 3 and abs(fx - rw // 2) in (2, 3):
        return shade(STRIPE, noise(x, y, 4))

    if style == "head" and face in ("left", "right"):
        # Eye sits high and toward the snout end of the skull.
        ex = 3 if face == "right" else rw - 6
        ey = 3
        if ex <= fx < ex + 4 and ey <= fy < ey + 3:
            inner = (fx == ex + 1 or fx == ex + 2) and fy == ey + 1
            return PUPIL if inner else EYE

    return base


# --- png ---------------------------------------------------------------------


def write_png(path, size, px):
    raw = bytearray()
    stride = size * 4
    for y in range(size):
        raw.append(0)
        raw.extend(px[y * stride:(y + 1) * stride])

    def chunk(tag, data):
        return (
            struct.pack(">I", len(data))
            + tag
            + data
            + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
        )

    blob = b"\x89PNG\r\n\x1a\n"
    blob += chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0))
    blob += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    blob += chunk(b"IEND", b"")

    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as fh:
        fh.write(blob)


# --- java cross-check --------------------------------------------------------

ADD_BOX = re.compile(
    r"texOffs\((\d+),\s*(\d+)\)\s*"
    r"//\s*(\w+)\s*"
    r"\.addBox\(\s*"
    r"(-?[\d.]+F),\s*(-?[\d.]+F),\s*(-?[\d.]+F),\s*"
    r"([\d.]+)F,\s*([\d.]+)F,\s*([\d.]+)F"
)


def check(offsets):
    """Verify every texOffs/addBox pair in the Java model matches the packing."""
    with open(MODEL_PATH) as fh:
        source = fh.read()

    table = {name: (w, h, d) for name, w, h, d, _ in CUBES}
    seen = set()
    problems = []

    for match in ADD_BOX.finditer(source):
        u, v, name = int(match.group(1)), int(match.group(2)), match.group(3)
        w, h, d = (float(match.group(i)) for i in (7, 8, 9))
        if name not in table:
            problems.append("java references unknown cube %r" % name)
            continue
        seen.add(name)
        want_u, want_v = offsets[name]
        if (u, v) != (want_u, want_v):
            problems.append(
                "%s: java texOffs(%d, %d) but packing says (%d, %d)"
                % (name, u, v, want_u, want_v)
            )
        if (w, h, d) != tuple(float(n) for n in table[name]):
            problems.append(
                "%s: java size %gx%gx%g but table says %dx%dx%d"
                % ((name, w, h, d) + table[name])
            )

    for name in sorted(set(table) - seen):
        problems.append("%s is packed into the sheet but unused by the java model" % name)

    return problems


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="verify the java model only")
    args = parser.parse_args()

    offsets = pack()

    if args.check:
        problems = check(offsets)
        for problem in problems:
            print("FAIL %s" % problem, file=sys.stderr)
        if problems:
            return 1
        print("ok: %d cubes, java model matches the packing" % len(CUBES))
        return 0

    sheet = Sheet(TEXTURE_SIZE)
    for name, w, h, d, style in CUBES:
        u, v = offsets[name]
        paint_cube(sheet, name, w, h, d, style, u, v)

    write_png(TEXTURE_PATH, TEXTURE_SIZE, sheet.px)
    print("wrote %s" % os.path.relpath(TEXTURE_PATH, REPO_ROOT))
    print()
    print("%-16s %-4s %-4s  %s" % ("cube", "u", "v", "addBox size (w,h,d)"))
    for name, w, h, d, _style in CUBES:
        u, v = offsets[name]
        print("%-16s %-4d %-4d  %d, %d, %d" % (name, u, v, w, h, d))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
