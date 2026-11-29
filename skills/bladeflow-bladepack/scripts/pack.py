#!/usr/bin/env python3
"""Build and check a BladeFlow v1 ZIP using the Python standard library."""

import argparse
import json
import math
from pathlib import Path
import re
import struct
from tempfile import NamedTemporaryFile
from zipfile import BadZipFile, ZIP_DEFLATED, ZipFile
from zlib import crc32

MIB = 1024 * 1024
MAX_PACK = 12 * MIB
MAX_IMAGE = 512 * 1024
STYLES = set("blade fire snow star lightning rainbow pixel ink bubble neon comet dashed ribbon".split())
SHAPES = set("circle star snow heart butterfly leaf petal square note flower diamond spark bubble clover feather smoke crescent image polygon text".split())
ID = re.compile(r"[A-Za-z0-9._-]{1,90}")
RGB = re.compile(r"#[0-9a-fA-F]{6}")
ARGB = re.compile(r"#[0-9a-fA-F]{8}")
EFFECT_RANGES = {
    "width": (2, 40), "life": (80, 1500), "core": (0, 1), "glow": (0, 1),
    "taper": (0, 1), "opacity": (0, 1), "particles": (0, 4),
    "particleSize": (1, 48), "particleLife": (80, 2500), "speed": (0, 400),
    "gravity": (-500, 500), "spin": (-720, 720), "spread": (0, 2),
    "reference": (0, 1000), "endWidth": (0, 1), "uvLength": (0, 2048),
}
LAYER_RANGES = {
    "width": (0.02, 6), "opacity": (0, 1), "offset": (-48, 48),
    "wave": (-40, 40), "frequency": (0, 12), "dash": (0, 60),
}
EMITTER_RANGES = {
    "rate": (0, 300), "initial": (0, 30), "life": (0.05, 5), "delay": (0, 5), "grid": (0, 64),
}
EMITTER_ARRAYS = {
    "velocity": (4, -3000, 3000), "gravity": (4, -2000, 2000),
    "size": (6, 0, 128), "angle": (2, -360, 360),
    "spin": (4, -20, 20), "cycleX": (4, -20, 20), "cycleY": (4, -20, 20),
    "friction": (4, 0, 1),
}


def require(ok, message):
    if not ok:
        raise ValueError(message)


def safe_path(path, limit):
    return (
        isinstance(path, str) and 0 < len(path) <= limit
        and not re.search(r"[\\:\x00-\x1f]", path)
        and all(part not in ("", ".", "..") for part in path.split("/"))
    )


def rgb(value, pattern):
    return isinstance(value, str) and pattern.fullmatch(value)


def numeric(value, low, high):
    return type(value) in (int, float) and low <= value <= high and math.isfinite(value)


def ranges(obj, limits):
    for key, (low, high) in limits.items():
        if key in obj:
            require(numeric(obj[key], low, high), f"{key} must be between {low} and {high}")


def flags(obj, keys):
    for key in keys:
        require(key not in obj or type(obj[key]) is bool, f"{key} must be true or false")


def short_text(obj, key, limit, required=False):
    value = obj.get(key, "")
    require(isinstance(value, str) and len(value.encode("utf-16-le")) <= 2 * limit, f"Invalid {key}")
    if required:
        require(bool(value.strip()), f"Missing {key}")


def array(obj, key, limit):
    items = obj.get(key, [])
    require(isinstance(items, list) and len(items) <= limit, f"Invalid {key} array")
    return items


def image_ref(path, refs):
    require(safe_path(path, 160) and path.lower().endswith(".png"), f"Invalid PNG path: {path!r}")
    refs.add(path)


def effect_refs(effect, refs):
    ranges(effect, EFFECT_RANGES)
    flags(effect, ("additive", "tintTexture", "flipTexture", "perStroke"))
    require(effect.get("style", "blade") in STYLES, "Unsupported style")
    shape = effect.get("shape", "circle")
    require(shape in SHAPES, "Unsupported shape")
    for key, limit in (("name", 32), ("category", 24), ("description", 180), ("particleText", 8)):
        short_text(effect, key, limit, required=key == "name")
    for key in ("color", "secondary"):
        require(key not in effect or rgb(effect[key], RGB), f"{key} expects #RRGGBB")
    require(all(rgb(color, RGB) for color in array(effect, "palette", 12)), "Invalid palette color")
    polygon = array(effect, "polygon", 128)
    if polygon or shape == "polygon":
        require(6 <= len(polygon) <= 128 and len(polygon) % 2 == 0, "Expected 3–64 polygon points")
        require(all(numeric(value, -2, 2) for value in polygon), "Invalid polygon coordinate")
    for layer in array(effect, "layers", 8):
        require(isinstance(layer, dict), "Expected a layer object")
        color = layer.get("color", "primary")
        require(color in ("primary", "secondary", "white", "rainbow") or rgb(color, RGB), "Invalid layer color")
        ranges(layer, LAYER_RANGES)
    for key in ("texture", "trailTexture"):
        if effect.get(key, "") != "":
            image_ref(effect[key], refs)
    require(shape != "image" or bool(effect.get("texture")), "Image particles need a PNG texture")
    for emitter in array(effect, "emitters", 8):
        require(isinstance(emitter, dict), "Expected an emitter object")
        image_ref(emitter.get("texture"), refs)
        ranges(emitter, EMITTER_RANGES)
        flags(emitter, ("additive", "directional"))
        if "colors" in emitter:
            colors = array(emitter, "colors", 6)
            require(len(colors) == 6 and all(rgb(color, ARGB) for color in colors), "Expected six #AARRGGBB colors")
        for key, (count, low, high) in EMITTER_ARRAYS.items():
            if key in emitter:
                values = array(emitter, key, count)
                require(len(values) == count and all(numeric(v, low, high) for v in values), f"Invalid {key} in emitter")


