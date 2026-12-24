package justfatlard.snow_path;

import justfatlard.pandorical.api.BlockRegistration;
import justfatlard.pandorical.api.ItemRegistration;
import justfatlard.pandorical.api.PandoricalApi;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** A path trodden into snow, that falling snow never covers. */
public final class SnowPath implements ModInitializer {

	public static final String MOD_ID = "snow-path-justfatlard";

	public static final Block SNOW_PATH = new SnowPathBlock(snow("snow_path"));
	public static final Block SNOW_PATH_SLAB = new SnowPathSlabBlock(snow("snow_path_slab"));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static BlockBehaviour.Properties snow(String name) {
		return BlockBehaviour.Properties.ofFullCopy(Blocks.SNOW_BLOCK).setId(ResourceKey.create(Registries.BLOCK, id(name)));
	}

	@Override
	public void onInitialize() {
		PandoricalApi.content().registerModAssets(MOD_ID);
		Item path = register("snow_path", SNOW_PATH);
		Item slab = register("snow_path_slab", SNOW_PATH_SLAB);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(output -> output.insertAfter(Items.SNOW_BLOCK, path, slab));

		ShovelPaths.register();
		SnowyVillages.register();
	}

	private static Item register(String name, Block block) {
		Identifier id = id(name);
		Registry.register(BuiltInRegistries.BLOCK, id, block);
		String model = id.withPrefix("block/").toString();
		PandoricalApi.content().registerBlock(id.toString(), new BlockRegistration().baseBlock("minecraft:snow_block").model(model));
		PandoricalApi.content().registerItem(id.toString(), new ItemRegistration().model(model));
		return Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, new Item.Properties()
			.setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
	}
}
