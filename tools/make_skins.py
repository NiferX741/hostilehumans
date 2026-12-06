"""Original 64x64 fallback skins. Not copies of any player's skin."""
import os
import struct
import zlib

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "hostilehumans", "textures", "entity", "skin")


def write_png(path, pixels):
    height = len(pixels)
    width = len(pixels[0])
    raw = bytearray()
    for row in pixels:
        raw.append(0)
        for r, g, b, a in row:
            raw.extend((r, g, b, a))
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    with open(path, "wb") as handle:
        handle.write(png)


def blank():
    return [[(0, 0, 0, 0) for _ in range(64)] for _ in range(64)]


def shade(color, factor):
    r, g, b = color[:3]
    return (max(0, min(255, int(r * factor))), max(0, min(255, int(g * factor))), max(0, min(255, int(b * factor))), 255)


def rect(img, x, y, w, h, color):
    if len(color) == 3:
        color = (color[0], color[1], color[2], 255)
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            img[yy][xx] = color


def px(img, x, y, color):
    if len(color) == 3:
        color = (color[0], color[1], color[2], 255)
    img[y][x] = color


def limb(img, origin_x, origin_y, color, boot=None, hand=None):
    top = shade(color, 1.05)
    side = shade(color, 0.78)
    back = shade(color, 0.88)
    rect(img, origin_x + 4, origin_y, 4, 4, top)
    rect(img, origin_x + 8, origin_y, 4, 4, shade(color, 0.7))
    rect(img, origin_x, origin_y + 4, 4, 12, side)
    rect(img, origin_x + 4, origin_y + 4, 4, 12, color if len(color) == 4 else (color[0], color[1], color[2], 255))
    rect(img, origin_x + 8, origin_y + 4, 4, 12, side)
    rect(img, origin_x + 12, origin_y + 4, 4, 12, back)
    if hand is not None:
        for dx in (0, 4, 8, 12):
            rect(img, origin_x + dx, origin_y + 12, 4, 4, hand)
    if boot is not None:
        for dx in (0, 4, 8, 12):
            rect(img, origin_x + dx, origin_y + 12, 4, 4, boot)


def opaque(color):
    return (color[0], color[1], color[2], 255)


def build(skin, hair, shirt, pants, boots, eyes, accent, style):
    img = blank()
    skin = opaque(skin)
    hair = opaque(hair)
    shirt = opaque(shirt)
    pants = opaque(pants)
    boots = opaque(boots)
    eyes = opaque(eyes)
    accent = opaque(accent)
    mouth = shade(skin, 0.72)
    # Head base.
    rect(img, 8, 0, 8, 8, skin)
    rect(img, 16, 0, 8, 8, shade(skin, 0.8))
    rect(img, 0, 8, 8, 8, skin)
    rect(img, 8, 8, 8, 8, skin)
    rect(img, 16, 8, 8, 8, skin)
    rect(img, 24, 8, 8, 8, shade(skin, 0.9))
    bangs = 0 if style == 3 else (5 if style == 1 else 3)
    if bangs:
        rect(img, 8, 8, 8, bangs, hair)
        rect(img, 0, 8, 8, bangs, hair)
        rect(img, 16, 8, 8, bangs, hair)
        rect(img, 24, 8, 8, 8, hair)
        rect(img, 8, 0, 8, 8, hair)
    if style == 2:
        rect(img, 8, 8, 3, 6, hair)
    px(img, 10, 12, eyes)
    px(img, 11, 12, (250, 250, 250, 255))
    px(img, 13, 12, (250, 250, 250, 255))
    px(img, 14, 12, eyes)
    px(img, 11, 14, mouth)
    px(img, 12, 14, mouth)
    # Hat / hair volume. The face stays on the base layer.
    if style == 3:
        wool = accent
        rect(img, 40, 0, 8, 8, wool)
        rect(img, 32, 8, 8, 4, wool)
        rect(img, 40, 8, 8, 3, wool)
        rect(img, 48, 8, 8, 4, wool)
        rect(img, 56, 8, 8, 5, wool)
    elif bangs:
        rect(img, 40, 0, 8, 8, hair)
        rect(img, 32, 8, 8, min(8, bangs + 1), hair)
        rect(img, 40, 8, 8, bangs, hair)
        rect(img, 48, 8, 8, min(8, bangs + 1), hair)
        rect(img, 56, 8, 8, 8, hair)
    # Body.
    body_side = shade(shirt, 0.78)
    rect(img, 20, 16, 8, 4, shade(shirt, 1.05))
    rect(img, 28, 16, 8, 4, shade(shirt, 0.7))
    rect(img, 16, 20, 4, 12, body_side)
    rect(img, 20, 20, 8, 12, shirt)
    rect(img, 28, 20, 4, 12, body_side)
    rect(img, 32, 20, 8, 12, shade(shirt, 0.88))
    rect(img, 20, 20, 8, 2, accent)
    # Arms and legs. Right arm/leg use the upper texture, left uses the 64x64 area.
    sleeve = opaque(shade(shirt, 1.0)[:3])
    hand = skin
    limb(img, 40, 16, sleeve[:3], hand=hand)
    limb(img, 32, 48, sleeve[:3], hand=hand)
    limb(img, 0, 16, pants[:3], boot=boots)
    limb(img, 16, 48, pants[:3], boot=boots)
    return img


