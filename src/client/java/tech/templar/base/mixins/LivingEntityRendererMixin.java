package tech.templar.base.mixins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.Templar;
import tech.templar.features.module.visuals.NameTags;
import tech.templar.render.HitEffectRenderer;
import tech.templar.render.ModelRenderTargets;
import tech.templar.util.render.Timer;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>>
   extends EntityRenderer<T, S>
   implements RenderLayerParent<S, M> {
   @Unique
   private final Timer templar$elytraRotationTimer = new Timer();
   @Unique
   private final Timer templar$elytraGraceTimer = new Timer();
   @Unique
   private boolean templar$elytraFacingTarget;
   @Unique
   private boolean templar$elytraActive;
   @Unique
   private boolean templar$elytraVisualInitialized;
   @Unique
   private float templar$elytraVisualBodyRot;
   @Unique
   private float templar$elytraVisualPitch;
   @Unique
   private float templar$elytraVisualHeadRot;
   @Unique
   private long templar$elytraLastFrameNanos;

   protected LivingEntityRendererMixin(Context context) {
      super(context);
   }

   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
   private void templar$prepareHitEffect(T entity, S state, float partialTick, CallbackInfo ci) {
      HitEffectRenderer.prepare(entity, state);
   }

   @Inject(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = org.spongepowered.asm.mixin.injection.At.Shift.AFTER)
   )
   private void templar$applyHitEffect(S state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
      HitEffectRenderer.applyBodyTransform(state, poseStack);
   }

   @Unique
   private float templar$frameDeltaSeconds() {
      long now = System.nanoTime();
      float delta = this.templar$elytraLastFrameNanos == 0L ? 0.016666668F : (float)(now - this.templar$elytraLastFrameNanos) / 1.0E9F;
      this.templar$elytraLastFrameNanos = now;
      return Mth.clamp(delta, 0.0F, 0.1F);
   }

    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
    private void templar$hideVanillaPlayerName(T entity, double distanceToCameraSq, CallbackInfoReturnable<Boolean> cir) {
       if (entity instanceof Player) {
          NameTags nameTags = Templar.getInstance().getModuleManager().find(NameTags.class);
          if (nameTags != null && nameTags.isEnabled()) {
             cir.setReturnValue(false);
          }
       }
    }

}
