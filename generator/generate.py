import importlib
import json
import re
import shutil
import subprocess
import sys
import tempfile
import tomllib
import zipfile
from pathlib import Path

import nbt
import png

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "scripts"))
instance = importlib.import_module("instance")
SOURCE = ROOT / "generator/textures.toml"
BALANCE = ROOT / "balance.toml"
MOD_METADATA = ROOT / "mod/src/main/templates/META-INF/neoforge.mods.toml"
OUT = ROOT / "mod/src/generated/resources"
DEV = ROOT / "mod/src/generated/dev"
DISCORD_ICON = ROOT / "mod/src/generated/discord/icon.png"
ICON = ROOT / "mod/src/main/resources/assets/backcountry/icon.png"
OWN = "backcountry"
VIBRANT = "projectvibrantjourneys"
ASSETS = OUT / "assets" / OWN
ARTIFACTS = ROOT / "mod/build/moddev/artifacts"
VANILLA = "assets/minecraft/textures/"
TRANSPARENT = "."
RGBA = 4
OPAQUE = 255
GRID = 16
ON_THE_GRID = ("block/", "item/")
TRACKS = {
    "moose": "pellets",
    "caribou": "pellets",
    "bear": "scat",
    "wolf": "scat",
    "wolverine": "scat",
    "hare": "pellets",
    "arulaaq": "scat",
}
SNOW_LAYERS = 8
SNOW_LAYER = 2
ON_TOP = 0.05
DATA_VERSION = 3955
TEST_ROOM = 8
FACINGS = {"north": 0, "east": 90, "south": 180, "west": 270}
FACES = ("down", "east", "north", "south", "up", "west")
OPPOSITE = {"down": "up", "east": "west", "north": "south", "south": "north", "up": "down", "west": "east"}
ENDS = {"x": ("east", "west"), "y": ("down", "up"), "z": ("north", "south")}
ACROSS = {"x": ("down", "north", "south", "up"), "y": (), "z": ("east", "west")}
BUSHES = ("baneberry_bush", "blueberry_bush", "highbush_cranberry_bush", "salmonberry_bush")
FIREWEED_STAGES = ("flowers", "fluff", "picked", "shoots", "stalk")
PIECE = 4
PIECES_A_ROW = 4
BRIGHTEST = 15
CLOUD_LAYERS_APART = 64
IRIS = ROOT / "pack/config/iris.properties"
SHADER_OPTIONS = ROOT / "generator/shader.toml"
SHADERPACKS = ROOT / "pack/shaderpacks"
PATCHER = ROOT / "pack/mods/euphoria-patches.pw.toml"
RESOURCEPACKS = ROOT / "pack/resourcepacks"
DEFAULT_OPTIONS = ROOT / "pack/config/defaultoptions/options.txt"
BUILT_IN_PACKS = ("vanilla", "mod_resources")


def hex_colour(text):
    channels = [int(text[i : i + 2], 16) for i in range(0, len(text), 2)]
    return channels if len(channels) == RGBA else [*channels, OPAQUE]


def asset(location, folder, suffix):
    namespace, separator, path = location.partition(":")
    if not separator:
        sys.exit(f"writing {location} failed: it names no namespace, as {OWN}:{location} would")
    return OUT / "assets" / namespace / folder / f"{path}{suffix}"


def texture(location):
    return asset(location, "textures", ".png")


