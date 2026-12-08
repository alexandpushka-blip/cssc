package tech.templar.render;
import tech.templar.util.render.ByIndex;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.joml.Quaternionf;

public class RollPose extends ByIndex implements PoseTransform {
   public float x;
   public float y;
   public float z;
   public float amount;
   public final Quaternionf rotation;

   public RollPose(float amount, float x, float y, float z) {
      this.amount = amount;
      this.rotation = Axis.ZP.rotationDegrees(amount);
      this.x = x;
      this.y = y;
      this.z = z;
   }

   @Override
   public void applyPose(PoseStack matrices) {
      matrices.rotateAround(this.rotation, this.x, this.y, this.z);
   }
}
