package glassslabs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import glassslabs.GlassPiece;
import glassslabs.GlassSurface;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.minecraft.world.level.block.state.BlockState;

/** Notes which part of a slab or stair Continuity is about to texture, for {@link ConnectionPredicateMixin}. */
@Pseudo
@Mixin(targets = "me.pepperbell.continuity.client.model.CtmBakedModel$CtmQuadTransform", remap = false)
public abstract class CtmQuadTransformMixin {
    @Shadow(remap = false)
    protected BlockState state;

    @Inject(method = "transform(Lnet/fabricmc/fabric/api/renderer/v1/mesh/MutableQuadView;)Z", at = @At("HEAD"), remap = false)
    private void glassslabs$noteSurface(MutableQuadView quad, CallbackInfoReturnable<Boolean> cir) {
        if (state == null || !(state.getBlock() instanceof GlassPiece)) return;
        GlassSurface surface = GlassSurface.begin(quad.lightFace());
        for (int i = 0; i < 4; i++) surface.addCorner(quad.x(i), quad.y(i), quad.z(i));
    }
}