def drawn(location, entry):
    rows = entry["rows"]
    width = len(rows[0])
    if any(len(row) != width for row in rows):
        sys.exit(f"drawing {location} failed: its rows differ in length")
    frames = max(len(rows) // GRID, 1) if "animation" in entry.get("mcmeta", {}) else 1
    if location.partition(":")[2].startswith(ON_THE_GRID) and (width != GRID or len(rows) != GRID * frames):
        sys.exit(
            f"drawing {location} failed: an item or block is {GRID} rows of {GRID} characters, "
            "or a strip of such frames when its mcmeta holds an animation"
        )
    palette = {letter: hex_colour(colour) for letter, colour in entry["palette"].items()}
    missing = {letter for row in rows for letter in row if letter != TRANSPARENT and letter not in palette}
    if missing:
        sys.exit(f"drawing {location} failed: it uses {''.join(sorted(missing))} without a colour")
    return [[[0, 0, 0, 0] if letter == TRANSPARENT else palette[letter] for letter in row] for row in rows]


def draw(location, entry):
    png.write(texture(location), drawn(location, entry))


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def vanilla_jar():
    found = sorted(ARTIFACTS.glob("*client-extra*.jar"))
    if not found:
        sys.exit("generate needs Minecraft's resources: run just compile first")
    return zipfile.ZipFile(found[-1])


def base_file(jar, base, suffix):
    if ":" in base:
        path = asset(base, "textures", suffix)
        return path.read_bytes() if path.exists() else None
    try:
        return jar.read(f"{VANILLA}{base}{suffix}")
    except KeyError:
        return None


def from_base(jar, location, entry, scratch):
    base = entry["base"]
    data = base_file(jar, base, ".png")
    if data is None:
        where = "is not written before it" if ":" in base else "is not in Minecraft"
        sys.exit(f"drawing {location} failed: its base {base} {where}")
    source = scratch / "base.png"
    source.write_bytes(data)
    command = ["magick", str(source)]
    frame = entry.get("frame")
    if frame is not None:
        return [*command, "-crop", f"{GRID}x{GRID}+0+{GRID * frame}", "+repage"], None
    animation = base_file(jar, base, ".png.mcmeta")
    return command, json.loads(animation) if animation else None


def tint(jar, location, entry, scratch):
    command, mcmeta = from_base(jar, location, entry, scratch)
    dark, light = entry["colour"].split(",") if "," in entry["colour"] else ("000000", entry["colour"])
    command += ["-modulate", "100,0", "-channel", "RGB", "+level-colors", f"#{dark},#{light}", "+channel"]
    overlay = base_file(jar, entry["base"] + "_overlay", ".png")
    if overlay:
        layer = scratch / "overlay.png"
        layer.write_bytes(overlay)
        command += [str(layer), "-composite"]
    magick(command, location)
    return mcmeta


def recolour(jar, location, entry, scratch):
    command, mcmeta = from_base(jar, location, entry, scratch)
    for old, new in entry["colours"].items():
        command += ["-fill", f"#{new}", "-opaque", f"#{old}"]
    if "overlay" in entry:
        layer = scratch / "overlay.png"
        png.write(layer, drawn(location, entry["overlay"]))
        command += [str(layer), "-composite"]
    magick(command, location)
    return mcmeta


def magick(command, location):
    target = texture(location)
    target.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run([*command, "-strip", f"PNG32:{target}"], check=True)


def finish(location, entry, carried=None):
    mcmeta = entry.get("mcmeta", carried)
    if mcmeta:
        target = texture(location)
        write_json(target.with_name(f"{target.name}.mcmeta"), mcmeta)
    namespace, _, path = location.partition(":")
    if namespace == OWN and path.startswith("item/"):
        write_json(
            asset(location, "models", ".json"),
            {"parent": "minecraft:item/generated", "textures": {"layer0": location}},
        )


def textures(source, jar, scratch):
    for location, entry in source.get("drawn", {}).items():
        draw(location, entry)
        finish(location, entry)
    for location, entry in source.get("tinted", {}).items():
        finish(location, entry, tint(jar, location, entry, scratch))
    for location, entry in source.get("recoloured", {}).items():
        finish(location, entry, recolour(jar, location, entry, scratch))
    for location, model in source.get("models", {}).items():
        write_json(asset(location, "models", ".json"), model)


def fit(start, stop):
    if start < 0:
        return 0, stop - start
    if stop > GRID:
        return start - (stop - GRID), GRID
    return start, stop


def face_uv(face, low, high):
    across = 2 if face in ("east", "west") else 0
    u0, u1 = fit(low[across], high[across])
    v0, v1 = fit(low[2], high[2]) if face in ("down", "up") else fit(GRID - high[1], GRID - low[1])
    return [u0, v0, u1, v1]


def box(low, high, texture, end=None, along="y", cull=(), faces=FACES):
    made = {}
    for face in faces:
        u0, v0, u1, v1 = face_uv(face, low, high)
        spec = {"uv": [v0, u0, v1, u1], "rotation": 90} if face in ACROSS[along] else {"uv": [u0, v0, u1, v1]}
        made[face] = (
            spec
            | {"texture": end if end and face in ENDS[along] else texture}
            | ({"cullface": face} if face in cull else {})
        )
    return {"from": low, "to": high, "faces": made}


def plane(low, high, texture, uv=None):
    axis = "xyz"[[start == stop for start, stop in zip(low, high, strict=True)].index(True)]
    return {
        "from": low,
        "to": high,
        "faces": {face: {"uv": uv or face_uv(face, low, high), "texture": texture} for face in ENDS[axis]},
    }


def model(name, textures, elements, namespace=OWN, **extra):
    write_json(
        OUT / "assets" / namespace / f"models/block/{name}.json",
        {"parent": "minecraft:block/block", **extra, "textures": textures, "elements": elements},
    )


def blocks():
    write_json(
        ASSETS / "models/block/supply_crate.json",
        {
            "parent": "minecraft:block/cube_column",
            "textures": {"end": "backcountry:block/supply_crate_top", "side": "backcountry:block/supply_crate_side"},
        },
    )
    write_json(ASSETS / "models/item/supply_crate.json", {"parent": "backcountry:block/supply_crate"})
    camp_pot()
    pack = box([3, 0, 4], [13, 10, 12], "#side", cull=("down",))
    pack["faces"]["north"]["texture"] = "#front"
    pack["faces"]["south"]["texture"] = "#back"
    pack["faces"]["up"]["texture"] = "#top"
    pack["faces"]["down"]["texture"] = "#top"
    model(
        "left_pack",
        {
            "back": "backcountry:block/left_pack_back",
            "front": "backcountry:block/left_pack_front",
            "particle": "backcountry:block/left_pack_front",
            "side": "backcountry:block/left_pack_side",
            "top": "backcountry:block/left_pack_top",
        },
        [pack],
    )
    for hanging in ("", "_hanging"):
        write_json(
            ASSETS / f"models/block/empty_lantern{hanging}.json",
            {
                "parent": f"minecraft:block/template{hanging}_lantern",
                "textures": {"lantern": "backcountry:block/empty_lantern_block"},
            },
        )
    write_json(
        ASSETS / "blockstates/empty_lantern.json",
        {
            "variants": {
                "hanging=false": {"model": "backcountry:block/empty_lantern"},
                "hanging=true": {"model": "backcountry:block/empty_lantern_hanging"},
            }
        },
    )
    model(
        "tarp",
        {"particle": "backcountry:block/tarp", "tarp": "backcountry:block/tarp"},
        [box([0, 14, 0], [16, 16, 16], "#tarp", cull=("east", "north", "south", "up", "west"))],
    )
    write_json(ASSETS / "models/item/tarp.json", {"parent": "backcountry:block/tarp"})
    drying_rack()
    write_json(
        ASSETS / "models/block/thin_ice.json",
        {
            "parent": "minecraft:block/cube_all",
            "render_type": "minecraft:translucent",
            "textures": {"all": "backcountry:block/thin_ice"},
        },
    )
    write_json(
        ASSETS / "blockstates/thin_ice.json",
        {"variants": {f"thickness={thickness}": {"model": "backcountry:block/thin_ice"} for thickness in range(3)}},
    )
    model(
        "overflow",
        {"particle": "backcountry:block/overflow", "slush": "backcountry:block/overflow"},
        [box([0, 0, 0], [16, 1, 16], "#slush", cull=("down", "east", "north", "south", "west"))],
        render_type="minecraft:translucent",
    )
    for pitch in ("blaze", "blaze_pitch"):
        mark = plane([3, 0, 15.9], [13, 14, 15.9], "#mark")
        del mark["faces"]["south"]
        model(
            pitch,
            {"mark": f"backcountry:block/{pitch}", "particle": f"backcountry:block/{pitch}"},
            [mark],
            ambientocclusion=False,
            render_type="minecraft:cutout",
        )
    write_json(
        ASSETS / "blockstates/blaze.json",
        {
            "variants": {
                f"facing={facing},pitch={pitch}": {
                    "model": f"backcountry:block/blaze{'_pitch' if pitch == 'true' else ''}",
                    **({"y": turn} if turn else {}),
                }
                for facing, turn in FACINGS.items()
                for pitch in ("false", "true")
            }
        },
    )
    model(
        "cairn",
        {
            "mossy": "minecraft:block/mossy_cobblestone",
            "particle": "minecraft:block/cobblestone",
            "stone": "minecraft:block/cobblestone",
        },
        [
            box([2, 0, 2], [14, 6, 14], "#mossy", cull=("down",)),
            box([3, 6, 3], [13, 11, 13], "#stone"),
            box([4, 11, 4], [12, 16, 12], "#stone", cull=("up",)),
        ],
    )
    model(
        "driftwood",
        {
            "bark": "backcountry:block/driftwood",
            "end": "backcountry:block/driftwood_top",
            "particle": "backcountry:block/driftwood",
        },
        [box([0, 0, 5], [16, 5, 11], "#bark", end="#end", along="x", cull=("down", "east", "west"))],
    )
    write_json(
        ASSETS / "blockstates/driftwood.json",
        {
            "variants": {
                "axis=x": {"model": "backcountry:block/driftwood"},
                "axis=z": {"model": "backcountry:block/driftwood", "y": 90},
            }
        },
    )
    model(
        "mussel_bed",
        {"bed": "backcountry:block/mussel_bed", "particle": "backcountry:block/mussel_bed"},
        [box([0, 0, 0], [16, 2, 16], "#bed", cull=("down", "east", "north", "south", "west"))],
    )
    goose_nest()
    wheel = plane([0, 0, 8], [16, 16, 8], "#wheel")
    wheel["faces"]["south"]["uv"] = [16, 0, 0, 16]
    model(
        "fish_wheel",
        {
            "axle": "minecraft:block/stripped_spruce_log",
            "end": "minecraft:block/stripped_spruce_log_top",
            "particle": "backcountry:block/fish_wheel",
            "wheel": "backcountry:block/fish_wheel",
        },
        [wheel, box([7, 7, 5], [9, 9, 11], "#axle", end="#end", along="z")],
        render_type="minecraft:cutout",
    )
    write_json(
        ASSETS / "blockstates/fish_wheel.json",
        {
            "variants": {
                f"axis={axis},waterlogged={wet}": {
                    "model": "backcountry:block/fish_wheel",
                    **({"y": 90} if axis == "z" else {}),
                }
                for axis in ("x", "z")
                for wet in ("false", "true")
            }
        },
    )
    write_json(
        ASSETS / "models/item/fish_wheel.json",
        {"parent": "minecraft:item/generated", "textures": {"layer0": "backcountry:block/fish_wheel"}},
    )
    for name in ("cairn", "left_pack", "mussel_bed", "overflow", "supply_crate", "tarp"):
        write_json(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"backcountry:block/{name}"}}})
    write_json(ASSETS / "blockstates/snow_filled.json", {"variants": {"": {"model": "minecraft:block/snow_block"}}})