def manifest_info(raw):
    require(len(raw) <= MIB, "Manifest exceeds 1 MiB")
    manifest = json.loads(raw.decode("utf-8"))
    require(isinstance(manifest, dict) and manifest.get("format") == "bladeflow-pack", "Expected a BladeFlow manifest object")
    require(type(manifest.get("version")) is int and manifest["version"] == 1, "Expected manifest version 1")
    short_text(manifest, "name", 60, required=True)
    effects = array(manifest, "effects", 256)
    require(bool(effects), "Manifest contains no effects")
    ids, refs = set(), set()
    for index, effect in enumerate(effects, start=1):
        require(isinstance(effect, dict), f"Effect {index} must be an object")
        effect_id = effect.get("id")
        require(isinstance(effect_id, str) and ID.fullmatch(effect_id), f"Invalid ID for effect {index}")
        require(effect_id not in ids, f"Duplicate ID: {effect_id}")
        ids.add(effect_id)
        try:
            require(len(json.dumps(effect, ensure_ascii=False, allow_nan=False).encode("utf-8")) <= 64 * 1024, "Effect exceeds 64 KiB")
            effect_refs(effect, refs)
        except (ValueError, TypeError) as exc:
            raise ValueError(f"{effect_id}: {exc}") from exc
    return len(effects), refs


def png(raw, name):
    require(33 <= len(raw) <= MAX_IMAGE and raw.startswith(b"\x89PNG\r\n\x1a\n"), f"Invalid PNG size or signature: {name}")
    require(raw[8:16] == b"\x00\x00\x00\rIHDR", f"Missing PNG header: {name}")
    width, height = struct.unpack(">II", raw[16:24])
    require(1 <= width <= 1024 and 1 <= height <= 1024, f"PNG exceeds 1024 × 1024: {name}")
    offset, has_image_data = 8, False
    while offset + 12 <= len(raw):
        size, kind = struct.unpack_from(">I4s", raw, offset)
        end = offset + 8 + size
        require(end + 4 <= len(raw), f"Truncated PNG: {name}")
        checksum, = struct.unpack_from(">I", raw, end)
        require(crc32(raw[offset + 4:end]) == checksum, f"Bad PNG chunk CRC: {name}")
        has_image_data |= kind == b"IDAT" and size > 0
        if kind == b"IEND":
            require(has_image_data and size == 0 and end + 4 == len(raw), f"Invalid PNG end: {name}")
            return
        offset = end + 4
    raise ValueError(f"Missing PNG end: {name}")


def check(path):
    require(path.stat().st_size <= MAX_PACK, "Pack exceeds 12 MiB")
    with ZipFile(path) as archive:
        entries = archive.infolist()
        require(len(entries) <= 600, "Pack exceeds 600 entries")
        names = set()
        for entry in entries:
            name = entry.filename.rstrip("/") if entry.is_dir() else entry.filename
            require(safe_path(name, 180) and name not in names, f"Unsafe or duplicate entry: {name}")
            require(entry.file_size <= (MAX_IMAGE if name.lower().endswith(".png") else MIB), f"Oversized entry: {name}")
            names.add(name)
        require(sum(entry.file_size for entry in entries) <= MAX_PACK, "Uncompressed pack exceeds 12 MiB")
        require(archive.testzip() is None, "ZIP checksum mismatch")
        require("manifest.json" in archive.namelist() and "pack.json" not in names, "Expected one root manifest.json")
        count, refs = manifest_info(archive.read("manifest.json"))
        require(refs <= set(archive.namelist()), f"Missing PNGs: {', '.join(sorted(refs - names))}")
        for name in names:
            if name.lower().endswith(".png"):
                png(archive.read(name), name)
    return count, len(refs)


def build(manifest, output):
    require(output.suffix.lower() == ".bladepack", "Use the .bladepack extension")
    require(manifest.stat().st_size <= MIB, "Manifest exceeds 1 MiB")
    raw = manifest.read_bytes()
    _, refs = manifest_info(raw)
    root = manifest.resolve().parent
    output.parent.mkdir(parents=True, exist_ok=True)
    total = len(raw)
    with NamedTemporaryFile(dir=output.parent, delete=False) as temporary:
        staged = Path(temporary.name)
    try:
        with ZipFile(staged, "w", compression=ZIP_DEFLATED) as archive:
            archive.writestr("manifest.json", raw)
            for name in sorted(refs):
                source = (root / name).resolve()
                require(source.is_relative_to(root) and source.is_file(), f"Missing or external PNG: {name}")
                size = source.stat().st_size
                total += size
                require(size <= MAX_IMAGE and total <= MAX_PACK, f"Pack size exceeded at {name}")
                archive.write(source, name)
        counts = check(staged)
        staged.replace(output)
        return counts
    finally:
        staged.unlink(missing_ok=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    build_args = commands.add_parser("build")
    build_args.add_argument("manifest", type=Path)
    build_args.add_argument("output", type=Path)
    check_args = commands.add_parser("check")
    check_args.add_argument("pack", type=Path)
    args = parser.parse_args()
    try:
        path = args.output if args.command == "build" else args.pack
        effects, images = build(args.manifest, path) if args.command == "build" else check(path)
    except (ValueError, OSError, TypeError, BadZipFile, RuntimeError) as exc:
        parser.exit(1, f"Error: {exc}\n")
    print(f"{path}: {effects} effects, {images} referenced PNGs")


if __name__ == "__main__":
    main()
