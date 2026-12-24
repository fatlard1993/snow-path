# Snow Path

<a href="https://fatlard1993.github.io/ender-index/mod/github/fatlard1993/snow-path"><img src="https://fatlard1993.github.io/ender-index/badge.svg" alt="Get it on ender index"></a>

A path you flatten into snow with a shovel, that falling snow never covers. Snowy villages have their streets of it.

![A snowy village, its streets of packed blue-grey snow path clear between the snow-covered ground and houses](screenshots/village.jpg)

## Making one

Right-click a snow block with any shovel, with nothing on top of it, as you would make a dirt path from grass.

![A path winding across a field of snow, the snow lying deep on both sides and none on the path](screenshots/path.jpg)

- **Snow never settles on it**, however long it falls, and a snow layer can't be put on it by hand.
- **It stays a path.** A dirt path turns back to dirt under a block; this one is still there when the block is taken away.
- **Dug up**, it gives four snowballs as a snow block does, or the snow block itself with Silk Touch.

## Slabs

Three Snow Paths in a row craft six **Snow Path Slabs**, for a path that climbs without a jump. A shovel cuts them in place too, as it does the slabs of [Dirt Slab](https://github.com/fatlard1993/dirt-slab):

- **Sneak and right-click a path**, or two slabs in one block, and it becomes one slab, the other half dropped beside it.
- **Sneak and right-click a single slab** to move it between the bottom and top of its block.

Snow never settles on a slab either. Dug up, each gives two snowballs, or itself with Silk Touch.

## Snowy villages

The streets of snowy villages are Snow Path in place of dirt path, abandoned villages included. Villages in taiga and everywhere else keep theirs.

Only villages in places nobody has been to yet: the ones already in your world keep the paths they have.

## For server owners

Snow Path goes on the server only, with [Fabric API](https://modrinth.com/mod/fabric-api), and **[Pandorical](https://github.com/fatlard1993/pandorical) is required there and on every player's client**: the path is a new block, and a client without Pandorical has no entry for it.

Buildings other mods add to snowy villages have their dirt paths changed too, so that they match the street.

### Development

Building, the art and the tests are in [DEVELOPMENT.md](DEVELOPMENT.md).

### License

MIT, see [LICENSE](LICENSE).