def arulaaq():
    for hair in ("false", "true"):
        name = "torn_bark_hair" if hair == "true" else "torn_bark"
        mark = plane([3, 0, 15.9], [13, 16, 15.9], "#mark")
        del mark["faces"]["south"]
        model(
            name,
            {"mark": f"backcountry:block/{name}", "particle": "backcountry:block/torn_bark"},
            [mark],
            render_type="minecraft:cutout",
        )
    write_json(
        ASSETS / "blockstates/torn_bark.json",
        {
            "variants": {
                f"facing={facing},hair={hair}": {
                    "model": f"backcountry:block/torn_bark{'_hair' if hair == 'true' else ''}",
                    **({"y": turn} if turn else {}),
                }
                for facing, turn in FACINGS.items()
                for hair in ("false", "true")
            }
        },
    )
    for half in ("lower", "upper"):
        model(
            f"brush_blind_{half}",
            {
                "boughs": f"backcountry:block/brush_blind_{half}",
                "particle": "backcountry:block/brush_blind_lower",
                "post": "minecraft:block/spruce_log",
            },
            [
                box([0, 0, 7], [16, 16, 9], "#boughs"),
                box([1, 0, 9], [3, 16, 11], "#post"),
                box([13, 0, 9], [15, 16, 11], "#post"),
            ],
            render_type="minecraft:cutout",
        )
    write_json(
        ASSETS / "blockstates/brush_blind.json",
        {
            "variants": {
                f"facing={facing},half={half}": {
                    "model": f"backcountry:block/brush_blind_{half}",
                    **({"y": turn} if turn else {}),
                }
                for facing, turn in FACINGS.items()
                for half in ("lower", "upper")
            }
        },
    )


def goose_nest():
    walls = [
        box([2, 0, 2], [4, 3, 14], "#nest", cull=("down",)),
        box([12, 0, 2], [14, 3, 14], "#nest", cull=("down",)),
        box([4, 0, 2], [12, 3, 4], "#nest", cull=("down",)),
        box([4, 0, 12], [12, 3, 14], "#nest", cull=("down",)),
        box([4, 0, 4], [12, 1, 12], "#nest", cull=("down",), faces=("down", "up")),
    ]
    eggs = [
        ([4, 1, 4], [8, 6, 8], [6, 7, 10, 11], [10, 10, 14, 15]),
        ([8, 1, 8], [12, 5, 12], [0, 11, 4, 15], [4, 11, 8, 15]),
        ([9, 1, 4], [12, 5, 7], [5, 0, 8, 3], [8, 3, 11, 7]),
        ([4, 1, 8], [8, 6, 12], [0, 0, 4, 4], [1, 4, 5, 9]),
    ]
    for count in range(1, len(eggs) + 1):
        laid = [
            {
                "from": low,
                "to": high,
                "faces": {face: {"uv": end if face in ("down", "up") else side, "texture": "#egg"} for face in FACES},
            }
            for low, high, end, side in eggs[:count]
        ]
        model(
            f"goose_nest_{count}",
            {
                "egg": "backcountry:block/goose_egg_shell",
                "nest": "backcountry:block/goose_nest",
                "particle": "backcountry:block/goose_nest",
            },
            walls + laid,
        )
    write_json(
        ASSETS / "blockstates/goose_nest.json",
        {"variants": {f"eggs={eggs}": {"model": f"backcountry:block/goose_nest_{eggs}"} for eggs in range(1, 5)}},
    )


def bird_feeder():
    blockstate = OUT / "assets/fowlplay/blockstates/bird_feeder.json"
    item = OUT / "assets/fowlplay/models/item/bird_feeder.json"
    write_json(blockstate, {"variants": {"": {"model": "minecraft:block/air"}}})
    write_json(item, {"parent": "minecraft:item/barrier"})
    return {blockstate, item}


def chip(low, high, texture, corner, grain=False):
    width, height, depth = (high[axis] - low[axis] for axis in range(3))
    u, v = corner
    spans = {
        "down": (width, depth),
        "east": (depth, height),
        "north": (width, height),
        "south": (width, height),
        "up": (width, depth),
        "west": (depth, height),
    }
    faces = {}
    for face, (across, tall) in spans.items():
        if grain and face not in ("east", "west"):
            faces[face] = {"uv": [u, v, u + tall, v + across], "rotation": 90, "texture": texture}
        else:
            faces[face] = {"uv": [u, v, u + across, v + tall], "texture": texture}
    return {"from": low, "to": high, "faces": faces}


def turned(elements, angle, origin, axis="y"):
    if angle:
        for element in elements:
            element["rotation"] = {"angle": angle, "axis": axis, "origin": origin}
    return elements


