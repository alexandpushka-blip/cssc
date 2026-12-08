package tech.templar.render;
import tech.templar.util.render.ByIndex;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.joml.Quaternionf;

public class PitchPose extends ByIndex implements PoseTransform {
   public float x;
   public float y;
   public float z;
   public float amount;
   public final Quaternionf rotation;

   public PitchPose(float amount, float x, float y, float z) {
      this.amount = amount;
      this.rotation = Axis.XP.rotationDegrees(amount);
      this.x = x;
      this.y = y;
      this.z = z;
   }

   @Override
   public void applyPose(PoseStack matrices) {
      matrices.rotateAround(this.rotation, this.x, this.y, this.z);
   }
}
