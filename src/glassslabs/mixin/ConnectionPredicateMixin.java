package glassslabs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import glassslabs.GlassPiece;
import glassslabs.GlassSurface;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Continuity connects blocks whole: it only asks "is the next block the same glass?". For a pair that
 * includes a glass slab or stair, answer from the real surfaces instead, so textures join only where the
 * glass runs on, and keep a border at steps and gaps.
 */
@Pseudo
@Mixin(targets = "me.pepperbell.continuity.client.processor.ConnectionPredicate", remap = false)
public interface ConnectionPredicateMixin {
    @Inject(
            method = "shouldConnect(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)Z",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void glassslabs$connectBySurface(BlockAndTintGetter view, BlockState appearance, BlockState state, BlockPos pos,
                                             BlockPos otherPos, Direction face, TextureAtlasSprite sprite,
                                             CallbackInfoReturnable<Boolean> cir) {
        boolean piece = state.getBlock() instanceof GlassPiece;
        if (!piece && !(view.getBlockState(otherPos).getBlock() instanceof GlassPiece)) return;
        GlassSurface surface = piece ? GlassSurface.current(face) : GlassSurface.wholeSide(face);
        cir.setReturnValue(surface.runsOn(view, pos, GlassPiece.glassOf(state),
                otherPos.getX() - pos.getX(), otherPos.getY() - pos.getY(), otherPos.getZ() - pos.getZ()));
    }
}
