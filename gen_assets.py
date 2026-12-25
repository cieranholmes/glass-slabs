"""Writes the models, blockstates, names, loot, recipes, tags and shape map into the folder given as argument 1."""
import json, sys
from pathlib import Path

OUT = Path(sys.argv[1])
COLORS = "white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split()
GLASS = ["glass", "tinted_glass"] + [c + "_stained_glass" for c in COLORS]
AXIS = {"west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1)}


def write(path, data):
    f = OUT / path
    f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text(json.dumps(data, indent=1), encoding="utf-8")


def half(side):
    """Cells of the half block on a side. Cell (x, y, z) is bit x + 2y + 4z, as in GlassShape.java."""
    axis, end = AXIS[side]
    return sum(1 << i for i in range(8) if (i >> axis & 1) == end)


TURN = ["north", "east", "south", "west"]


def stairs(facing, top, shape):
    i = TURN.index(facing)
    back, left, right = half(facing), half(TURN[i - 1]), half(TURN[(i + 1) % 4])
    step = {"straight": back, "inner_left": back | left, "inner_right": back | right,
            "outer_left": back & left, "outer_right": back & right}[shape]
    return step | half("up" if top else "down")


def step(facing, kind):
    bottom, top = half("down") & half(facing), half("up") & half(facing)
    opposite = half("down") & half(TURN[TURN.index(facing) - 2])
    return {"bottom": bottom, "top": top, "double": top | opposite}[kind]


# For each face: the world axes along the texture's u and v, and whether each runs backwards.
UV = {"north": (0, True, 1, True), "south": (0, False, 1, True), "west": (2, False, 1, True),
      "east": (2, True, 1, True), "up": (0, False, 2, False), "down": (0, False, 2, True)}


def surface_quads(cells):
    """Splits one flat surface, a set of 8-pixel cells (a, b), into (a0, b0, a1, b1, shift_a, shift_b).

    Works in 4-pixel patches. A patch at an edge that ends in the middle of the block takes its texture from
    8 pixels further out, which is the texture's own border; the same goes for an inside corner, which needs
    the texture's corner dot. Patches with the same shift are merged."""
    shifts = {}
    for pa in range(4):
        for pb in range(4):
            a, b = pa // 2, pb // 2
            if (a, b) not in cells:
                continue
            inner_a, inner_b = pa in (1, 2), pb in (1, 2)
            on_a, on_b = (1 - a, b) in cells, (a, 1 - b) in cells
            dot = inner_a and inner_b and on_a and on_b and (1 - a, 1 - b) not in cells
            shifts[pa, pb] = (((8, -8)[a] if inner_a and (not on_a or dot) else 0),
                              ((8, -8)[b] if inner_b and (not on_b or dot) else 0))
    while shifts:
        (pa, pb), shift = min(shifts.items())
        a1, b1 = pa + 1, pb + 1
        while shifts.get((a1, pb)) == shift:
            a1 += 1
        while all(shifts.get((i, b1)) == shift for i in range(pa, a1)):
            b1 += 1
        for i in range(pa, a1):
            for j in range(pb, b1):
                del shifts[i, j]
        yield (pa * 4, pb * 4, a1 * 4, b1 * 4, *shift)


def template(shape):
    filled = lambda cell: shape >> (cell[0] + 2 * cell[1] + 4 * cell[2]) & 1
    elements = []
    for face, (normal, end) in AXIS.items():
        u, flip_u, v, flip_v = UV[face]
        for layer in (0, 1):
            cells = set()
            for a in (0, 1):
                for b in (0, 1):
                    cell = [0, 0, 0]
                    cell[normal], cell[u], cell[v] = layer, a, b
                    front = list(cell)
                    front[normal] = 1 - layer
                    if filled(cell) and (layer == end or not filled(front)):
                        cells.add((a, b))
            plane = 8 * (layer + end)
            for a0, b0, a1, b1, sa, sb in surface_quads(cells):
                lo, hi = [plane] * 3, [plane] * 3
                lo[u], hi[u], lo[v], hi[v] = a0, a1, b0, b1
                span = lambda x0, x1, s, flip: (16 - x1 - s, 16 - x0 - s) if flip else (x0 + s, x1 + s)
                (u0, u1), (v0, v1) = span(a0, a1, sa, flip_u), span(b0, b1, sb, flip_v)
                data = {"uv": [u0, v0, u1, v1], "texture": "#glass"}
                if layer == end:
                    data["cullface"] = face
                elements.append({"from": lo, "to": hi, "faces": {face: data}})
    return {"parent": "block/block", "textures": {"particle": "#glass"}, "elements": elements}


STAIRS = {f"facing={f},half={h},shape={s}": stairs(f, h == "top", s) for f in TURN for h in ("bottom", "top")
          for s in ("straight", "inner_left", "inner_right", "outer_left", "outer_right")}
STEPS = {f"facing={f},type={t}": step(f, t) for f in TURN for t in ("bottom", "top", "double")}
SHAPES = sorted({half(side) for side in AXIS} | set(STAIRS.values()) | set(STEPS.values()))
for shape in SHAPES:
    write(f"assets/glassslabs/models/block/template/{shape}.json", template(shape))

# Item poses: vertical slabs and steps as in Clutter No More, stairs as in vanilla.
VERTICAL_POSE = {
    "firstperson_righthand": {"rotation": [0, -45, 0], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, -45, 0], "scale": [0.4, 0.4, 0.4]},
    "gui": {"rotation": [30, -135, 0], "translation": [-1.75, 0, 0], "scale": [0.625, 0.625, 0.625]}}
