package tech.templar.world;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.GetYawEvent;
import tech.templar.util.net.Look;

import lombok.Generated;
import net.minecraft.util.Mth;

public class RotationResolver implements Listener {
   public static boolean active;
   public static float freeYaw;
   public static float freePitch;

   public RotationResolver() {
      EventBus.register(this);
   }

   public void rotateTowards(double targetYaw, double targetPitch) {
      // 0.15 — тот же коэффициент, что у ванильного LocalPlayer.turn(). Раньше дельта
      // добавлялась целиком, поэтому свободный обзор крутился ~6.7 раза быстрее обычного
      // взгляда и казался неуправляемым.
      freeYaw = Mth.wrapDegrees((float)(freeYaw + targetYaw * 0.15));
      freePitch = Mth.clamp((float)(freePitch + targetPitch * 0.15), -90.0F, 90.0F);
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof Look e && active) {
         this.rotateTowards(e.getYaw(), e.getPitch());
         e.cancel();
      }

      if (event instanceof GetYawEvent e) {
         if (active) {
            e.setYaw(freeYaw);
            e.setPitch(freePitch);
         } else if (!Float.isNaN(e.getYaw())) {
            // Не перетираем сохранённый обзор, пока silent-ротация выключена: сюда
            // приходит уже интерполированный yaw камеры, и свободный обзор от него
            // начинал дёргаться. Значение берётся только при первом же кадре
            // после смены состояния (см. RotationHandler#setSilentRotation).
            freeYaw = Mth.wrapDegrees(e.getYaw());
            freePitch = e.getPitch();
         }
      }
   }

   @Generated
   public static boolean isActive() {
      return active;
   }

   @Generated
   public static void setActive(boolean active) {
      RotationResolver.active = active;
   }

   @Generated
   public static float getFreeYaw() {
      return freeYaw;
   }

   @Generated
   public static float getFreePitch() {
      return freePitch;
   }

   @Generated
   public static void setFreeYaw(float freeYaw) {
      RotationResolver.freeYaw = freeYaw;
   }

   @Generated
   public static void setFreePitch(float freePitch) {
      RotationResolver.freePitch = freePitch;
   }
}
