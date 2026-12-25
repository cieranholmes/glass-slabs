package glassslabs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import glassslabs.GlassStairs;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Lets other stairs form corners with glass stairs, which use the same block state properties. */
@Mixin(StairBlock.class)
public abstract class StairBlockMixin {
    @Inject(method = "isStairs", at = @At("HEAD"), cancellable = true)
    private static void glassslabs$glassStairs(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (state.getBlock() instanceof GlassStairs) cir.setReturnValue(true);
    }
}