STAIRS_POSE = {
    "gui": {"rotation": [30, 135, 0], "scale": [0.625, 0.625, 0.625]},
    "head": {"rotation": [0, -90, 0]},
    "thirdperson_lefthand": {"rotation": [75, -135, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]}}

lang, shape_map, ids = {}, {}, []
for glass in GLASS:
    slab, vertical, stair, quarter = f"{glass}_slab", f"vertical_{glass}_slab", f"{glass}_stairs", f"{glass}_step"
    pieces = [f"glassslabs:{piece}" for piece in (slab, vertical, stair, quarter)]
    ids += pieces
    title = " ".join(w.capitalize() for w in glass.split("_"))
    lang[f"block.glassslabs.{slab}"] = f"{title} Slab"
    lang[f"block.glassslabs.{vertical}"] = f"Vertical {title} Slab"
    lang[f"block.glassslabs.{stair}"] = f"{title} Stairs"
    lang[f"block.glassslabs.{quarter}"] = f"{title} Step"
    shape_map[f"minecraft:{glass}"] = pieces

    render = "minecraft:cutout" if glass == "glass" else "minecraft:translucent"
    model = lambda part: f"glassslabs:block/{glass}_{part}"
    for part in SHAPES:
        write(f"assets/glassslabs/models/block/{glass}_{part}.json", {
            "parent": f"glassslabs:block/template/{part}", "render_type": render,
            "textures": {"glass": f"minecraft:block/{glass}"}})
    write(f"assets/glassslabs/models/block/{glass}_double.json",
          {"parent": f"minecraft:block/{glass}", "render_type": render})
    write(f"assets/glassslabs/blockstates/{slab}.json", {"variants": {
        f"type={t}": {"model": model(p)} for t, p in (("bottom", half("down")), ("top", half("up")), ("double", "double"))}})
    write(f"assets/glassslabs/blockstates/{vertical}.json", {"variants": {
        f"double={str(d).lower()},facing={f}": {"model": model("double" if d else half(f))}
        for f in ("north", "east", "south", "west") for d in (False, True)}})
    write(f"assets/glassslabs/models/item/{slab}.json", {"parent": model(half("down"))})
    write(f"assets/glassslabs/models/item/{vertical}.json", {"parent": model(half("north")), "display": VERTICAL_POSE})
    write(f"assets/glassslabs/blockstates/{stair}.json", {"variants": {k: {"model": model(p)} for k, p in STAIRS.items()}})
    write(f"assets/glassslabs/models/item/{stair}.json",
          {"parent": model(stairs("east", False, "straight")), "display": STAIRS_POSE})
    write(f"assets/glassslabs/blockstates/{quarter}.json", {"variants": {k: {"model": model(p)} for k, p in STEPS.items()}})
    write(f"assets/glassslabs/models/item/{quarter}.json", {"parent": model(step("north", "bottom")), "display": VERTICAL_POSE})

    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
        {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    for block, double in ((slab, {"type": "double"}), (vertical, {"double": "true"}), (stair, None),
                          (quarter, {"type": "double"})):
        write(f"data/glassslabs/loot_table/blocks/{block}.json", {"type": "minecraft:block", "pools": [{
            "rolls": 1,
            "conditions": [{"condition": "minecraft:survives_explosion"} if glass == "tinted_glass" else silk],
            "entries": [{"type": "minecraft:item", "name": f"glassslabs:{block}", "functions": [] if double is None else [{
                "function": "minecraft:set_count", "count": 2, "conditions": [{
                    "condition": "minecraft:block_state_property", "block": f"glassslabs:{block}",
                    "properties": double}]}]}]}]})
    # Only used without Clutter No More, which removes recipes that make a shape.
    write(f"data/glassslabs/recipe/{slab}.json", {"type": "minecraft:crafting_shaped", "category": "building",
          "pattern": ["###"], "key": {"#": {"item": f"minecraft:{glass}"}},
          "result": {"id": f"glassslabs:{slab}", "count": 6}})
    write(f"data/glassslabs/recipe/{vertical}.json", {"type": "minecraft:crafting_shaped", "category": "building",
          "pattern": ["#", "#", "#"], "key": {"#": {"item": f"glassslabs:{slab}"}},
          "result": {"id": f"glassslabs:{vertical}", "count": 3}})
    write(f"data/glassslabs/recipe/{slab}_from_vertical.json", {"type": "minecraft:crafting_shapeless",
          "category": "building", "ingredients": [{"item": f"glassslabs:{vertical}"}],
          "result": {"id": f"glassslabs:{slab}", "count": 1}})

    write(f"data/glassslabs/recipe/{stair}.json", {"type": "minecraft:crafting_shaped", "category": "building",
          "pattern": ["#  ", "## ", "###"], "key": {"#": {"item": f"minecraft:{glass}"}},
          "result": {"id": f"glassslabs:{stair}", "count": 4}})
    write(f"data/glassslabs/recipe/{quarter}.json", {"type": "minecraft:crafting_shaped", "category": "building",
          "pattern": ["###"], "key": {"#": {"item": f"glassslabs:{slab}"}},
          "result": {"id": f"glassslabs:{quarter}", "count": 6}})

write("assets/glassslabs/lang/en_us.json", lang)
write("data/glassslabs/shape_map/glassslabs.json", {"priority": 600, "add": shape_map})
vertical_slabs = [i for i in ids if ":vertical_" in i]
stair_ids = [i for i in ids if i.endswith("_stairs")]
steps = [i for i in ids if i.endswith("_step")]
slabs = [i for i in ids if i not in vertical_slabs + stair_ids + steps]
write("data/minecraft/tags/block/impermeable.json", {"values": ids})
for kind in ("block", "item"):
    write(f"data/minecraft/tags/{kind}/slabs.json", {"values": slabs})
    write(f"data/minecraft/tags/{kind}/stairs.json", {"values": stair_ids})
    write(f"data/clutternomore/tags/{kind}/vertical_slabs.json", {"values": vertical_slabs})
    write(f"data/clutternomore/tags/{kind}/steps.json", {"values": steps})
