package justfatlard.snow_path;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Whole villages, assembled and laid by the game's own generator on flat ground, and the paths in them counted. */
public class VillageTests {

	private record Paths(int snow, int dirt, BoundingBox box, int pieces) {}

	@GameTest(maxTicks = 1200)
	public void snowyVillagesHaveSnowPath(GameTestHelper helper) {
		for (StructureStart start : List.of(village(helper, BuiltinStructures.VILLAGE_SNOWY, 0, false), village(helper, BuiltinStructures.VILLAGE_SNOWY, 60, true))) {
			Paths paths = lay(helper.getLevel(), start);
			helper.assertTrue(paths.snow > 50 && paths.dirt == 0, "a snowy village has " + paths);
		}
		helper.succeed();
	}

	/** Taiga villages lay their streets by the same rules as snowy ones, so they are the ones a slip would reach. */
	@GameTest(maxTicks = 1200)
	public void otherVillagesKeepDirtPath(GameTestHelper helper) {
		for (StructureStart start : List.of(village(helper, BuiltinStructures.VILLAGE_TAIGA, 120, false), village(helper, BuiltinStructures.VILLAGE_PLAINS, 180, false))) {
			Paths paths = lay(helper.getLevel(), start);
			helper.assertTrue(paths.dirt > 50 && paths.snow == 0, "a village that is not snowy has " + paths);
		}
		helper.succeed();
	}

	private static StructureStart village(GameTestHelper helper, ResourceKey<Structure> kind, int chunksOut, boolean abandoned) {
		ServerLevel level = helper.getLevel();
		Holder<Structure> village = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(kind);
		ChunkGenerator generator = level.getChunkSource().getGenerator();
		var random = level.getChunkSource().randomState();
		ChunkPos at = new ChunkPos(2000 + chunksOut, 2000);
		for (long seed = 1; seed < 2000; seed++) {
			StructureStart start = village.value().generate(village, level.dimension(), level.registryAccess(), generator, generator.getBiomeSource(),
				random.createClimateSampler(SamplerContext.EMPTY_UNCACHED), random, level.getStructureTemplateManager(), seed, at, level, biome -> true);
			if (start.getPieces().size() > 20 && start.getPieces().toString().contains("zombie") == abandoned) return start;
		}
		throw helper.assertionException("no " + (abandoned ? "abandoned " : "") + kind.identifier() + " in 2000 tries");
	}

	private static Paths lay(ServerLevel level, StructureStart start) {
		BoundingBox box = start.getBoundingBox();
		ChunkGenerator generator = level.getChunkSource().getGenerator();
		List<ChunkPos> chunks = new ArrayList<>();
		ChunkPos.rangeClosed(new ChunkPos(SectionPos.blockToSectionCoord(box.minX()), SectionPos.blockToSectionCoord(box.minZ())),
			new ChunkPos(SectionPos.blockToSectionCoord(box.maxX()), SectionPos.blockToSectionCoord(box.maxZ()))).forEach(chunks::add);
		int snow = 0, dirt = 0;
		for (ChunkPos at : chunks) {
			level.getChunk(at.x(), at.z());
			start.placeInChunk(level, level.structureManager(), generator, level.getRandom(),
				new BoundingBox(at.getMinBlockX(), level.getMinY(), at.getMinBlockZ(), at.getMaxBlockX(), level.getMaxY(), at.getMaxBlockZ()), at);
		}
		for (ChunkPos at : chunks) {
			for (LevelChunkSection section : level.getChunk(at.x(), at.z()).getSections()) {
				if (!section.maybeHas(state -> state.is(SnowPath.SNOW_PATH) || state.is(Blocks.DIRT_PATH))) continue;
				for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 15, 15, 15)) {
					BlockState state = section.getBlockState(pos.getX(), pos.getY(), pos.getZ());
					if (state.is(SnowPath.SNOW_PATH)) snow++;
					if (state.is(Blocks.DIRT_PATH)) dirt++;
				}
			}
		}
		return new Paths(snow, dirt, box, start.getPieces().size());
	}
}
