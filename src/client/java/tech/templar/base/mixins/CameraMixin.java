package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.features.module.visuals.Removals;
import tech.templar.base.event.GetYawEvent;
import tech.templar.util.render.UpdateUtil;

@Mixin(Camera.class)
public class CameraMixin {
    @Unique
    private int templar$rotationCalls;

   @Inject(method = "alignWithEntity", at = @At("HEAD"))
   private void templar$beginRotationCapture(float partialTick, CallbackInfo ci) {
      this.templar$rotationCalls = 0;
   }

   @Inject(method = "update", at = @At("TAIL"))
   private void templar$updateTransparentBlocks(DeltaTracker deltaTracker, CallbackInfo ci) {
      UpdateUtil.update((Camera)(Object)this, deltaTracker);
   }

   @ModifyReturnValue(method = "getFluidInCamera", at = @At("RETURN"))
   private FogType templar$removeWaterFog(FogType original) {
      return Removals.active(Removals.WATER) && original == FogType.WATER ? FogType.NONE : original;
   }

   @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
   private void templar$removeCameraClip(float distance, CallbackInfoReturnable<Float> cir) {
      if (Removals.active(Removals.CAMERA_CLIP)) {
         cir.setReturnValue(distance);
      }
   }

   @Redirect(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"))
   private void redirectSetRotation(Camera instance, float yRot, float xRot) {
      Camera me = (Camera)(Object)this;
      boolean firstRotation = this.templar$rotationCalls++ == 0;
      if (firstRotation) {
          GetYawEvent event = new GetYawEvent(yRot, xRot);
          event.post();
          instance.setRotation(event.getYaw(), event.getPitch());
         return;
      }

      // Vanilla calls setRotation a second time for the mirrored camera. Its
      // arguments already contain the mirror transform; apply it to the
       // first rotation instead of applying the mirror transform twice.
      if (me.isDetached() && Minecraft.getInstance().options.getCameraType().isMirrored()) {
         instance.setRotation(instance.yRot() + 180.0F, -instance.xRot());
      } else {
         instance.setRotation(yRot, xRot);
      }
   }

 }
