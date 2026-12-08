package tech.templar.util.math;
import tech.templar.render.BlurAware;

import lombok.Generated;
import net.minecraft.client.Minecraft;

public final class GetFixRotateUtil implements BlurAware {
   public static float getFixRotate(float rot) {
      float gcd = getGCDValue();
      return Math.round(rot / gcd) * gcd;
   }

   public static float getGCDValue() {
      return (float)(getGCD() * 0.15);
   }

   public static float getGCD() {
      double value = (Double)mc.options.sensitivity().get() / 0.15F / 8.0;
      double localValue = Math.cbrt(value);
      float f1;
      return (f1 = (float)((localValue - 0.2F) / 0.6F * 0.6 + 0.2)) * f1 * f1 * 8.0F;
   }

   public static float getDeltaMouse(float delta) {
      return Math.round(delta / getGCDValue());
   }

   public static float[] fix(float prevyaw, float prevpitch, float newyaw, float newpitch) {
      float f = (float)((Double)Minecraft.getInstance().options.sensitivity().get() * 0.6F + 0.2F);
      float gcd = f * f * f * 1.2F;
      float deltaYaw = newyaw - prevyaw;
      float deltaPitch = newpitch - prevpitch;
      float fixedDeltaYaw = deltaYaw - deltaYaw % gcd;
      float fixedDeltaPitch = deltaPitch - deltaPitch % gcd;
      float fixedYaw = prevyaw + fixedDeltaYaw;
      float fixedPitch = prevpitch + fixedDeltaPitch;
      return new float[]{fixedYaw, fixedPitch};
   }

   @Generated
   public GetFixRotateUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
