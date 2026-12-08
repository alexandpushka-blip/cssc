package tech.templar.features.module.visuals;

import tech.templar.base.event.Event;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;

@ModuleInfo(
   name = "Fullbright",
   desc = "Усиливает гамму клиента без эффекта ночного зрения",
   category = Category.Visuals
)
public class Fullbright extends Module {
   /** Gamma factor consumed by Minecraft's lightmap shader. */
   public static final float GAMMA_STRENGTH = 10.0F;
   private static Fullbright instance;

   public Fullbright() {
      instance = this;
   }

   @Override
   public void onEvent(Event event) {
   }

   public static boolean isGammaActive() {
      return instance != null && instance.isEnabled();
   }
}
