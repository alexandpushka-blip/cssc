package tech.templar.util.system;
import tech.templar.util.script.LuaSafe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class MInstance {
   public double PI = (float) Math.PI;

   @LuaSafe
   public void scale(PoseStack matrices, double x, double y, double z) {
      matrices.scale((float)x, (float)y, (float)z);
   }

   @LuaSafe
   public void push(PoseStack matrices) {
      matrices.pushPose();
   }

   @LuaSafe
   public void pop(PoseStack matrices) {
      matrices.popPose();
   }

   @LuaSafe
   public void moveX(PoseStack matrices, double amount) {
      matrices.translate(amount, 0.0, 0.0);
   }

   @LuaSafe
   public void moveY(PoseStack matrices, double amount) {
      matrices.translate(0.0, amount, 0.0);
   }

   @LuaSafe
   public void moveZ(PoseStack matrices, double amount) {
      matrices.translate(0.0, 0.0, amount);
   }

   @LuaSafe
   public void translate(PoseStack matrices, double x, double y, double z) {
      matrices.translate(x, y, z);
   }

   @LuaSafe
   public void rotateX(PoseStack matrices, double amount) {
      matrices.mulPose(Axis.XP.rotationDegrees((float)amount));
   }

   @LuaSafe
   public void rotateY(PoseStack matrices, double amount) {
      matrices.mulPose(Axis.YP.rotationDegrees((float)amount));
   }

   @LuaSafe
   public void rotateZ(PoseStack matrices, double amount) {
      matrices.mulPose(Axis.ZP.rotationDegrees((float)amount));
   }

   @LuaSafe
   public void rotateX(PoseStack matrices, double amount, double x, double y, double z) {
      matrices.rotateAround(Axis.XP.rotationDegrees((float)amount), (float)x, (float)y, (float)z);
   }

   @LuaSafe
   public void rotateY(PoseStack matrices, double amount, double x, double y, double z) {
      matrices.rotateAround(Axis.YP.rotationDegrees((float)amount), (float)x, (float)y, (float)z);
   }

   @LuaSafe
   public void rotateZ(PoseStack matrices, double amount, double x, double y, double z) {
      matrices.rotateAround(Axis.ZP.rotationDegrees((float)amount), (float)x, (float)y, (float)z);
   }

   @LuaSafe
   public double sin(double a) {
      return Math.sin(a);
   }

   @LuaSafe
   public double cos(double a) {
      return Math.cos(a);
   }

   @LuaSafe
   public double clamp(double a, double min, double max) {
      return Math.clamp(a, min, max);
   }

   @LuaSafe
   public double floor(double a) {
      return Math.floor(a);
   }

   @LuaSafe
   public double abs(double a) {
      return Math.abs(a);
   }

   @LuaSafe
   public double lerp(double a, double start, double end) {
      return Mth.lerp(a, start, end);
   }

   @LuaSafe
   public double pow(double a, double b) {
      return Math.pow(a, b);
   }

   @LuaSafe
   public double ceil(double a) {
      return Math.ceil(a);
   }

   @LuaSafe
   public double round(double a) {
      return Math.round(a);
   }

   @LuaSafe
   public void shear(PoseStack matrices, double shearX, double shearY, double shearZ) {
      Matrix4f shearMatrix = new Matrix4f(
         1.0F, (float)shearX, (float)shearX, 0.0F, (float)shearY, 1.0F, (float)shearY, 0.0F, (float)shearZ, (float)shearZ, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F
      );
      matrices.last().pose().mul(shearMatrix);
   }
}
