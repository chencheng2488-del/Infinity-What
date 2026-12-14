from __future__ import annotations

import binascii
import struct
import zlib
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1] / "src" / "main" / "resources" / "assets" / "infwhat" / "textures"
SIZE = 16


class Canvas:
    def __init__(self, width: int, height: int):
        self.width = width
        self.height = height
        self.pixels = bytearray(width * height * 4)

    def put(self, x: int, y: int, color: tuple[int, int, int, int]):
        if 0 <= x < self.width and 0 <= y < self.height:
            offset = (y * self.width + x) * 4
            self.pixels[offset:offset + 4] = bytes(color)

    def rect(self, x1: int, y1: int, x2: int, y2: int,
             color: tuple[int, int, int, int]):
        for y in range(y1, y2 + 1):
            for x in range(x1, x2 + 1):
                self.put(x, y, color)

    def line(self, x1: int, y1: int, x2: int, y2: int,
             color: tuple[int, int, int, int], width: int = 1):
        dx = abs(x2 - x1)
        sx = 1 if x1 < x2 else -1
        dy = -abs(y2 - y1)
        sy = 1 if y1 < y2 else -1
        error = dx + dy
        while True:
            radius = width // 2
            for oy in range(-radius, radius + 1):
                for ox in range(-radius, radius + 1):
                    self.put(x1 + ox, y1 + oy, color)
            if x1 == x2 and y1 == y2:
                break
            twice = error * 2
            if twice >= dy:
                error += dy
                x1 += sx
            if twice <= dx:
                error += dx
                y1 += sy


def chunk(kind: bytes, data: bytes) -> bytes:
    return struct.pack("<I", len(data) + 6) + kind + data


def png_bytes(canvas: Canvas) -> bytes:
    def png_chunk(kind: bytes, data: bytes) -> bytes:
        body = kind + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", binascii.crc32(body) & 0xFFFFFFFF)

    rows = bytearray()
    stride = canvas.width * 4
    for y in range(canvas.height):
        rows.append(0)
        start = y * stride
        rows.extend(canvas.pixels[start:start + stride])
    return (
        b"\x89PNG\r\n\x1a\n"
        + png_chunk(b"IHDR", struct.pack(">IIBBBBB", canvas.width, canvas.height, 8, 6, 0, 0, 0))
        + png_chunk(b"IDAT", zlib.compress(bytes(rows), 9))
        + png_chunk(b"IEND", b"")
    )


def read_rgba_png(path: Path) -> Canvas:
    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError(f"Not a PNG: {path}")

    offset = 8
    compressed = bytearray()
    width = height = bit_depth = color_type = None
    while offset < len(data):
        length = struct.unpack_from(">I", data, offset)[0]
        kind = data[offset + 4:offset + 8]
        payload = data[offset + 8:offset + 8 + length]
        offset += length + 12
        if kind == b"IHDR":
            width, height, bit_depth, color_type, compression, filtering, interlace = struct.unpack(">IIBBBBB", payload)
            if (bit_depth, color_type, compression, filtering, interlace) != (8, 6, 0, 0, 0):
                raise ValueError(f"Expected non-interlaced 8-bit RGBA PNG: {path}")
        elif kind == b"IDAT":
            compressed.extend(payload)
        elif kind == b"IEND":
            break

    canvas = Canvas(width, height)
    stride = width * 4
    raw = zlib.decompress(compressed)
    previous = bytearray(stride)
    for y in range(height):
        row_start = y * (stride + 1)
        filter_type = raw[row_start]
        row = bytearray(raw[row_start + 1:row_start + stride + 1])
        for i in range(stride):
            left = row[i - 4] if i >= 4 else 0
            above = previous[i]
            upper_left = previous[i - 4] if i >= 4 else 0
            if filter_type == 1:
                predictor = left
            elif filter_type == 2:
                predictor = above
            elif filter_type == 3:
                predictor = (left + above) // 2
            elif filter_type == 4:
                estimate = left + above - upper_left
                distances = (abs(estimate - left), abs(estimate - above), abs(estimate - upper_left))
                predictor = (left, above, upper_left)[distances.index(min(distances))]
            elif filter_type == 0:
                predictor = 0
            else:
                raise ValueError(f"Unsupported PNG filter {filter_type}: {path}")
            row[i] = (row[i] + predictor) & 0xFF
        canvas.pixels[y * stride:(y + 1) * stride] = row
        previous = row
    return canvas


