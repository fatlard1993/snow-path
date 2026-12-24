package justfatlard.snow_path;

import justfatlard.pandorical.gametest.Pictures;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.phys.Vec3;

/** The readme's pictures: a snowy village's streets as the generator lays them, and a path laid through snow by hand. */
public final class Showcase implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Pictures.wanted()) return;
		try (TestSingleplayerContext world = Pictures.world(context, 20261223L)) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			Pictures.stage(context, server, Pictures.MORNING);

			BlockPos village = server.computeOnServer(s -> {
				ServerLevel level = s.overworld();
				var snowy = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.VILLAGE_SNOWY);
				var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(snowy), BlockPos.ZERO, 100, false);
				if (found == null) throw new AssertionError("no snowy village anywhere near");
				return found.getFirst();
			});
			server.runCommand("tp @a %d 140 %d".formatted(village.getX(), village.getZ()));
			Pictures.settle(context, connection);

			Vec3 street = server.computeOnServer(s -> Vec3.atCenterOf(busiest(s.overworld(), village)));
			Pictures.look(server, server.computeOnServer(s -> Pictures.vantage(s.overworld(), street, 22, 0.6, 30)), street);
			Pictures.shoot(context, connection, "village");

			BlockPos field = server.computeOnServer(s -> lay(s.overworld(), Pictures.flattest(s.overworld(), village.offset(120, 0, 120), "minecraft:snowy_plains", 160, 20)));
			Vec3 middle = Vec3.atCenterOf(field);
			Pictures.look(server, server.computeOnServer(s -> Pictures.vantage(s.overworld(), middle, 11, 0.5, 200)), middle);
			Pictures.shoot(context, connection, "path");
		}
	}

	/** The spot in the village with the most path round it. */
	private static BlockPos busiest(ServerLevel level, BlockPos village) {
		BlockPos best = null;
		int most = 0;
		for (int x = -40; x <= 40; x += 4) {
			for (int z = -40; z <= 40; z += 4) {
				BlockPos middle = Pictures.ground(level, village.getX() + x, village.getZ() + z);
				int paths = 0;
				for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-8, -4, -8), middle.offset(8, 4, 8))) {
					if (level.getBlockState(pos).is(SnowPath.SNOW_PATH)) paths++;
				}
				if (paths > most) {
					most = paths;
					best = middle;
				}
			}
		}
		if (best == null) throw new AssertionError("no snow path in the snowy village at " + village);
		return best;
	}

	/** A winding path through snow blocks three layers deep in fallen snow, climbing a step by slabs. */
	private static BlockPos lay(ServerLevel level, BlockPos centre) {
		Pictures.clearAround(level, centre, 14, 12);
		for (int x = -12; x <= 12; x++) {
			for (int z = -12; z <= 12; z++) {
				BlockPos pos = centre.offset(x, z > 0 ? 1 : 0, z);
				boolean path = Math.abs(x - 3 * Math.sin(z / 4.0)) <= 1.2;
				level.setBlockAndUpdate(pos.below(), Blocks.SNOW_BLOCK.defaultBlockState());
				if (path && z == 0) level.setBlockAndUpdate(pos.above(), SnowPath.SNOW_PATH_SLAB.defaultBlockState());
				level.setBlockAndUpdate(pos, path && z != 0 ? SnowPath.SNOW_PATH.defaultBlockState() : Blocks.SNOW_BLOCK.defaultBlockState());
				if (!path) level.setBlockAndUpdate(pos.above(), Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 3));
			}
		}
		return centre;
	}
}
