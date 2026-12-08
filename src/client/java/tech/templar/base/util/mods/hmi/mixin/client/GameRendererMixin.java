package tech.templar.base.util.mods.hmi.mixin.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.util.cache.FrameSnapshot;
import tech.templar.util.script.HmiInitializer;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
   @Inject(method = "extract", at = @At("HEAD"))
   private void deltaTime(DeltaTracker tickCounter, boolean tick, CallbackInfo ci) {
      FrameSnapshot.beginFrame();
      double currentTime = GLFW.glfwGetTime();
      HmiInitializer.deltaTime = (float)(currentTime - HmiInitializer.prevTime);
      HmiInitializer.prevTime = currentTime;
      if (Minecraft.getInstance().isPaused()) {
         HmiInitializer.deltaTime = 0.0F;
      } else {
         HmiInitializer.deltaTime = (float)Math.clamp(HmiInitializer.deltaTime, 0.0, 0.05);
      }
   }
}
