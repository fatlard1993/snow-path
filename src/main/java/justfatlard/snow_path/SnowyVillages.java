package justfatlard.snow_path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import justfatlard.snow_path.mixin.SinglePoolElementAccessor;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.pools.ListPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.AlwaysTrueTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProcessorRule;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;

/**
 * Snowy villages laid with snow path wherever they had dirt path.
 *
 * <p>Vanilla's street rules are one list shared with taiga villages, so the rule is added to each
 * piece in the snowy pools instead, after the piece's own: a street still crosses water on planks.
 */
final class SnowyVillages {

	private SnowyVillages() {}

	private static final String SNOWY_POOLS = "village/snowy/";

	static void register() {
		// After every mod that adds buildings of its own to the pools, so theirs match the streets.
		Identifier last = SnowPath.id("snowy_villages");
		ServerLifecycleEvents.SERVER_STARTING.addPhaseOrdering(Event.DEFAULT_PHASE, last);
		ServerLifecycleEvents.SERVER_STARTING.register(last, SnowyVillages::repave);
	}

	private static void repave(MinecraftServer server) {
		StructureProcessor rule = new RuleProcessor(List.of(new ProcessorRule(
			new BlockMatchTest(Blocks.DIRT_PATH), AlwaysTrueTest.INSTANCE, SnowPath.SNOW_PATH.defaultBlockState())));
		Set<StructurePoolElement> done = Collections.newSetFromMap(new IdentityHashMap<>());
		server.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL).entrySet().forEach(pool -> {
			Identifier id = pool.getKey().identifier();
			if (!id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) || !id.getPath().startsWith(SNOWY_POOLS)) return;
			pool.getValue().getTemplates().forEach(entry -> repave(entry.getFirst(), rule, done));
		});
	}

	private static void repave(StructurePoolElement element, StructureProcessor rule, Set<StructurePoolElement> done) {
		if (!done.add(element)) return;
		if (element instanceof ListPoolElement list) {
			list.getElements().forEach(each -> repave(each, rule, done));
		} else if (element instanceof SinglePoolElement) {
			SinglePoolElementAccessor piece = (SinglePoolElementAccessor) element;
			List<StructureProcessor> rules = new ArrayList<>(piece.snowPath$processors().value().list());
			rules.add(rule);
			piece.snowPath$setProcessors(Holder.direct(new StructureProcessorList(List.copyOf(rules))));
		}
	}
}