SKINS = [
    ((234, 192, 158), (62, 39, 24), (46, 92, 168), (36, 44, 82), (28, 28, 28), (55, 95, 160), (190, 48, 48), 0),
    ((198, 140, 98), (20, 16, 14), (150, 46, 46), (48, 48, 52), (22, 22, 22), (40, 28, 18), (230, 210, 170), 1),
    ((255, 220, 186), (212, 176, 78), (240, 240, 236), (64, 96, 150), (70, 48, 32), (70, 130, 70), (40, 40, 40), 0),
    ((168, 112, 78), (90, 28, 20), (36, 36, 40), (90, 70, 48), (18, 18, 18), (30, 30, 30), (20, 20, 20), 2),
    ((242, 205, 176), (150, 86, 48), (92, 160, 96), (210, 196, 160), (96, 64, 40), (120, 78, 40), (240, 220, 80), 1),
    ((120, 78, 52), (16, 12, 10), (180, 100, 48), (48, 36, 28), (24, 20, 18), (20, 16, 12), (80, 40, 24), 0),
    ((255, 214, 180), (230, 230, 230), (120, 48, 140), (40, 40, 70), (30, 30, 40), (90, 140, 190), (200, 160, 220), 3),
    ((214, 164, 122), (40, 70, 120), (30, 70, 120), (20, 30, 50), (10, 10, 16), (40, 80, 140), (180, 40, 40), 3),
    ((236, 186, 150), (110, 20, 24), (20, 20, 22), (30, 30, 34), (12, 12, 12), (20, 20, 20), (160, 28, 28), 1),
    ((250, 224, 196), (24, 18, 14), (186, 156, 108), (96, 72, 48), (60, 42, 28), (90, 60, 30), (120, 80, 40), 0),
    ((186, 124, 88), (70, 46, 28), (64, 110, 110), (40, 56, 56), (24, 28, 28), (30, 70, 60), (220, 180, 80), 2),
    ((255, 206, 170), (80, 50, 30), (168, 48, 88), (50, 40, 70), (36, 28, 28), (50, 90, 150), (240, 200, 210), 1),
]


def main():
    os.makedirs(OUT, exist_ok=True)
    for index, spec in enumerate(SKINS):
        write_png(os.path.join(OUT, "skin_%d.png" % index), build(*spec))
    print("wrote %d skins" % len(SKINS))


if __name__ == "__main__":
    main()