def ground_cover():
    stones = {
        0: [
            ([3, 0, 3], [6, 1, 5], 0),
            ([9, 0, 5], [11, 2, 8], 22.5),
            ([5, 0, 10], [7, 1, 12], 0),
            ([11, 0, 11], [14, 1, 13], -22.5),
        ],
        1: [([4, 0, 4], [7, 2, 7], 22.5), ([10, 0, 9], [12, 1, 11], 0), ([6, 0, 11], [8, 1, 12], -22.5)],
        2: [([7, 0, 6], [9, 1, 9], -22.5), ([3, 0, 10], [6, 1, 12], 0), ([11, 0, 3], [13, 2, 5], 22.5)],
        3: [([6, 0, 6], [10, 2, 9], 22.5), ([11, 0, 11], [12, 1, 12], 0)],
        4: [([5, 0, 5], [7, 1, 7], 0), ([9, 0, 9], [12, 2, 11], -22.5)],
    }
    corners = [(1, 2), (8, 5), (3, 11), (11, 12), (6, 7)]
    for variant, here in stones.items():
        elements = []
        for index, (low, high, angle) in enumerate(here):
            centre = [(low[0] + high[0]) / 2, 0, (low[2] + high[2]) / 2]
            elements += turned([chip(low, high, "#0", corners[(index + variant) % len(corners)])], angle, centre)
        model(f"rocks{variant}", {"particle": "#0"}, elements, namespace=VIBRANT, render_type="minecraft:cutout")
        write_json(
            OUT / "assets" / VIBRANT / f"models/block/ice_chunks{variant}.json",
            {
                "parent": f"{VIBRANT}:block/rocks{variant}",
                "render_type": "minecraft:translucent",
                "textures": {"0": "minecraft:block/ice", "particle": "minecraft:block/ice"},
            },
        )
    sticks = {
        0: [(3, 7, 9, 22.5), (9, 12, 5, -45)],
        1: [(2, 8, 11, -22.5), (10, 3, 3, 45)],
        2: [(4, 4, 7, 0), (6, 11, 6, 22.5)],
        3: [(3, 4, 4, 45), (9, 6, 5, -22.5), (5, 12, 4, 0)],
        4: [(2, 8, 12, 45)],
    }
    for variant, here in sticks.items():
        elements = []
        for index, (x, z, length, angle) in enumerate(here):
            stick = chip([x, 0, z], [x + length, 1, z + 1], "#0", (4 + index * 5, 0), grain=True)
            elements += turned([stick], angle, [x + length / 2, 0, z + 0.5])
        model(
            f"twigs{variant}",
            {"0": "minecraft:block/oak_log", "particle": "#0"},
            elements,
            namespace=VIBRANT,
            render_type="minecraft:cutout",
        )
    cones = {
        0: [(3, 3, 22.5), (8, 10, -45)],
        1: [(6, 6, -22.5)],
        2: [(2, 2, 45), (9, 4, 0), (5, 10, -22.5)],
        3: [(4, 4, 0), (8, 10, 22.5)],
        4: [(6, 6, 45)],
    }
    for variant, here in cones.items():
        elements = []
        for index, (x, z, angle) in enumerate(here):
            body = chip([x, 0, z], [x + 4, 2, z + 3], "#cone", (index * 4, 0))
            body["faces"]["west"]["uv"] = [12, 4, 15, 6]
            tip = chip([x + 4, 0, z + 1], [x + 5, 1, z + 2], "#cone", (13, 1))
            elements += turned([body, tip], angle, [x + 2.5, 0, z + 1.5])
        model(
            f"pinecones{variant}",
            {"cone": "backcountry:block/pinecone", "particle": "#cone"},
            elements,
            namespace=VIBRANT,
            render_type="minecraft:cutout",
        )
    bones = {
        0: [(4, 4, 6, 22.5), (8, 11, 4, -45)],
        1: [(4, 7, 7, -22.5)],
        2: [(3, 3, 5, 45), (9, 6, 4, 0), (5, 11, 6, -22.5)],
        3: [(4, 5, 5, 0), (8, 10, 6, 22.5)],
        4: [(6, 7, 4, 45)],
    }
    for variant, here in bones.items():
        elements = []
        for x, z, length, angle in here:
            bone = [
                chip([x, 0, z], [x + length, 1, z + 1], "#bone", (4, 2), grain=True),
                chip([x - 1, 0, z - 1], [x, 1, z + 2], "#bone", (9, 6)),
                chip([x + length, 0, z - 1], [x + length + 1, 1, z + 2], "#bone", (2, 9)),
            ]
            elements += turned(bone, angle, [x + length / 2, 0, z + 0.5])
        model(
            f"bones{variant}",
            {"bone": "minecraft:block/bone_block_side", "particle": "#bone"},
            elements,
            namespace=VIBRANT,
            render_type="minecraft:cutout",
        )
    shelves = (
        ([3, 8, 0], [12, 10, 4], [0, 0, 9, 4], [0, 4, 9, 8], [0, 8, 9, 10], [9, 8, 13, 10]),
        ([6, 4, 0], [12, 5, 3], [9, 0, 15, 3], [9, 3, 15, 6], [0, 10, 6, 11], [6, 10, 9, 11]),
        ([4, 12, 0], [8, 13, 2], [0, 11, 4, 13], [4, 11, 8, 13], [8, 11, 12, 12], [12, 11, 14, 12]),
    )
    for kind in ("", "light_brown_", "orange_", "white_"):
        name = f"{kind}bark_mushroom"
        elements = [
            {
                "from": low,
                "to": high,
                "faces": {
                    "down": {"uv": below, "texture": "#shelf"},
                    "east": {"uv": [side[2], side[1], side[0], side[3]], "texture": "#shelf"},
                    "south": {"uv": front, "texture": "#shelf"},
                    "up": {"uv": top, "texture": "#shelf"},
                    "west": {"uv": side, "texture": "#shelf"},
                },
            }
            for low, high, top, below, front, side in shelves
        ]
        model(
            name,
            {"particle": "#shelf", "shelf": f"{VIBRANT}:block/{name}"},
            elements,
            namespace=VIBRANT,
            render_type="minecraft:cutout",
        )


def camp_pot():
    def wall(low, high, outside, outer, inner, ends=None):
        across = {"rotation": 90} if ends else {}
        left, right = (0, 8) if ends else (1, 7)
        faces = {
            "down": {"uv": [left, 7, right, 8], "texture": "#pot"} | across,
            "up": {"uv": [left, 6, right, 7], "texture": "#pot"} | across,
            outside: {"uv": outer, "texture": "#pot"},
            OPPOSITE[outside]: {"uv": inner, "texture": "#pot"},
        }
        for face, uv in (ends or {}).items():
            faces[face] = {"uv": uv, "texture": "#pot"}
        return {"from": low, "to": high, "faces": faces}

    pot = [
        wall(
            [4, 0, 4], [5, 6, 12], "west", [0, 0, 8, 6], [8, 0, 16, 6], {"north": [7, 0, 8, 6], "south": [0, 0, 1, 6]}
        ),
        wall(
            [11, 0, 4], [12, 6, 12], "east", [0, 0, 8, 6], [8, 0, 16, 6], {"north": [0, 0, 1, 6], "south": [7, 0, 8, 6]}
        ),
        wall([5, 0, 4], [11, 6, 5], "north", [1, 0, 7, 6], [9, 0, 15, 6]),
        wall([5, 0, 11], [11, 6, 12], "south", [1, 0, 7, 6], [9, 0, 15, 6]),
        {
            "from": [5, 0, 5],
            "to": [11, 1, 11],
            "faces": {
                "down": {"uv": [10, 10, 16, 16], "texture": "#pot"},
                "up": {"uv": [10, 10, 16, 16], "texture": "#pot"},
            },
        },
        plane([3, 4, 8], [13, 10, 8], "#pot", [0, 10, 10, 16]),
    ]
    crane = [
        box([7, -16, -2], [9, 0, 0], "#stake", faces=("east", "north", "south", "west")),
        box([7, 0, -2], [9, 13, 0], "#stake", end="#end", faces=("east", "north", "south", "up", "west")),
        box([7, -16, 16], [9, 0, 18], "#stake", faces=("east", "north", "south", "west")),
        box([7, 0, 16], [9, 13, 18], "#stake", end="#end", faces=("east", "north", "south", "up", "west")),
        box([7, 10, 0], [9, 12, 16], "#stake", end="#end", along="z", faces=("down", "east", "up", "west")),
    ]
    water = {
        "from": [5, 5, 5],
        "to": [11, 5, 11],
        "faces": {"up": {"uv": [5, 5, 11, 11], "texture": "#water", "tintindex": 0}},
    }
    textures = {
        "end": "minecraft:block/stripped_spruce_log_top",
        "particle": "backcountry:block/camp_pot",
        "pot": "backcountry:block/camp_pot",
        "stake": "minecraft:block/stripped_spruce_log",
        "water": "minecraft:block/water_still",
    }
    for name, elements in (("camp_pot_empty", pot + crane), ("camp_pot", [*pot, *crane, water])):
        write_json(
            ASSETS / f"models/block/{name}.json",
            {
                "ambientocclusion": False,
                "render_type": "minecraft:translucent",
                "textures": textures,
                "elements": elements,
            },
        )
    write_json(
        ASSETS / "blockstates/camp_pot.json",
        {
            "variants": {
                f"axis={axis},content={content}": {
                    "model": "backcountry:block/camp_pot" + ("_empty" if content == "empty" else "")
                }
                | ({"y": turn} if turn else {})
                for axis, turn in (("x", 90), ("z", 0))
                for content in ("boiling", "empty", "heating", "water")
            }
        },
    )


