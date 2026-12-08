"""Prepare only the isolated Winter Review copy for a reproducible in-game winter check."""
import gzip
import io
import json
import struct
import sys
from pathlib import Path

world = Path(sys.argv[1])
assert world.name == "Winter Review" and "winter-review-20261206" in str(world)
stream = io.BytesIO(gzip.decompress((world / "level.dat").read_bytes()))


def number(fmt):
    return struct.unpack(">" + fmt, stream.read(struct.calcsize(fmt)))[0]


def string():
    return stream.read(number("H")).decode("utf-8")


def read(tag):
    if tag in range(1, 7):
        return number({1: "b", 2: "h", 3: "i", 4: "q", 5: "f", 6: "d"}[tag])
    if tag == 7:
        return stream.read(number("i"))
    if tag == 8:
        return string()
    if tag == 9:
        element = number("B")
        return element, [read(element) for _ in range(number("i"))]
    if tag == 10:
        result = {}
        while (kind := number("B")) != 0:
            name = string()
            result[name] = kind, read(kind)
        return result
    if tag in (11, 12):
        count = number("i")
        return count, stream.read(count * (4 if tag == 11 else 8))
    raise ValueError(tag)


def text(value):
    data = value.encode("utf-8")
    return struct.pack(">H", len(data)) + data


def write(tag, value):
    if tag in range(1, 7):
        return struct.pack(">" + {1: "b", 2: "h", 3: "i", 4: "q", 5: "f", 6: "d"}[tag], value)
    if tag == 7:
        return struct.pack(">i", len(value)) + value
    if tag == 8:
        return text(value)
    if tag == 9:
        element, values = value
        return struct.pack(">Bi", element, len(values)) + b"".join(write(element, item) for item in values)
    if tag == 10:
        return b"".join(bytes([kind]) + text(name) + write(kind, item) for name, (kind, item) in value.items()) + b"\0"
    if tag in (11, 12):
        return struct.pack(">i", value[0]) + value[1]
    raise ValueError(tag)


root_tag, root_name = number("B"), string()
root = read(root_tag)
data = root["Data"][1]
packs = data["DataPacks"][1]
enabled = packs["Enabled"][1][1]
if "file/winter_review" not in enabled:
    enabled.append("file/winter_review")
data["LevelName"] = 8, "Winter Review"
data["allowCommands"] = 1, 1
(world / "level.dat").write_bytes(gzip.compress(bytes([root_tag]) + text(root_name) + write(root_tag, root)))
pack = world / "datapacks/winter_review"


def put(path, value):
    target = pack / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(value, encoding="utf-8")


put("pack.mcmeta", json.dumps({"pack": {"min_format": [107, 1], "max_format": [107, 1], "description": "Isolated winter visual verification"}}))
put("data/minecraft/tags/function/tick.json", '{"values":["winter:tick"]}')
put("data/winter/function/tick.mcfunction", "execute as @a[tag=!winter_review_ready] run function winter:setup\n")
put("data/winter/function/setup.mcfunction", "\n".join([
    "execute in minecraft:overworld run fill -48 199 -64 48 199 32 minecraft:grass_block",
    "execute in minecraft:overworld run fill -6 200 -4 -3 200 0 minecraft:oak_slab[type=bottom]",
    "execute in minecraft:overworld run fill 3 200 -4 6 200 0 minecraft:stone_brick_stairs[facing=north]",
    "execute in minecraft:overworld run fill 11 200 -12 16 201 -9 minecraft:oak_leaves[persistent=true]",
    "execute in minecraft:overworld run setblock -10 200 -6 minecraft:torch",
    "time set noon", "weather clear",
    "gamemode creative @s",
    "execute in minecraft:overworld run teleport @s 0.5 200 18.5 180 14",
    "tag @s add winter_review_ready", "",
]))
print(f"Prepared {world}")
