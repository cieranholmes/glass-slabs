# Glass Slabs, Stairs and Steps

A Minecraft 1.21.1 NeoForge mod. It adds horizontal slabs, vertical slabs, stairs and steps for all 18 vanilla glass blocks: plain, tinted and the 16 stained colours.

## Features

- **Connected textures.** With [Continuity](https://modrinth.com/mod/continuity), slabs, stairs, steps and full glass blocks of the same colour join into one surface. The border follows the real outline of the glass. The mod has no connected-texture files of its own: the pieces use the glass rules of your resource pack.
- **Clutter No More.** With [Clutter No More](https://modrinth.com/mod/clutternomore), the pieces are shapes of the glass block. Hold a glass block, hold Left Alt, then scroll. Clutter No More removes the crafting recipes, because you do not need them.
- **Normal block behaviour.** You can waterlog the pieces. Tinted pieces block light. Stained pieces colour beacon beams. Glass stairs make corners with other stairs.
- **Steps.** A step is half a slab: a quarter block along one side. It has the same shapes and placement as the steps in Clutter No More. Two steps in one block make a small staircase.

Both mods are optional. Without Clutter No More, you craft the pieces. Without Continuity, the textures do not connect.

## Known limits

- Vanilla glass only. Glass from other mods is not included.
- Where a full glass block meets a slab, a step or the low side of a stair, one border line shows at the step.
- If you remove the mod, placed slabs, stairs and steps disappear.
- Version 1.2.0 has not been tested with shaders.

## Build

There is no Gradle project. `build.sh` compiles against the libraries that Prism Launcher has already downloaded.

You need:

- Windows with Git Bash and Python 3
- Eclipse Adoptium JDK 21.0.11.10 in the default folder (change `J` in `build.sh` for a different JDK)
- A Prism Launcher instance with Minecraft 1.21.1 and NeoForge 21.1.268, started at least one time
- Sodium for NeoForge in the `mods` folder of that instance

Clone this repository into the `minecraft` folder of the instance, next to `mods`. Then run this from inside the repository folder:

```sh
sh build.sh           # writes the jar to ../mods
sh build.sh <folder>  # writes the jar to a different folder
```

## Source layout

| Path | Contents |
| --- | --- |
| `src/glassslabs/GlassPiece.java` | Shared behaviour: hidden faces, light, water, appearance |
| `src/glassslabs/HorizontalGlassSlab.java`, `VerticalGlassSlab.java`, `GlassStairs.java`, `GlassStep.java` | The four block types |
| `src/glassslabs/GlassShape.java` | The space a piece fills, as eight half-size cells |
| `src/glassslabs/GlassSurface.java` | Finds where a glass surface continues into the next block |
| `src/glassslabs/mixin/` | Hooks into Continuity and vanilla stairs |
| `gen_assets.py` | Writes all models, block states, names, loot tables, recipes and tags at build time |

The blocks are not vanilla `SlabBlock` or `StairBlock` classes. This is deliberate: Clutter No More and Vertical Slab Compat make their own extra blocks from those classes, which would add duplicates.

## License

[MIT](LICENSE)