def campfire(jar):
    template = json.loads(jar.read("assets/minecraft/models/block/template_campfire.json"))
    logs = [
        element
        for element in template["elements"]
        if all(face["texture"] != "#fire" for face in element["faces"].values())
    ]
    fire = [element for element in template["elements"] if element not in logs]
    model(
        "campfire_coals",
        {
            "lit_log": "minecraft:block/campfire_log_lit",
            "log": "minecraft:block/campfire_log",
            "particle": "minecraft:block/campfire_log",
        },
        logs,
        render_type="minecraft:cutout",
    )
    for name in ("campfire", "campfire_off"):
        write_json(
            ASSETS / f"models/block/{name}.json",
            {"parent": f"minecraft:block/{name}", "render_type": "minecraft:cutout"},
        )
    fire_states(
        "campfire",
        {"lit=true": "campfire", "coals=true,lit=false": "campfire_coals", "coals=false,lit=false": "campfire_off"},
    )
    write_json(ASSETS / "models/item/campfire.json", {"parent": "minecraft:item/campfire"})
    ring = [
        box([0, 0, 0], [16, 4, 2], "#stone", cull=("down", "east", "north", "west")),
        box([0, 0, 14], [16, 4, 16], "#stone", cull=("down", "east", "south", "west")),
        box([0, 0, 2], [2, 4, 14], "#stone", cull=("down", "west"), faces=("down", "east", "up", "west")),
        box([14, 0, 2], [16, 4, 14], "#stone", cull=("down", "east"), faces=("down", "east", "up", "west")),
    ]
    for name, glowing, flames in (
        ("stone_fireplace", "#lit_log", fire),
        ("stone_fireplace_coals", "#lit_log", []),
        ("stone_fireplace_off", "#log", []),
    ):
        burning = []
        for near, far, inner in ((2, 6, "south"), (10, 14, "north")):
            log = {
                "from": [2, 3, near],
                "to": [14, 7, far],
                "faces": {
                    "down": {"uv": [2, 0, 14, 4], "texture": glowing},
                    "east": {"uv": [0, 4, 4, 8], "texture": "#log"},
                    "north": {"uv": [2, 0, 14, 4], "texture": "#log"},
                    "south": {"uv": [2, 0, 14, 4], "texture": "#log"},
                    "up": {"uv": [2, 0, 14, 4], "texture": "#log"},
                    "west": {"uv": [0, 4, 4, 8], "texture": "#log"},
                },
            }
            log["faces"][inner]["texture"] = glowing
            burning.append(log)
        bed = {
            "from": [5, 0, 2],
            "to": [11, 1, 14],
            "faces": {"up": {"uv": [2, 8, 14, 14], "rotation": 90, "texture": glowing}},
        }
        model(
            name,
            {
                "fire": "minecraft:block/campfire_fire",
                "lit_log": "minecraft:block/campfire_log_lit",
                "log": "minecraft:block/campfire_log",
                "particle": "minecraft:block/cobblestone",
                "stone": "minecraft:block/cobblestone",
            },
            [*ring, *burning, bed, *flames],
            render_type="minecraft:cutout",
        )
    fire_states(
        "stone_fireplace",
        {
            "lit=true": "stone_fireplace",
            "coals=true,lit=false": "stone_fireplace_coals",
            "coals=false,lit=false": "stone_fireplace_off",
        },
    )
    write_json(ASSETS / "models/item/stone_fireplace.json", {"parent": "backcountry:block/stone_fireplace_off"})
    stone = "minecraft:block/cobblestone"
    walls = [([0, 0, 0], [16, 16, 5]), ([0, 0, 11], [16, 16, 16]), ([0, 0, 5], [5, 16, 11]), ([11, 0, 5], [16, 16, 11])]
    model(
        "stone_chimney",
        {"particle": stone, "stone": stone},
        [
            {"from": low, "to": high, "faces": {face: chimney_face(face, low, high) for face in FACES}}
            for low, high in walls
        ],
    )
    write_json(
        ASSETS / "blockstates/stone_chimney.json", {"variants": {"": {"model": "backcountry:block/stone_chimney"}}}
    )
    write_json(ASSETS / "models/item/stone_chimney.json", {"parent": "backcountry:block/stone_chimney"})


def drying_rack():
    wood = {
        "end": "minecraft:block/stripped_spruce_log_top",
        "particle": "minecraft:block/stripped_spruce_log",
        "wood": "minecraft:block/stripped_spruce_log",
    }
    model(
        "drying_rack",
        wood,
        [
            box([1, 0, 7], [3, 13, 9], "#wood", end="#end", cull=("down",)),
            box([13, 0, 7], [15, 13, 9], "#wood", end="#end", cull=("down",)),
            box([0, 13, 7], [16, 15, 9], "#wood", end="#end", along="x", cull=("east", "west")),
        ],
    )
    model(
        "drying_rack_over_fire",
        wood,
        [
            box([-2, -16, 7], [0, 0, 9], "#wood", end="#end"),
            box([-2, 0, 7], [0, 13, 9], "#wood", end="#end"),
            box([16, -16, 7], [18, 0, 9], "#wood", end="#end"),
            box([16, 0, 7], [18, 13, 9], "#wood", end="#end"),
            box([-2, 13, 7], [18, 15, 9], "#wood", end="#end", along="x"),
        ],
    )
    model(
        "drying_rack_legs",
        wood,
        [box([-2, 0, 7], [0, 16, 9], "#wood", end="#end"), box([16, 0, 7], [18, 16, 9], "#wood", end="#end")],
    )
    variants = {}
    for axis, turn in (("x", 0), ("z", 90)):
        for legs in range(3):
            variant = {"model": "backcountry:block/drying_rack" + ("_over_fire" if legs else "")}
            variants[f"axis={axis},legs={legs}"] = variant | ({"y": turn} if turn else {})
    write_json(ASSETS / "blockstates/drying_rack.json", {"variants": variants})
    write_json(ASSETS / "models/item/drying_rack.json", {"parent": "backcountry:block/drying_rack"})


def chimney_face(face, low, high):
    edge = {
        "down": low[1] == 0,
        "up": high[1] == 16,
        "west": low[0] == 0,
        "east": high[0] == 16,
        "north": low[2] == 0,
        "south": high[2] == 16,
    }
    return {"texture": "#stone", "cullface": face} if edge[face] else {"texture": "#stone"}


def fire_states(block, models):
    variants = {}
    for facing, turn in FACINGS.items():
        for state, name in models.items():
            shown = {"model": f"backcountry:block/{name}"}
            variants[f"{state},facing={facing}"] = {**shown, "y": turn} if turn else shown
    write_json(ASSETS / f"blockstates/{block}.json", {"variants": variants})


