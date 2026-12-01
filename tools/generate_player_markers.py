"""Draws the player marker textures into src/client/resources/assets/rtmap/textures/marker/.

Run from anywhere with Python 3, no packages needed:  python tools/generate_player_markers.py

Each marker is two 64 x 64 textures drawn on top of each other: "<name>_base" (white edge and soft dark ring, drawn
as it is) and "<name>_tint" (white, coloured by the mod with the player's chosen colour). All markers point up.

The three arrow shapes are third-party icons; their sources and licences are listed in THIRD_PARTY_NOTICES.md.
"""
import math
import os
import re
import struct
import zlib

SIZE = 64
SAMPLES = 4
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "client", "resources", "assets", "rtmap",
                   "textures", "marker")

# Path data exactly as in the original 24 x 24 SVG files.
MATERIAL = [(12, 2), (4.5, 20.29), (5.21, 21), (12, 18), (18.79, 21), (19.5, 20.29)]  # M12 2L4.5 20.29l.71.71L12 18l6.79 3 .71-.71z
LUCIDE = [(12, 2), (19, 21), (12, 17), (5, 21)]  # polygon points="12 2 19 21 12 17 5 21"
TABLER = ("M11.092 2.581a1 1 0 0 1 1.754 -.116l.062 .116l8.005 17.365c.198 .566 .05 1.196 -.378 1.615a1.53 1.53 0 0 1 "
          "-1.459 .393l-7.077 -2.398l-6.899 2.338a1.535 1.535 0 0 1 -1.52 -.231l-.112 -.1c-.398 -.386 -.556 -.954 -.393 "
          "-1.556l.047 -.15l7.97 -17.276z")


def flatten_path(d):
    """Turns an SVG path made of M, L/l, c, a and z into a polygon."""
    tokens = re.findall(r"[MmLlCcAaZz]|-?(?:\d+\.\d+|\.\d+|\d+)", d)
    points, i, command, current = [], 0, None, (0.0, 0.0)

    def number():
        nonlocal i
        value = float(tokens[i])
        i += 1
        return value

    while i < len(tokens):
        if tokens[i].isalpha():
            command = tokens[i]
            i += 1
            if command in "Zz":
                continue
        ox, oy = current if command.islower() else (0.0, 0.0)
        if command in "MmLl":
            current = (ox + number(), oy + number())
            points.append(current)
            if command in "Mm":
                command = "l" if command == "m" else "L"
        elif command in "Cc":
            p0 = current
            p1 = (ox + number(), oy + number())
            p2 = (ox + number(), oy + number())
            p3 = (ox + number(), oy + number())
            for k in range(1, 13):
                t = k / 12
                points.append(tuple((1 - t) ** 3 * a + 3 * (1 - t) ** 2 * t * b + 3 * (1 - t) * t * t * c + t ** 3 * e
                                    for a, b, c, e in zip(p0, p1, p2, p3)))
            current = p3
        elif command in "Aa":
            rx, ry, angle, large, sweep = number(), number(), math.radians(number()), int(number()), int(number())
            end = (ox + number(), oy + number())
            points.extend(arc(current, end, rx, ry, angle, large, sweep))
            current = end
    return points


def arc(start, end, rx, ry, phi, large, sweep):
    """Points along an SVG elliptical arc (the endpoint-to-centre conversion from the SVG specification)."""
    (x1, y1), (x2, y2) = start, end
    c, s = math.cos(phi), math.sin(phi)
    xp = c * (x1 - x2) / 2 + s * (y1 - y2) / 2
    yp = -s * (x1 - x2) / 2 + c * (y1 - y2) / 2
    rx, ry = abs(rx), abs(ry)
    scale = xp * xp / (rx * rx) + yp * yp / (ry * ry)
    if scale > 1:
        rx, ry = rx * math.sqrt(scale), ry * math.sqrt(scale)
    top = rx * rx * ry * ry - rx * rx * yp * yp - ry * ry * xp * xp
    k = math.sqrt(max(0, top) / (rx * rx * yp * yp + ry * ry * xp * xp))
    if large == sweep:
        k = -k
    cxp, cyp = k * rx * yp / ry, -k * ry * xp / rx
    cx = c * cxp - s * cyp + (x1 + x2) / 2
    cy = s * cxp + c * cyp + (y1 + y2) / 2
    a1 = math.atan2((yp - cyp) / ry, (xp - cxp) / rx)
    delta = math.atan2((-yp - cyp) / ry, (-xp - cxp) / rx) - a1
    if sweep and delta < 0:
        delta += 2 * math.pi
    if not sweep and delta > 0:
        delta -= 2 * math.pi
    result = []
    for i in range(1, 9):
        a = a1 + delta * i / 8
        result.append((c * rx * math.cos(a) - s * ry * math.sin(a) + cx, s * rx * math.cos(a) + c * ry * math.sin(a) + cy))
    return result


