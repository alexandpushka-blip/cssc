package tech.templar.world;
import tech.templar.render.particle.Particle;
import tech.templar.render.FogBlurRenderer;
import tech.templar.render.GlowEspRenderer;
import tech.templar.render.ModelRenderTargets;
import tech.templar.render.PostProcessTargets;
import tech.templar.render.RegisterRiggedModelUtil;
import tech.templar.util.render.CaptureBeforeUtil;
import tech.templar.util.render.CreateChannelUtil;
import tech.templar.util.render.CrmRuntime;
import tech.templar.util.render.UiFramebuffer;
import tech.templar.util.cache.VisibilityCache;

import tech.templar.Templar;

public final class ReleaseWorldUtil {
   public static void releaseWorld() {
      Templar templar = Templar.getInstance();
      if (templar != null && templar.getConfigManager() != null) {
         templar.getConfigManager().save("autocfg");
      }

      net.minecraft.client.Minecraft.getInstance().options.save();
      CreateChannelUtil.stopScan();
      CaptureBeforeUtil.invalidate();
      TargetUtil.destroy();
      GlowEspRenderer.reset();
      PostProcessTargets.clear();
      ModelRenderTargets.cancelFrame();
      FogBlurRenderer.clear();
      UiFramebuffer.clear();
      VisibilityCache.clear();
      RegisterRiggedModelUtil.clearCache();
      Particle.clearCollisionCache();
      Particle.trimPool(0);
      CrmRuntime.releaseWorld();
   }
}