def woodpile():
    pieces = tomllib.loads(BALANCE.read_text())["firewood"]["pile_pieces"]
    variants = {}
    for count in range(1, pieces + 1):
        elements = []
        for row in range(-(-count // PIECES_A_ROW)):
            width = min(count - row * PIECES_A_ROW, PIECES_A_ROW) * PIECE
            low, high = row * PIECE, row * PIECE + PIECE
            outer, inner = ("#bark", "#split") if row % 2 == 0 else ("#split", "#bark")
            elements.append(
                {
                    "from": [0, low, 0],
                    "to": [16, high, width],
                    "faces": {
                        "down": {"uv": [0, 16 - width, 16, 16], "texture": "#top"}
                        | ({"cullface": "down"} if row == 0 else {}),
                        "east": {"uv": [16 - width, 16 - high, 16, 16 - low], "texture": "#end"},
                        "north": {"uv": [low, 0, high, 16], "rotation": 90, "texture": outer},
                        "south": {"uv": [low, 0, high, 16], "rotation": 90, "texture": inner},
                        "up": {"uv": [0, 0, 16, width], "texture": "#top"},
                        "west": {"uv": [0, 16 - high, width, 16 - low], "texture": "#end"},
                    },
                }
            )
        model(
            f"woodpile_{count}",
            {
                "bark": "minecraft:block/spruce_log",
                "end": "backcountry:block/woodpile_end",
                "particle": "backcountry:block/woodpile_end",
                "split": "minecraft:block/stripped_spruce_log",
                "top": "backcountry:block/woodpile_top",
            },
            elements,
        )
        for axis, turn in (("x", 0), ("z", 90)):
            shown = {"model": f"backcountry:block/woodpile_{count}"}
            variants[f"axis={axis},pieces={count}"] = {**shown, "y": turn} if turn else shown
    write_json(ASSETS / "blockstates/woodpile.json", {"variants": variants})


def food():
    for name, front, lit in (("food_cache", "food_cache_front", None), ("smoker", "smoker_front", "smoker_front_lit")):
        for state, shown in (("", front), ("_lit", lit)):
            if shown:
                write_json(
                    ASSETS / f"models/block/{name}{state}.json",
                    {
                        "parent": "minecraft:block/orientable",
                        "textures": {
                            "front": f"backcountry:block/{shown}",
                            "side": f"backcountry:block/{name}_side",
                            "top": f"backcountry:block/{name}_top",
                        },
                    },
                )
        write_json(ASSETS / f"models/item/{name}.json", {"parent": f"backcountry:block/{name}"})
        write_json(
            ASSETS / f"blockstates/{name}.json",
            {
                "variants": {
                    f"facing={facing}" + (f",lit={on}" if lit else ""): {
                        "model": f"backcountry:block/{name}" + ("_lit" if on == "true" else ""),
                        **({"y": turn} if turn else {}),
                    }
                    for facing, turn in FACINGS.items()
                    for on in (("false", "true") if lit else ("false",))
                }
            },
        )
    cooking_pot()
    for bush in BUSHES:
        for stage in range(4):
            write_json(
                ASSETS / f"models/block/{bush}_stage{stage}.json",
                {
                    "parent": "minecraft:block/cross",
                    "render_type": "minecraft:cutout",
                    "textures": {"cross": f"backcountry:block/{bush}_stage{stage}"},
                },
            )
        write_json(
            ASSETS / f"blockstates/{bush}.json",
            {"variants": {f"age={stage}": {"model": f"backcountry:block/{bush}_stage{stage}"} for stage in range(4)}},
        )
    for stage in FIREWEED_STAGES:
        write_json(
            ASSETS / f"models/block/fireweed_{stage}.json",
            {
                "parent": "minecraft:block/cross",
                "render_type": "minecraft:cutout",
                "textures": {"cross": f"backcountry:block/fireweed_{stage}"},
            },
        )
    write_json(
        ASSETS / "blockstates/fireweed.json",
        {"variants": {f"stage={stage}": {"model": f"backcountry:block/fireweed_{stage}"} for stage in FIREWEED_STAGES}},
    )
    spile = [8, 8, 16]
    for name, dripping in (("birch_tap", []), ("birch_tap_dripping", [box([7, 5, 10], [8, 6, 11], "#sap")])):
        model(
            name,
            {
                "end": "minecraft:block/stripped_birch_log_top",
                "particle": "minecraft:block/stripped_birch_log",
                "sap": "minecraft:block/packed_ice",
                "wood": "minecraft:block/stripped_birch_log",
            },
            turned([box([7, 7, 10], [9, 9, 16], "#wood", end="#end", along="z"), *dripping], -22.5, spile, "x"),
        )
    write_json(
        ASSETS / "blockstates/birch_tap.json",
        {
            "variants": {
                f"facing={facing},sap={sap}": {
                    "model": "backcountry:block/birch_tap" + ("_dripping" if sap else ""),
                    **({"y": turn} if turn else {}),
                }
                for facing, turn in FACINGS.items()
                for sap in range(9)
            }
        },
    )
    write_json(
        ASSETS / "models/block/dead_spruce_log.json",
        {
            "parent": "minecraft:block/cube_column",
            "textures": {"end": "backcountry:block/dead_spruce_log_top", "side": "backcountry:block/dead_spruce_log"},
        },
    )
    write_json(
        ASSETS / "models/block/dead_spruce_log_horizontal.json",
        {
            "parent": "minecraft:block/cube_column_horizontal",
            "textures": {"end": "backcountry:block/dead_spruce_log_top", "side": "backcountry:block/dead_spruce_log"},
        },
    )
    write_json(
        ASSETS / "blockstates/dead_spruce_log.json",
        {
            "variants": {
                "axis=x": {"model": "backcountry:block/dead_spruce_log_horizontal", "x": 90, "y": 90},
                "axis=y": {"model": "backcountry:block/dead_spruce_log"},
                "axis=z": {"model": "backcountry:block/dead_spruce_log_horizontal", "x": 90},
            }
        },
    )
    write_json(ASSETS / "models/item/dead_spruce_log.json", {"parent": "backcountry:block/dead_spruce_log"})


def cooking_pot():
    def standing(base):
        pot = box([3, base + 2, 3], [13, base + 10, 13], "#side", faces=("east", "north", "south", "up", "west"))
        for face in ("east", "north", "south", "west"):
            pot["faces"][face]["uv"] = [3, 0, 13, 8]
        pot["faces"]["up"]["texture"] = "#lid"
        knob = box([7, base + 10, 7], [9, base + 11, 9], "#lid", faces=("east", "north", "south", "up", "west"))
        for face in ("east", "north", "south", "west"):
            knob["faces"][face]["uv"] = [3, 3, 5, 4]
        legs = [
            box([x, base, z], [x + 1, base + 2, z + 1], "#side", faces=("east", "north", "south", "west"))
            for x in (3, 12)
            for z in (3, 12)
        ]
        return [pot, knob, *legs]

    textures = {
        "lid": "backcountry:block/cooking_pot_lid",
        "particle": "minecraft:block/cauldron_side",
        "side": "minecraft:block/cauldron_side",
    }
    model("cooking_pot", textures, standing(-9))
    write_json(
        ASSETS / "models/item/cooking_pot.json",
        {"parent": "minecraft:block/block", "textures": textures, "elements": standing(0)},
    )
    write_json(ASSETS / "blockstates/cooking_pot.json", {"variants": {"": {"model": "backcountry:block/cooking_pot"}}})


def hunting():
    for bow in ("light_hunting_bow", "heavy_hunting_bow"):
        write_json(
            ASSETS / f"models/item/{bow}.json",
            {
                "parent": "minecraft:item/bow",
                "textures": {"layer0": f"backcountry:item/{bow}"},
                "overrides": [
                    {"predicate": {"pulling": 1}, "model": f"backcountry:item/{bow}_pulling_0"},
                    {"predicate": {"pulling": 1, "pull": 0.65}, "model": f"backcountry:item/{bow}_pulling_1"},
                    {"predicate": {"pulling": 1, "pull": 0.9}, "model": f"backcountry:item/{bow}_pulling_2"},
                ],
            },
        )
        for stage in range(3):
            write_json(
                ASSETS / f"models/item/{bow}_pulling_{stage}.json",
                {"parent": "minecraft:item/bow", "textures": {"layer0": f"backcountry:item/{bow}_pulling_{stage}"}},
            )
    model(
        "blood",
        {"blood": "backcountry:block/blood", "particle": "backcountry:block/blood"},
        [{"from": [0, 0.1, 0], "to": [16, 0.1, 16], "faces": {"up": {"texture": "#blood"}}}],
        render_type="minecraft:cutout",
    )
    body = {
        "from": [2, 0, 4],
        "to": [13, 4, 12],
        "faces": {
            "east": {"uv": [0, 0, 8, 4], "texture": "#fur"},
            "north": {"uv": [0, 8, 11, 12], "texture": "#fur"},
            "south": {"uv": [0, 12, 11, 16], "texture": "#fur"},
            "up": {"uv": [0, 0, 11, 8], "texture": "#fur"},
            "west": {"uv": [0, 0, 8, 4], "texture": "#fur"},
        },
    }
    head = {
        "from": [13, 1, 6],
        "to": [16, 4, 10],
        "faces": {
            "east": {"uv": [11, 7, 15, 10], "texture": "#fur"},
            "north": {"uv": [11, 0, 14, 3], "texture": "#fur"},
            "south": {"uv": [11, 0, 14, 3], "texture": "#fur"},
            "up": {"uv": [11, 3, 14, 7], "texture": "#fur"},
        },
    }
    legs = plane([5, 1, 12], [11, 1, 15], "#fur", [11, 10, 14, 16])
    for face in legs["faces"].values():
        face["rotation"] = 90
    model(
        "carcass",
        {"fur": "backcountry:block/carcass", "particle": "backcountry:block/carcass"},
        [body, head, legs],
        render_type="minecraft:cutout",
    )
    for name in ("blood", "carcass"):
        write_json(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"backcountry:block/{name}"}}})
    sign()


