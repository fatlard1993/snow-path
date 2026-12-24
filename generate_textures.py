#!/usr/bin/env python3
"""Generate the snow path's textures and the mod menu icon.

The top is vanilla's dirt path in the cold greys of packed snow: each pixel keeps
its place between the path's darkest and lightest. The side is vanilla's snow with
that top's edge showing where the dirt path's side differs from plain dirt.

The icon is a path winding up through snow with an iron shovel laid across it, cut
from the same textures on a 32 pixel grid, four screen pixels to one, never smoothed.

Pure stdlib PNG reader and writer (zlib + struct) so it runs without Pillow.
Deterministic: re-running produces identical bytes. Source pixels are read
straight out of the vanilla Minecraft jar.

Usage: python3 generate_textures.py [path/to/minecraft.jar]
"""

import glob
import math
import os
import struct
import sys
import zipfile
import zlib

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = glob.glob(os.path.join(HERE, "src/main/resources/assets/*-justfatlard"))[0]

_JAR = None
def minecraft_version():
    """The version this mod targets, so the icon is cut from the same jar the
    mod is built against rather than whatever happens to be cached."""
    path = os.path.join(HERE, "gradle.properties")
    if not os.path.exists(path):
        return None
    for line in open(path):
        key, sep, value = line.partition("=")
        if sep and key.strip() == "minecraft_version":
            return value.strip()
    return None


def find_jar():
    """Loom caches the remapped Minecraft jars after a build; that is where the
    vanilla art comes from. Override with an argument or $MINECRAFT_JAR."""
    global _JAR
    if _JAR:
        return _JAR
    if len(sys.argv) > 1:
        _JAR = sys.argv[1]
        return _JAR
    if os.environ.get("MINECRAFT_JAR"):
        _JAR = os.environ["MINECRAFT_JAR"]
        return _JAR
    cache = os.path.expanduser("~/.gradle/caches/fabric-loom")
    names = ("minecraft-merged.jar", "minecraft-client.jar")
    found = []
    version = minecraft_version()
    if version:
        for name in names:
            found += glob.glob(os.path.join(cache, version, name))
    if not found:
        for name in names:
            found += glob.glob(os.path.join(cache, "*", name))
    if not found:
        sys.exit("no cached Minecraft jar found: build the mod once, "
                 "or pass a jar path as the first argument")
    _JAR = max(found, key=os.path.getmtime)
    return _JAR


def vanilla(name):
    """Read assets/minecraft/textures/<name> out of the vanilla jar."""
    with zipfile.ZipFile(find_jar()) as jar:
        return decode_png(jar.read("assets/minecraft/textures/" + name))


