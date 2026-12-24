package justfatlard.snow_path;

import java.util.List;
import justfatlard.pandorical.gametest.ServerSmoke;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A player's own right-click with a shovel, through the way the server takes it. */
public class ShovelTests {

	private static final BlockPos SNOW = new BlockPos(3, 2, 3);

	private static void click(GameTestHelper helper, ServerPlayer player, InteractionHand hand, Direction face) {
		BlockPos at = helper.absolutePos(SNOW);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getItemInHand(hand), hand,
			new BlockHitResult(Vec3.atCenterOf(at).relative(face, 0.5), face, at, false));
	}

	private static void flattens(GameTestHelper helper, ServerPlayer player, ItemStack tool, Direction face, Block above, Block expected, String when) {
		helper.setBlock(SNOW, Blocks.SNOW_BLOCK);
		helper.setBlock(SNOW.above(), above);
		player.setItemInHand(InteractionHand.MAIN_HAND, tool);
		click(helper, player, InteractionHand.MAIN_HAND, face);
		helper.assertTrue(helper.getBlockState(SNOW).is(expected), when + ": the snow block is " + helper.getBlockState(SNOW));
	}

	@GameTest
	public void aShovelFlattensSnow(GameTestHelper helper) {
		ServerSmoke.loaded(helper, SnowPath.MOD_ID);
		ServerPlayer player = ServerSmoke.player(helper, "digger", GameType.SURVIVAL);
		int shovels = 0;
		for (Item item : BuiltInRegistries.ITEM) {
			ItemStack shovel = new ItemStack(item);
			if (!shovel.is(ItemTags.SHOVELS)) continue;
			shovels++;
			flattens(helper, player, shovel, Direction.UP, Blocks.AIR, SnowPath.SNOW_PATH, "with " + item);
			helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, item + " took " + player.getMainHandItem().getDamageValue() + " wear");
		}
		helper.assertTrue(shovels >= 6, "only " + shovels + " shovels tried");

		flattens(helper, player, new ItemStack(Items.IRON_SHOVEL), Direction.NORTH, Blocks.AIR, SnowPath.SNOW_PATH, "from the side");
		flattens(helper, player, new ItemStack(Items.IRON_SHOVEL), Direction.DOWN, Blocks.AIR, Blocks.SNOW_BLOCK, "from below");
		flattens(helper, player, new ItemStack(Items.IRON_SHOVEL), Direction.NORTH, Blocks.STONE, Blocks.SNOW_BLOCK, "under a block");
		flattens(helper, player, new ItemStack(Items.IRON_PICKAXE), Direction.UP, Blocks.AIR, Blocks.SNOW_BLOCK, "with a pickaxe");
		player.setGameMode(GameType.ADVENTURE);
		flattens(helper, player, new ItemStack(Items.IRON_SHOVEL), Direction.UP, Blocks.AIR, Blocks.SNOW_BLOCK, "in adventure mode");
		player.setGameMode(GameType.SPECTATOR);
		flattens(helper, player, new ItemStack(Items.IRON_SHOVEL), Direction.UP, Blocks.AIR, Blocks.SNOW_BLOCK, "as a spectator");
		ServerSmoke.leave(player);
		helper.succeed();
	}

	/** What a client without this mod sends: the main hand, and then the other, which it thinks is still free. */
	@GameTest
	public void theOtherHandStaysStill(GameTestHelper helper) {
		ServerPlayer player = ServerSmoke.player(helper, "builder", GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.COBBLESTONE, 2));
		flattens(helper, player, new ItemStack(Items.IRON_SHOVEL), Direction.UP, Blocks.AIR, SnowPath.SNOW_PATH, "with blocks in the other hand");
		click(helper, player, InteractionHand.OFF_HAND, Direction.UP);
		helper.assertTrue(helper.getBlockState(SNOW.above()).isAir(), "the click that made the path put a block on it too");
		helper.runAfterDelay(2, () -> {
			click(helper, player, InteractionHand.OFF_HAND, Direction.UP);
			helper.assertTrue(helper.getBlockState(SNOW.above()).is(Blocks.COBBLESTONE), "a later click could not put a block on the path");
			ServerSmoke.leave(player);
			helper.succeed();
		});
	}

	@GameTest
	public void digsUpAsSnow(GameTestHelper helper) {
		ServerPlayer player = ServerSmoke.player(helper, "drops", GameType.SURVIVAL);
		var silk = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
		ItemStack silken = new ItemStack(Items.IRON_SHOVEL);
		silken.enchant(silk, 1);
		ItemStack plain = new ItemStack(Items.IRON_SHOVEL);
		BlockState path = SnowPath.SNOW_PATH.defaultBlockState();
		Item half = SnowPath.SNOW_PATH_SLAB.asItem();
		gives(helper, player, path, plain, Items.SNOWBALL, 4);
		gives(helper, player, path, silken, Items.SNOW_BLOCK, 1);
		gives(helper, player, slab(SlabType.TOP), plain, Items.SNOWBALL, 2);
		gives(helper, player, slab(SlabType.DOUBLE), plain, Items.SNOWBALL, 4);
		gives(helper, player, slab(SlabType.BOTTOM), silken, half, 1);
		gives(helper, player, slab(SlabType.DOUBLE), silken, half, 2);
		ServerSmoke.leave(player);
		helper.succeed();
	}

	private static BlockState slab(SlabType type) {
		return SnowPath.SNOW_PATH_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, type);
	}

	@GameTest
	public void sneakingCutsAndFlips(GameTestHelper helper) {
		ServerPlayer player = ServerSmoke.player(helper, "cutter", GameType.SURVIVAL);
		player.setShiftKeyDown(true);
		cuts(helper, player, SnowPath.SNOW_PATH.defaultBlockState(), slab(SlabType.BOTTOM), 1);
		cuts(helper, player, slab(SlabType.DOUBLE), slab(SlabType.BOTTOM), 1);
		cuts(helper, player, slab(SlabType.BOTTOM), slab(SlabType.TOP), 0);
		cuts(helper, player, slab(SlabType.TOP), slab(SlabType.BOTTOM), 0);
		cuts(helper, player, slab(SlabType.BOTTOM).setValue(SlabBlock.WATERLOGGED, true), slab(SlabType.TOP).setValue(SlabBlock.WATERLOGGED, true), 0);
		cuts(helper, player, Blocks.SNOW_BLOCK.defaultBlockState(), SnowPath.SNOW_PATH.defaultBlockState(), 0);
		player.setShiftKeyDown(false);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
		helper.setBlock(SNOW, SnowPath.SNOW_PATH);
		click(helper, player, InteractionHand.MAIN_HAND, Direction.UP);
		helper.assertBlockPresent(SnowPath.SNOW_PATH, SNOW);
		ServerSmoke.leave(player);
		helper.succeed();
	}

	private static void cuts(GameTestHelper helper, ServerPlayer player, BlockState from, BlockState to, int dropped) {
		AABB round = new AABB(helper.absolutePos(SNOW)).inflate(2);
		helper.setBlock(SNOW, from);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
		click(helper, player, InteractionHand.MAIN_HAND, Direction.UP);
		helper.assertTrue(helper.getBlockState(SNOW).equals(to), from + " became " + helper.getBlockState(SNOW));
		helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, from + " took " + player.getMainHandItem().getDamageValue() + " wear");
		var items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, round, one -> one.getItem().is(SnowPath.SNOW_PATH_SLAB.asItem()));
		helper.assertTrue(items.size() == dropped, from + " dropped " + items);
		items.forEach(ItemEntity::discard);
		helper.setBlock(SNOW, Blocks.AIR);
	}

	@GameTest
	public void threePathsCraftSixSlabs(GameTestHelper helper) {
		ItemStack path = new ItemStack(SnowPath.SNOW_PATH);
		CraftingInput row = CraftingInput.of(3, 1, List.of(path, path, path));
		ItemStack made = helper.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, row, helper.getLevel())
			.map(recipe -> recipe.value().assemble(row)).orElse(ItemStack.EMPTY);
		helper.assertTrue(made.is(SnowPath.SNOW_PATH_SLAB.asItem()) && made.getCount() == 6, "three paths in a row craft " + made);
		helper.succeed();
	}

	private static void gives(GameTestHelper helper, ServerPlayer player, BlockState state, ItemStack tool, Item item, int count) {
		List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(SNOW), null, player, tool);
		helper.assertTrue(drops.size() == 1 && drops.getFirst().is(item) && drops.getFirst().getCount() == count, "it drops " + drops);
	}
}