def sign():
    marks = {f"track_{kind}": "minecraft:translucent" for kind in TRACKS} | {
        f"droppings_{group}": "minecraft:cutout" for group in set(TRACKS.values())
    }
    for mark, render in marks.items():
        for snow in range(SNOW_LAYERS + 1):
            top = snow * SNOW_LAYER
            elements = [box([0, 0, 0], [16, top, 16], "#snow", cull=("down",))] if snow else []
            elements.append(
                {"from": [0, top + ON_TOP, 0], "to": [16, top + ON_TOP, 16], "faces": {"up": {"texture": "#mark"}}}
            )
            model(
                f"{mark}_{snow}",
                {
                    "mark": f"backcountry:block/{mark}",
                    "snow": "minecraft:block/snow",
                    "particle": "minecraft:block/snow" if snow else f"backcountry:block/{mark}",
                },
                elements,
                render_type=render,
            )
    for block, mark in (
        ("tracks", lambda kind: f"track_{kind}"),
        ("droppings", lambda kind: f"droppings_{TRACKS[kind]}"),
    ):
        variants = {}
        for kind in TRACKS:
            for facing, turn in FACINGS.items():
                for snow in range(SNOW_LAYERS + 1):
                    shown = {"model": f"backcountry:block/{mark(kind)}_{snow}"}
                    variants[f"facing={facing},kind={kind},snow={snow}"] = {**shown, "y": turn} if turn else shown
        write_json(ASSETS / f"blockstates/{block}.json", {"variants": variants})


def catch(low, high):
    width, height, depth = (stop - start for start, stop in zip(low, high, strict=True))
    sizes = {"down": (width, depth), "up": (width, depth), "north": (width, height), "south": (width, height)}
    return {
        "from": low,
        "to": high,
        "faces": {
            face: {"uv": [0, 0, *sizes.get(face, (depth, height))], "texture": "#fur"}
            for face in ("east", "north", "south", "up", "west")
        },
    }


def traps():
    def frame(left, right, height):
        return [
            box([left, 0, 8], [left + 1, height, 9], "#wood", end="#end", cull=("down",)),
            box([right - 1, 0, 8], [right, height, 9], "#wood", end="#end", cull=("down",)),
            box(
                [left + 1, height, 8],
                [right - 1, height + 1, 9],
                "#wood",
                along="x",
                faces=("down", "north", "south", "up"),
            ),
        ]

    small = frame(4, 12, 7)
    large = frame(2, 14, 10)
    shapes = {
        "small_snare": (
            [*small, plane([5, 1, 8.5], [11, 7, 8.5], "#small_snare")],
            [*small, plane([7, 3, 8.5], [9, 7, 8.5], "#sprung_snare"), catch([5, 0, 6], [11, 3, 11])],
        ),
        "large_snare": (
            [*large, plane([3, 2, 8.5], [13, 10, 8.5], "#large_snare")],
            [*large, plane([7, 4, 8.5], [9, 10, 8.5], "#sprung_snare"), catch([4, 0, 5], [12, 4, 12])],
        ),
        "deadfall": (
            [
                box([7, 0, 3], [8, 6, 4], "#wood", end="#end", cull=("down",)),
                *turned([box([1, 6, 1], [15, 8, 15], "#stone")], 22.5, [8, 6, 2], "x"),
            ],
            [box([1, 0, 1], [15, 2, 15], "#stone", cull=("down",)), catch([6, 0, 15], [10, 1, 16])],
        ),
        "mouse_trap": (
            [box([5, 0, 3], [11, 1, 13], "#mouse_trap", cull=("down",))],
            [box([5, 0, 3], [11, 1, 13], "#mouse_trap_sprung", cull=("down",))],
        ),
        "gill_net": ([plane([0, 0, 8], [16, 16, 8], "#net")], [plane([0, 0, 8], [16, 16, 8], "#net_caught")]),
        "tip_up": (
            [
                box([0, 0, 7], [16, 1, 9], "#wood", along="x", end="#end"),
                box([7, 1, 0], [9, 2, 16], "#wood", along="z", end="#end"),
                *turned([plane([8, 2, 8], [15, 14, 8], "#flag")], -45, [8, 2, 8], "z"),
            ],
            [
                box([0, 0, 7], [16, 1, 9], "#wood", along="x", end="#end"),
                box([7, 1, 0], [9, 2, 16], "#wood", along="z", end="#end"),
                plane([8, 2, 8], [15, 14, 8], "#flag"),
            ],
        ),
    }
    textures = {
        "end": "minecraft:block/stripped_spruce_log_top",
        "flag": "backcountry:block/tip_up",
        "fur": "backcountry:block/carcass",
        "large_snare": "backcountry:block/large_snare",
        "mouse_trap": "backcountry:block/mouse_trap",
        "mouse_trap_sprung": "backcountry:block/mouse_trap_sprung",
        "net": "backcountry:block/gill_net",
        "net_caught": "backcountry:block/gill_net_caught",
        "particle": "minecraft:block/stripped_spruce_log",
        "small_snare": "backcountry:block/small_snare",
        "sprung_snare": "backcountry:block/sprung_snare",
        "stone": "minecraft:block/stone",
        "wood": "minecraft:block/stripped_spruce_log",
    }
    for name, (set_shape, sprung_shape) in shapes.items():
        for state, elements in (("", set_shape), ("_sprung", sprung_shape)):
            model(f"{name}{state}", textures, elements, render_type="minecraft:cutout")
        write_json(
            ASSETS / f"blockstates/{name}.json",
            {
                "variants": {
                    f"facing={facing},sprung={sprung}": {"model": f"backcountry:block/{name}{state}"}
                    | ({"y": turn} if turn else {})
                    for facing, turn in FACINGS.items()
                    for sprung, state in (("false", ""), ("true", "_sprung"))
                }
            },
        )
    write_json(ASSETS / "models/item/deadfall.json", {"parent": "backcountry:block/deadfall"})
    write_json(
        ASSETS / "models/item/gill_net.json",
        {"parent": "minecraft:item/generated", "textures": {"layer0": "backcountry:block/gill_net"}},
    )


