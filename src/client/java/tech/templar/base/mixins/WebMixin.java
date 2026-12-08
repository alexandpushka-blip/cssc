package tech.templar.base.mixins;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.base.event.Event;
import tech.templar.base.event.WebInsideEvent;
import tech.templar.base.event.WebInsidePreEvent;

@Mixin(WebBlock.class)
public class WebMixin {
   @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
   public void entityInsidePre(
      BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise, CallbackInfo ci
   ) {
      if (Minecraft.getInstance().player != null && entity == Minecraft.getInstance().player) {
         Event event = new WebInsidePreEvent(pos).post();
         if (event.isCancelled()) {
            ci.cancel();
         }
      }
   }

   @Inject(method = "entityInside", at = @At("TAIL"), cancellable = true)
   public void entityInsidePost(
      BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise, CallbackInfo ci
   ) {
      if (Minecraft.getInstance().player != null && entity == Minecraft.getInstance().player) {
         Event event = new WebInsideEvent(pos).post();
         if (event.isCancelled()) {
            ci.cancel();
         }
      }
   }
}
