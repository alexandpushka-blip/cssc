package tech.templar.base.mixins;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.cosmetics.CosmeticRenderLayer;

@Mixin(AvatarRenderer.class)
public abstract class AvatarCosmeticsRendererMixin extends LivingEntityRenderer<LivingEntity, AvatarRenderState, PlayerModel> {
    protected AvatarCosmeticsRendererMixin(EntityRendererProvider.Context context, PlayerModel model, float shadowRadius) {
        super(context, model, shadowRadius);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void templar$addCosmetics(EntityRendererProvider.Context context, boolean slim, CallbackInfo callback) {
        addLayer(new CosmeticRenderLayer(this));
    }
}