def aseprite_bytes(canvas: Canvas, layer_name: str) -> bytes:
    name = layer_name.encode("utf-8")
    layer_payload = (
        struct.pack("<6HB", 1, 0, 0, 0, 0, 0, 255)
        + b"\0\0\0"
        + struct.pack("<H", len(name))
        + name
    )
    cel_payload = (
        struct.pack("<HhhB Hh", 0, 0, 0, 255, 2, 0)
        + b"\0\0\0\0\0"
        + struct.pack("<HH", canvas.width, canvas.height)
        + zlib.compress(bytes(canvas.pixels), 9)
    )
    chunks = chunk(struct.pack("<H", 0x2004), layer_payload) + chunk(
        struct.pack("<H", 0x2005), cel_payload
    )
    frame_size = 16 + len(chunks)
    frame = (
        struct.pack("<IHHH", frame_size, 0xF1FA, 2, 100)
        + b"\0\0"
        + struct.pack("<I", 2)
        + chunks
    )
    header = (
        struct.pack("<IHHHHHIHII", 0, 0xA5E0, 1, canvas.width, canvas.height, 32, 1, 100, 0, 0)
        + b"\0\0\0\0"
        + struct.pack("<HBBhhHH", 0, 1, 1, 0, 0, 0, 0)
        + bytes(84)
    )
    file_data = bytearray(header + frame)
    struct.pack_into("<I", file_data, 0, len(file_data))
    return bytes(file_data)


def storage_controller() -> Canvas:
    # Use the real infinite item source texture as the base and only replace its core.
    image = read_rgba_png(ROOT / "block" / "inf_item_generator.png")
    dark = (36, 25, 18, 255)
    shades = (
        (255, 221, 128, 255), (242, 177, 66, 255), (206, 119, 35, 255),
        (248, 195, 78, 255), (224, 145, 42, 255), (178, 94, 31, 255),
        (255, 226, 145, 255), (239, 168, 54, 255), (196, 105, 32, 255),
    )

    # Keep the generator's dark inset frame, but turn the green core into a 3x3 store grid.
    for y in range(5, 11):
        for x in range(5, 11):
            image.put(x, y, dark)
    grid = (5, 7, 9)
    shade = iter(shades)
    for y in grid:
        for x in grid:
            image.put(x, y, next(shade))
    return image


def node_connector() -> Canvas:
    image = Canvas(SIZE, SIZE)
    c = image

    # A slim, diagonal wand-like linker in the same restrained pixel-art scale as the add-ons.
    outline = (31, 31, 42, 255)
    brass = (184, 111, 48, 255)
    brass_light = (246, 197, 103, 255)
    teal = (43, 155, 173, 255)
    teal_light = (105, 225, 220, 255)

    c.line(2, 13, 9, 6, outline, 3)
    c.line(2, 12, 8, 6, brass, 1)
    c.line(3, 12, 8, 7, brass_light, 1)
    c.line(5, 10, 10, 5, teal, 1)
    c.put(3, 13, outline)
    c.put(4, 12, brass_light)
    c.put(5, 11, brass)
    c.put(7, 9, (137, 68, 156, 255))

    # A small faceted crystal and gold collar form the linking tip.
    for x, y in ((9, 5), (10, 4), (11, 3), (12, 3), (13, 4), (13, 5), (12, 6), (11, 6), (10, 5)):
        c.put(x, y, outline)
    for x, y, color in (
        (10, 5, teal), (11, 4, teal_light), (12, 4, teal),
        (12, 5, (56, 183, 190, 255)), (11, 5, (29, 116, 145, 255)),
        (8, 6, brass), (9, 7, brass_light), (9, 6, (255, 222, 137, 255)),
    ):
        c.put(x, y, color)
    return image


def save_asset(canvas: Canvas, png_path: Path, aseprite_path: Path, layer: str):
    png_path.parent.mkdir(parents=True, exist_ok=True)
    png_path.write_bytes(png_bytes(canvas))
    aseprite_path.write_bytes(aseprite_bytes(canvas, layer))


def main():
    save_asset(storage_controller(), ROOT / "block" / "storage_controller.png",
               ROOT / "block" / "storage_controller.aseprite", "Storage Controller")
    save_asset(node_connector(), ROOT / "item" / "node_connector.png",
               ROOT / "item" / "node_connector.aseprite", "Node Connector")
    print("Wrote 16x16 PNG and Aseprite sources for Storage Controller and Node Connector.")


if __name__ == "__main__":
    main()