def inside(polygon, x, y):
    hit = False
    for (x1, y1), (x2, y2) in zip(polygon, polygon[1:] + polygon[:1]):
        if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
            hit = not hit
    return hit


def distance(polygon, x, y):
    best = 1e9
    for (x1, y1), (x2, y2) in zip(polygon, polygon[1:] + polygon[:1]):
        dx, dy = x2 - x1, y2 - y1
        length = dx * dx + dy * dy
        t = 0 if length == 0 else max(0.0, min(1.0, ((x - x1) * dx + (y - y1) * dy) / length))
        best = min(best, math.hypot(x - x1 - t * dx, y - y1 - t * dy))
    return best


# Each layer is a function (x, y) -> (red, green, blue, alpha 0..1) in icon units.
CLEAR = (255, 255, 255, 0.0)
WHITE = (255, 255, 255, 1.0)
RING = (0, 0, 0, 0.6)


def filled(polygon):
    def base(x, y):
        if inside(polygon, x, y):
            return WHITE
        d = distance(polygon, x, y)
        return WHITE if d <= 1.5 else RING if d <= 2.4 else CLEAR

    def tint(x, y):
        return WHITE if inside(polygon, x, y) else CLEAR

    return base, tint


def stroked(polygon):
    def base(x, y):
        d = distance(polygon, x, y)
        return WHITE if d <= 2.0 else RING if d <= 2.8 else CLEAR

    def tint(x, y):
        return WHITE if distance(polygon, x, y) <= 1.0 else CLEAR

    return base, tint


def dot_and_cone():
    """A dot in a white ring with a fading cone in the facing direction; (0, 0) is the middle of the dot."""
    def base(x, y):
        r = math.hypot(x, y)
        return WHITE if r <= 6.2 else RING if r <= 7.2 else CLEAR

    def tint(x, y):
        r = math.hypot(x, y)
        if r <= 4.3:
            return WHITE
        if 7.2 < r <= 15.5 and y < 0 and abs(x) <= -y * math.tan(math.radians(36)):
            return (255, 255, 255, max(0.0, 0.95 * (1 - r / 19.0)))
        return CLEAR

    return base, tint


def render(layer, centre, span):
    """Samples a layer over a square of `span` icon units around `centre`."""
    rows = []
    for py in range(SIZE):
        row = bytearray([0])
        for px in range(SIZE):
            colour, alpha = [0.0, 0.0, 0.0], 0.0
            for sy in range(SAMPLES):
                for sx in range(SAMPLES):
                    x = centre[0] - span / 2 + (px + (sx + 0.5) / SAMPLES) * span / SIZE
                    y = centre[1] - span / 2 + (py + (sy + 0.5) / SAMPLES) * span / SIZE
                    r, g, b, a = layer(x, y)
                    colour = [colour[0] + r * a, colour[1] + g * a, colour[2] + b * a]
                    alpha += a
            if alpha > 0:
                row += bytes(round(c / alpha) for c in colour)
            else:
                row += b"\xff\xff\xff"
            row.append(round(255 * alpha / (SAMPLES * SAMPLES)))
        rows.append(bytes(row))
    return b"".join(rows)


def write_png(path, data):
    def chunk(tag, body):
        return struct.pack(">I", len(body)) + tag + body + struct.pack(">I", zlib.crc32(tag + body) & 0xFFFFFFFF)

    with open(path, "wb") as file:
        file.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", SIZE, SIZE, 8, 6, 0, 0, 0))
                   + chunk(b"IDAT", zlib.compress(data, 9)) + chunk(b"IEND", b""))


# name -> (layers, centre of the texture in icon units, width of the texture in icon units).
# PlayerMarker.java sizes each marker on screen from the same span.
MARKERS = {
    "solid": (filled(MATERIAL), (12, 12), 26),
    "rounded": (filled(flatten_path(TABLER)), (12, 12), 26),
    "outline": (stroked(LUCIDE), (12, 12), 26),
    "dot": (dot_and_cone(), (0, 0), 32),
}

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for name, ((base, tint), centre, span) in MARKERS.items():
        for suffix, layer in (("base", base), ("tint", tint)):
            path = os.path.join(OUT, f"{name}_{suffix}.png")
            write_png(path, render(layer, centre, span))
            # Smooth scaling: the textures are drawn much smaller than 64 pixels and at any angle.
            with open(path + ".mcmeta", "w", encoding="ascii", newline="\n") as meta:
                meta.write('{\n\t"texture": {\n\t\t"blur": true,\n\t\t"clamp": true\n\t}\n}\n')
    print("wrote", len(MARKERS) * 2, "textures to", os.path.normpath(OUT))
