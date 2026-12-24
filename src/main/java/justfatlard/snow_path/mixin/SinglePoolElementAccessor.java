package justfatlard.snow_path.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SinglePoolElement.class)
public interface SinglePoolElementAccessor {

	@Accessor("processors")
	Holder<StructureProcessorList> snowPath$processors();

	@Mutable
	@Accessor("processors")
	void snowPath$setProcessors(Holder<StructureProcessorList> processors);
}
