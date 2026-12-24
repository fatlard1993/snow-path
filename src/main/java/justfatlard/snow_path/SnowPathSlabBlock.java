package justfatlard.snow_path;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Half a snow path, a pixel under a slab's height as the path is a pixel under a block's. */
final class SnowPathSlabBlock extends SlabBlock {

	private static final VoxelShape BOTTOM = Block.column(16, 0, 7);
	private static final VoxelShape TOP = Block.column(16, 8, 15);
	private static final VoxelShape DOUBLE = Block.column(16, 0, 15);

	SnowPathSlabBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(TYPE)) {
			case BOTTOM -> BOTTOM;
			case TOP -> TOP;
			case DOUBLE -> DOUBLE;
		};
	}

	@Override
	protected boolean useShapeForLightOcclusion(BlockState state) {
		return true;
	}
}
