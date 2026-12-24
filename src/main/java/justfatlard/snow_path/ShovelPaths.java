package justfatlard.snow_path;

import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.phys.BlockHitResult;

/** Any shovel on a snow block, by the rules vanilla's own has for a dirt path; and sneaking, on the path it made, as on Dirt Slab's slabs. */
final class ShovelPaths {

	private ShovelPaths() {}

	private static final BlockTransformer FLATTEN = new BlockTransformer(List.of(
		BlockTransformer.BlockTransformData.builder(
				BlockPredicate.allOf(BlockPredicate.matchesBlocks(Blocks.SNOW_BLOCK), BlockPredicate.matchesTag(Direction.UP, BlockTags.AIR)),
				SnowPath.SNOW_PATH)
			.disallowedFaces(List.of(Direction.DOWN))
			.build()));

	private record Flattened(UUID player, long tick) {}

	private static Flattened last;

	static void register() {
		UseBlockCallback.EVENT.register(ShovelPaths::use);
	}

	private static InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (player.isSpectator()) return InteractionResult.PASS;
		// A client that has only Pandorical does not know the shovel did anything, and goes on to use the other hand.
		if (!level.isClientSide() && hand == InteractionHand.OFF_HAND && new Flattened(player.getUUID(), level.getGameTime()).equals(last)) {
			return InteractionResult.FAIL;
		}
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.is(ItemTags.SHOVELS) || !player.mayUseItemAt(hit.getBlockPos(), hit.getDirection(), stack)) return InteractionResult.PASS;

		Item shovel = stack.getItem();
		var swing = stack.getInteractAnimation();
		InteractionResult result = player.isShiftKeyDown() ? cut(player, level, hand, hit) : InteractionResult.PASS;
		if (result == InteractionResult.PASS) result = FLATTEN.transformBlock(new UseOnContext(player, hand, hit));
		if (result != InteractionResult.SUCCESS || level.isClientSide()) return result;

		last = new Flattened(player.getUUID(), level.getGameTime());
		// To everybody, the player included, for the same reason.
		level.playSound(null, hit.getBlockPos(), SoundEvents.SHOVEL_FLATTEN.value(), SoundSource.BLOCKS, 1F, 1F);
		player.swing(hand, swing, true);
		player.awardStat(Stats.ITEM_USED.get(shovel));
		return result;
	}

	/** A whole path or double slab down to a slab, the other half dropped; a single slab from one half of its block to the other. */
	private static InteractionResult cut(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		boolean slab = state.is(SnowPath.SNOW_PATH_SLAB);
		if (hit.getDirection() == Direction.DOWN || !slab && !state.is(SnowPath.SNOW_PATH)) return InteractionResult.PASS;
		if (level.isClientSide()) return InteractionResult.SUCCESS;

		SlabType half = slab ? state.getValue(SlabBlock.TYPE) : SlabType.DOUBLE;
		BlockState cut = (slab ? state : SnowPath.SNOW_PATH_SLAB.defaultBlockState())
			.setValue(SlabBlock.TYPE, half == SlabType.BOTTOM ? SlabType.TOP : SlabType.BOTTOM);
		level.setBlockAndUpdate(pos, cut);
		level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, cut));
		if (half == SlabType.DOUBLE) Block.popResourceFromFace(level, pos, Direction.UP, new ItemStack(SnowPath.SNOW_PATH_SLAB));
		player.getItemInHand(hand).hurtAndBreak(1, player, hand);
		return InteractionResult.SUCCESS;
	}
}