def sounds():
    phase = "2*PI*(95*t-8*log(cosh(1.5*(t-3.5))))"
    buzz = f"(sin({phase})+0.5*sin(2*{phase})+0.33*sin(3*{phase})+0.25*sin(4*{phase}))"
    drone = f"0.3*{buzz}*(0.8+0.2*sin(2*PI*24*t))*exp(-pow((t-3.5)/2.2,2))*min(1,(7-t)*2)"
    synthesized = {
        "floatplane": (drone, 7),
        "loon": ("0.5*sin(2*PI*(620*t+70*t*t+6*sin(2*PI*5*t)))*min(1,t*4)*min(1,(2.4-t)*2)", 2.4),
    }
    for name, (wave, seconds) in synthesized.items():
        synthesize(ASSETS / f"sounds/{name}.ogg", wave, seconds)


def synthesize(target, wave, seconds):
    target.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(
        [
            "ffmpeg",
            "-loglevel",
            "error",
            "-y",
            "-f",
            "lavfi",
            "-i",
            f"aevalsrc='{wave}':s=22050:d={seconds}",
            "-ac",
            "1",
            "-c:a",
            "libvorbis",
            "-fflags",
            "+bitexact",
            "-flags:a",
            "+bitexact",
            str(target),
        ],
        check=True,
    )


def lights():
    for light in range(1, BRIGHTEST + 1):
        write_json(
            ASSETS / f"dynamiclights/item/headlamp_{light}.json",
            {
                "match": {"items": "backcountry:headlamp", "components": {"backcountry:light": light}},
                "luminance": light,
            },
        )


def shaders():
    shader = tomllib.loads((SHADERPACKS / "complementary-reimagined.pw.toml").read_text())["filename"]
    patches = tomllib.loads(PATCHER.read_text())["filename"].split("-")[1]
    pack = f"{shader.removesuffix('.zip')} + EuphoriaPatches_{patches}"
    IRIS.write_text(f"disableUpdateMessage=true\nenableShaders=true\nshaderPack={pack}\n")
    for stale in SHADERPACKS.glob("*.txt"):
        stale.unlink()
    sky = tomllib.loads(BALANCE.read_text())["sky"]
    options = tomllib.loads(SHADER_OPTIONS.read_text()) | {
        "CLOUD_ALT1": str(sky["cloud_height"]),
        "CLOUD_ALT2": str(sky["cloud_height"] + CLOUD_LAYERS_APART),
        "MOON_PHASE_DARK": f"{sky['moon_new']:.2f}",
        "MOON_PHASE_FULL": f"{sky['moon_full']:.2f}",
        "MOON_PHASE_PARTIAL": f"{sky['moon_partial']:.2f}",
    }
    (SHADERPACKS / f"{pack}.txt").write_text("".join(f"{key}={value}\n" for key, value in sorted(options.items())))


def resource_packs():
    files = [f"file/{tomllib.loads(meta.read_text())['filename']}" for meta in sorted(RESOURCEPACKS.glob("*.pw.toml"))]
    line = "resourcePacks:" + json.dumps([*BUILT_IN_PACKS, *files], separators=(",", ":"))
    options = [entry for entry in DEFAULT_OPTIONS.read_text().splitlines() if not entry.startswith("resourcePacks:")]
    DEFAULT_OPTIONS.write_text("\n".join(sorted([*options, line], key=lambda entry: entry.split(":", 1)[0])) + "\n")


def loaded_after():
    metadata = tomllib.loads(re.sub(r"\$\{(\w+)\}", r"\1", MOD_METADATA.read_text()))
    dependencies = metadata["dependencies"]["mod_id"]
    return {dependency["modId"] for dependency in dependencies if dependency["ordering"] == "AFTER"}


def mod_ids(path):
    with zipfile.ZipFile(path) as archive:
        try:
            metadata = tomllib.loads(archive.read("META-INF/neoforge.mods.toml").decode())
        except KeyError:
            return set()
    return {mod["modId"] for mod in metadata.get("mods", [])}


def replacements(jar, assetless):
    written = sorted(
        path.relative_to(OUT).as_posix()
        for path in (OUT / "assets").rglob("*")
        if path.is_file() and path.relative_to(OUT).parts[1] != OWN and path not in assetless
    )
    vanilla = set(jar.namelist())
    after = loaded_after()
    mods, packs = [], []
    for folder, meta, path in instance.downloaded("client", {"mods", "resourcepacks"}):
        with zipfile.ZipFile(path) as archive:
            names = set(archive.namelist())
        if folder == "mods":
            mods.append((meta["filename"], path, names))
        else:
            packs.append((meta["filename"], {name for name in names if name.startswith("assets/")}))
    for written_file in written:
        file = written_file.removesuffix(".mcmeta") if written_file.endswith(".png.mcmeta") else written_file
        _, namespace, inside = file.split("/", 2)
        what = f"replacing {namespace}:{inside} failed"
        holders = [(name, path) for name, path, names in mods if file in names]
        if not holders and file not in vanilla:
            owners = ["Minecraft"] if namespace == "minecraft" else []
            owners += [name for name, _, names in mods if any(n.startswith(f"assets/{namespace}/") for n in names)]
            why = f"no {file} in {', '.join(owners)}" if owners else f"no mod in the pack has the namespace {namespace}"
            sys.exit(f"{what}: {why}")
        for name, path in holders:
            ids = mod_ids(path)
            if not ids & after:
                sys.exit(
                    f"{what}: Backcountry does not load after {name}, whose file would win; "
                    f"give {' or '.join(sorted(ids)) or name} ordering AFTER in {MOD_METADATA.relative_to(ROOT)}"
                )
        for name, files in packs:
            if file in files:
                sys.exit(f"{what}: the resource pack {name} draws over it")


def test_room():
    blocks = [
        {"pos": [x, y, z], "state": 0} for x in range(TEST_ROOM) for y in range(TEST_ROOM) for z in range(TEST_ROOM)
    ]
    nbt.write(
        DEV / "data/backcountry/structure/empty.nbt",
        {
            "DataVersion": DATA_VERSION,
            "blocks": blocks,
            "entities": [],
            "palette": [{"Name": "minecraft:air"}],
            "size": [TEST_ROOM, TEST_ROOM, TEST_ROOM],
        },
    )


def discord_icon():
    DISCORD_ICON.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(
        ["magick", str(ICON), "-filter", "point", "-resize", "3200%", "-strip", f"PNG32:{DISCORD_ICON}"], check=True
    )


def main():
    source = tomllib.loads(SOURCE.read_text())
    shutil.rmtree(OUT, ignore_errors=True)
    shutil.rmtree(DEV, ignore_errors=True)
    test_room()
    with vanilla_jar() as jar:
        with tempfile.TemporaryDirectory() as folder:
            textures(source, jar, Path(folder))
        campfire(jar)
        blocks()
        food()
        hunting()
        arulaaq()
        traps()
        sounds()
        woodpile()
        ground_cover()
        lights()
        replacements(jar, bird_feeder())
    discord_icon()
    shaders()
    resource_packs()


main()