def decode_png(data):
    """Minimal PNG reader: no interlacing, every colour type and bit depth
    vanilla actually ships. Returns rows of RGBA tuples."""
    pos = 8
    idat = b""
    width = height = depth = ctype = None
    palette = trns = None
    while pos < len(data):
        (length,) = struct.unpack(">I", data[pos:pos + 4])
        tag = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if tag == b"IHDR":
            width, height, depth, ctype, _, _, interlace = struct.unpack(">IIBBBBB", body)
            assert interlace == 0, "interlaced PNG not supported"
        elif tag == b"PLTE":
            palette = body
        elif tag == b"tRNS":
            trns = body
        elif tag == b"IDAT":
            idat += body
        elif tag == b"IEND":
            break

    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    stride = (width * channels * depth + 7) // 8
    step = max(1, (channels * depth) // 8)
    raw = zlib.decompress(idat)
    out = bytearray(stride * height)
    prev = bytearray(stride)
    p = 0
    for y in range(height):
        filt = raw[p]
        p += 1
        line = bytearray(raw[p:p + stride])
        p += stride
        if filt == 1:
            for i in range(step, stride):
                line[i] = (line[i] + line[i - step]) & 0xFF
        elif filt == 2:
            for i in range(stride):
                line[i] = (line[i] + prev[i]) & 0xFF
        elif filt == 3:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                line[i] = (line[i] + ((a + prev[i]) >> 1)) & 0xFF
        elif filt == 4:
            for i in range(stride):
                a = line[i - step] if i >= step else 0
                b = prev[i]
                c = prev[i - step] if i >= step else 0
                pa, pb, pc = abs(b - c), abs(a - c), abs(a + b - 2 * c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                line[i] = (line[i] + pr) & 0xFF
        out[y * stride:(y + 1) * stride] = line
        prev = line

    pixels = []
    if depth < 8:
        per = 8 // depth
        mask = (1 << depth) - 1
        for y in range(height):
            base = y * stride
            row = []
            for x in range(width):
                i = x * channels
                value = (out[base + i // per] >> (8 - depth * (i % per + 1))) & mask
                if ctype == 3:
                    r, g, b = palette[value * 3:value * 3 + 3]
                    a = trns[value] if trns and value < len(trns) else 255
                    row.append((r, g, b, a))
                else:
                    v = value * 255 // mask
                    row.append((v, v, v, 255))
            pixels.append(row)
        return pixels

    for y in range(height):
        base = y * stride
        row = []
        for x in range(width):
            i = base + x * channels
            if ctype == 6:
                row.append(tuple(out[i:i + 4]))
            elif ctype == 2:
                row.append((out[i], out[i + 1], out[i + 2], 255))
            elif ctype == 4:
                row.append((out[i], out[i], out[i], out[i + 1]))
            elif ctype == 0:
                row.append((out[i], out[i], out[i], 255))
            else:
                r, g, b = palette[out[i] * 3:out[i] * 3 + 3]
                a = trns[out[i]] if trns and out[i] < len(trns) else 255
                row.append((r, g, b, a))
        pixels.append(row)
    return pixels


def write_png(path, pixels):
    """pixels: rows of RGBA tuples."""
    height = len(pixels)
    width = len(pixels[0])
    raw = b"".join(b"\x00" + b"".join(bytes(px) for px in row) for row in pixels)

    def chunk(tag, body):
        c = tag + body
        return struct.pack(">I", len(body)) + c + struct.pack(">I", zlib.crc32(c))

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr)
           + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)
    print("wrote %s (%dx%d)" % (path, width, height))


def luma(px):
    return px[0] * 299 + px[1] * 587 + px[2] * 114


# Packed snow at its darkest and lightest, both darker than snow itself: a path has to show beside it.
TRODDEN = (168, 188, 210)
WORN = (220, 233, 244)


def packed(px, low, high):
    at = (luma(px) - low) * 1000 // max(1, high - low)
    return tuple(d + (w - d) * at // 1000 for d, w in zip(TRODDEN, WORN)) + (255,)


def path_textures():
    path = vanilla("block/dirt_path_top.png")
    lumas = [luma(px) for row in path for px in row]
    low, high = min(lumas), max(lumas)
    top = [[packed(px, low, high) for px in row] for row in path]

    dirt, edge = vanilla("block/dirt.png"), vanilla("block/dirt_path_side.png")
    side = [row[:] for row in vanilla("block/snow.png")]
    for y in range(16):
        for x in range(16):
            if edge[y][x] != dirt[y][x]:
                side[y][x] = top[y][x]
    return top, side


GRID = 32
SCALE = 4
RIM = (52, 74, 104, 255)


def build_icon(top):
    snow = vanilla("block/snow.png")
    shovel = vanilla("item/iron_shovel.png")
    grid = [[snow[y % 16][x % 16] for x in range(GRID)] for y in range(GRID)]
    for y in range(GRID):
        middle = 16 + 6 * math.sin(y / 5.0)
        half = 4 + y * 5 / GRID
        for x in range(GRID):
            if abs(x - middle) <= half:
                grid[y][x] = top[y % 16][x % 16]
            elif abs(x - middle) <= half + 1:
                grid[y][x] = TRODDEN + (255,)
    drawn = {(x + 8, y + 8): shovel[y][x] for y in range(16) for x in range(16) if shovel[y][x][3]}
    for (x, y) in drawn:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in drawn:
                grid[y + dy][x + dx] = RIM
    for (x, y), px in drawn.items():
        grid[y][x] = px
    for i in range(GRID):
        grid[0][i] = grid[GRID - 1][i] = grid[i][0] = grid[i][GRID - 1] = RIM
    write_png(os.path.join(ASSETS, "icon.png"),
              [[grid[y // SCALE][x // SCALE] for x in range(GRID * SCALE)] for y in range(GRID * SCALE)])


if __name__ == "__main__":
    top, side = path_textures()
    write_png(os.path.join(ASSETS, "textures/block/snow_path_top.png"), top)
    write_png(os.path.join(ASSETS, "textures/block/snow_path_side.png"), side)
    build_icon(top)
