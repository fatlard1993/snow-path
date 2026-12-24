package justfatlard.snow_path;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;

/** A path and bare ground beside it, under the same snowfall. */
public class SnowfallTests {

	private static final BlockPos PATH = new BlockPos(2, 2, 2);
	private static final BlockPos SLAB = new BlockPos(3, 2, 5);
	private static final BlockPos GROUND = new BlockPos(5, 2, 2);

	@GameTest(maxTicks = 200, skyAccess = true)
	public void snowNeverSettles(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var server = level.getServer();
		BlockPos path = helper.absolutePos(PATH), ground = helper.absolutePos(GROUND);
		helper.setBlock(PATH, SnowPath.SNOW_PATH);
		helper.setBlock(GROUND, Blocks.SNOW_BLOCK);
		var source = server.createCommandSourceStack().withLevel(level).withSuppressedOutput();
		server.getCommands().performPrefixedCommand(source, "fillbiome %d %d %d %d %d %d minecraft:snowy_plains".formatted(
			path.getX() - 4, path.getY() - 4, path.getZ() - 4, ground.getX() + 4, path.getY() + 8, ground.getZ() + 4));
		int deep = level.getGameRules().get(GameRules.MAX_SNOW_ACCUMULATION_HEIGHT);
		level.getGameRules().set(GameRules.MAX_SNOW_ACCUMULATION_HEIGHT, 4, server);
		server.getCommands().performPrefixedCommand(source, "weather rain");
		helper.runAfterDelay(120, () -> {
			helper.assertTrue(level.isRaining(), "it is not snowing, so nothing was tested");
			for (int i = 0; i < 400; i++) {
				level.tickPrecipitation(path);
				level.tickPrecipitation(ground);
			}
			level.getGameRules().set(GameRules.MAX_SNOW_ACCUMULATION_HEIGHT, deep, server);
			server.getCommands().performPrefixedCommand(source, "weather clear");
			helper.assertTrue(level.getBlockState(ground.above()).is(Blocks.SNOW), "no snow settled beside the path, so nothing was tested");
			helper.assertTrue(level.getBlockState(path.above()).isAir(), "on the path is " + level.getBlockState(path.above()));
			helper.assertTrue(level.getBlockState(path).is(SnowPath.SNOW_PATH), "the path is " + level.getBlockState(path));
			helper.succeed();
		});
	}

	/** What the weather, mobs and other mods go by for where the ground is. */
	@GameTest(skyAccess = true)
	public void isGround(GameTestHelper helper) {
		helper.setBlock(PATH, SnowPath.SNOW_PATH);
		BlockPos path = helper.absolutePos(PATH);
		for (SlabType type : SlabType.values()) {
			helper.setBlock(SLAB, SnowPath.SNOW_PATH_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, type));
			BlockPos slab = helper.absolutePos(SLAB);
			helper.assertTrue(helper.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, slab.getX(), slab.getZ()) == slab.getY() + 1, "a " + type + " slab is not ground");
			helper.assertTrue(!Blocks.SNOW.defaultBlockState().canSurvive(helper.getLevel(), slab.above()), "a snow layer can be put on a " + type + " slab");
		}
		for (Heightmap.Types type : new Heightmap.Types[]{Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES}) {
			int top = helper.getLevel().getHeight(type, path.getX(), path.getZ());
			helper.assertTrue(top == path.getY() + 1, type + " has the ground at " + top + ", the path is at " + path.getY());
		}
		helper.assertTrue(!Blocks.SNOW.defaultBlockState().canSurvive(helper.getLevel(), path.above()), "a snow layer can be put on it");
		helper.succeed();
	}

	@GameTest
	public void staysUnderABuilding(GameTestHelper helper) {
		helper.setBlock(PATH, SnowPath.SNOW_PATH);
		helper.setBlock(PATH.above(), Blocks.STONE);
		helper.runAfterDelay(10, () -> {
			helper.setBlock(PATH.above(), Blocks.AIR);
			helper.assertBlockPresent(SnowPath.SNOW_PATH, PATH);
			helper.succeed();
		});
	}
}
