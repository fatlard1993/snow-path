# Development

For what the mod is and how it plays, see [README.md](README.md).

## Building and testing

```
./gradlew build
mc-test --full snow-path
```

Compiles against Pandorical's working tree as a subproject. The tests are server gametests (`./gradlew runGameTest`). `./gradlew runClientGameTest -Ppictures` retakes the readme's screenshots through `Showcase`; run `mc-shots` over them before they are committed. Version targets live in `gradle.properties`.

## How it works

- `SnowPathBlock` is a plain block of a path's shape, not vanilla's `PathBlock`, which turns back into its base block under anything solid.
- **Snow stays off** by the tag `cannot_support_snow_layer`. The block is also in `blocks_motion_no_leaves`: the heightmaps go by that tag, and without it rain, mobs and mods looking for the ground find whatever is under the path.
- `ShovelPaths` runs vanilla's own `BlockTransformer` with a rule of ours from `UseBlockCallback`, for anything in the `shovels` tag. The game's shovel rules are one data file, which only one mod can replace. A client with only Pandorical does not know the click did anything, so the server swings the arm, plays the sound to everyone, and ignores the other hand's click that follows in the same tick.
- Sneaking is `ShovelPaths.cut`, which behaves as Dirt Slab's shovel does. It is here rather than there so that the slab works without Dirt Slab.
- `SnowyVillages` adds a rule to every piece in the `village/snowy/` pools as the server starts, before any world is generated. It is added to the pieces because vanilla's street rules are one list shared with taiga villages. It runs after the pieces' own rules, so streets still cross water on planks, and after other mods have added their buildings to the pools.

## The art

```
python3 generate_textures.py
```

Writes the two textures and the icon out of vanilla's own textures. Needs the Minecraft jar one build leaves in Loom's cache.

## Tests

- `ShovelTests`: every shovel there is, the clicks that must do nothing, the other hand, sneaking, the slab's recipe, and what the path and slab drop.
- `SnowfallTests`: a path beside a snow block under the same snowfall, the heightmaps, and a block put on the path and taken off.
- `VillageTests`: a snowy village, an abandoned one, a taiga one and a plains one, each laid whole by the game's generator, and their paths counted.
