package tech.templar.util.math;
import tech.templar.util.render.Ring;
import tech.templar.render.MeshGeometry;
import tech.templar.render.RigModel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class HeadPivotYUtil {
   public static final float PHOTO_SCALE = 0.024767801F;
   public static final float CENTER_X = 535.0F;
   public static final int SEGMENTS = 24;
   public static final float HALF_ATLAS = 0.5F;
   public static final float PHOTO_U_SCALE = 4.608295E-4F;
   public static final float PHOTO_V_SCALE = 6.896552E-4F;
   public static final MeshGeometry HEAD = mesh(
      535.0F,
      modelY(760.0F),
      ring(68.0F, 535.0F, 65.0F, 50.0F),
      ring(80.0F, 535.0F, 83.0F, 68.0F),
      ring(110.0F, 535.0F, 89.0F, 75.0F),
      ring(163.0F, 535.0F, 86.0F, 72.0F),
      ring(175.0F, 535.0F, 91.0F, 76.0F),
      ring(218.0F, 535.0F, 105.0F, 81.0F),
      ring(260.0F, 535.0F, 145.0F, 92.0F),
      ring(295.0F, 535.0F, 180.0F, 105.0F),
      ring(345.0F, 535.0F, 208.0F, 115.0F),
      ring(440.0F, 535.0F, 218.0F, 120.0F),
      ring(550.0F, 535.0F, 221.0F, 120.0F),
      ring(650.0F, 535.0F, 225.0F, 119.0F),
      ring(710.0F, 535.0F, 233.0F, 122.0F),
      ring(760.0F, 535.0F, 246.0F, 127.0F)
   );
   public static final MeshGeometry BODY = mesh(
      535.0F,
      0.0F,
      ring(750.0F, 535.0F, 241.0F, 125.0F),
      ring(785.0F, 535.0F, 248.0F, 128.0F),
      ring(840.0F, 535.0F, 250.0F, 129.0F),
      ring(920.0F, 535.0F, 250.0F, 130.0F),
      ring(1010.0F, 535.0F, 249.0F, 130.0F),
      ring(1080.0F, 535.0F, 247.0F, 129.0F),
      ring(1120.0F, 535.0F, 236.0F, 123.0F),
      ring(1150.0F, 535.0F, 210.0F, 110.0F),
      ring(1175.0F, 535.0F, 178.0F, 98.0F)
   );
   public static final MeshGeometry RIGHT_ARM = mesh(
      274.0F,
      modelY(800.0F),
      ring(775.0F, 258.0F, 47.0F, 42.0F),
      ring(825.0F, 241.0F, 50.0F, 42.0F),
      ring(905.0F, 221.0F, 42.0F, 37.0F),
      ring(990.0F, 216.0F, 36.0F, 33.0F),
      ring(1050.0F, 219.0F, 30.0F, 28.0F),
      ring(1115.0F, 231.0F, 30.0F, 28.0F),
      ring(1140.0F, 237.0F, 23.0F, 23.0F)
   );
   public static final MeshGeometry LEFT_ARM = mesh(
      796.0F,
      modelY(800.0F),
      ring(775.0F, 812.0F, 47.0F, 42.0F),
      ring(825.0F, 829.0F, 50.0F, 42.0F),
      ring(905.0F, 850.0F, 42.0F, 37.0F),
      ring(990.0F, 855.0F, 36.0F, 33.0F),
      ring(1050.0F, 852.0F, 30.0F, 28.0F),
      ring(1115.0F, 840.0F, 30.0F, 28.0F),
      ring(1140.0F, 834.0F, 23.0F, 23.0F)
   );
   public static final MeshGeometry RIGHT_LEG = mesh(
      420.0F,
      modelY(1150.0F),
      ring(1125.0F, 428.0F, 62.0F, 52.0F),
      ring(1180.0F, 426.0F, 66.0F, 54.0F),
      ring(1240.0F, 418.0F, 60.0F, 50.0F),
      ring(1290.0F, 397.0F, 61.0F, 51.0F),
      ring(1325.0F, 382.0F, 78.0F, 61.0F),
      ring(1350.0F, 382.0F, 91.0F, 68.0F),
      ring(1360.0F, 386.0F, 80.0F, 62.0F)
   );
   public static final MeshGeometry LEFT_LEG = mesh(
      650.0F,
      modelY(1150.0F),
      ring(1125.0F, 642.0F, 62.0F, 52.0F),
      ring(1180.0F, 644.0F, 66.0F, 54.0F),
      ring(1240.0F, 652.0F, 60.0F, 50.0F),
      ring(1290.0F, 673.0F, 61.0F, 51.0F),
      ring(1325.0F, 688.0F, 78.0F, 61.0F),
      ring(1350.0F, 688.0F, 91.0F, 68.0F),
      ring(1360.0F, 684.0F, 80.0F, 62.0F)
   );

   public static float headPivotY() {
      return modelY(760.0F);
   }

   public static float armPivotX(boolean right) {
      return modelX(right ? 274.0F : 796.0F);
   }

   public static float armPivotY() {
      return modelY(800.0F);
   }

   public static float legPivotX(boolean right) {
      return modelX(right ? 420.0F : 650.0F);
   }

   public static float legPivotY() {
      return modelY(1150.0F);
   }

   public static void submit(RigModel model, PoseStack pose, SubmitNodeCollector collector, RenderType layer, int light, int overlay, int color) {
      pose.pushPose();
      model.root.translateAndRotate(pose);
      submitPart(model.body, BODY, pose, collector, layer, light, overlay, color);
      submitPart(model.head, HEAD, pose, collector, layer, light, overlay, color);
      submitPart(model.rightArm, RIGHT_ARM, pose, collector, layer, light, overlay, color);
      submitPart(model.leftArm, LEFT_ARM, pose, collector, layer, light, overlay, color);
      submitPart(model.rightLeg, RIGHT_LEG, pose, collector, layer, light, overlay, color);
      submitPart(model.leftLeg, LEFT_LEG, pose, collector, layer, light, overlay, color);
      pose.popPose();
   }

   public static void renderGhost(RigModel model, PoseStack pose, VertexConsumer consumer, int color) {
      pose.pushPose();
      model.root.translateAndRotate(pose);
      renderPart(model.body, BODY, pose, consumer, color);
      renderPart(model.head, HEAD, pose, consumer, color);
      renderPart(model.rightArm, RIGHT_ARM, pose, consumer, color);
      renderPart(model.leftArm, LEFT_ARM, pose, consumer, color);
      renderPart(model.rightLeg, RIGHT_LEG, pose, consumer, color);
      renderPart(model.leftLeg, LEFT_LEG, pose, consumer, color);
      pose.popPose();
   }

   public static void submitPart(
      ModelPart bone, MeshGeometry mesh, PoseStack pose, SubmitNodeCollector collector, RenderType layer, int light, int overlay, int color
   ) {
      pose.pushPose();
      bone.translateAndRotate(pose);
      collector.submitCustomGeometry(pose, layer, (matrix, consumer) -> mesh.render(matrix, consumer, light, overlay, color));
      pose.popPose();
   }

   public static void renderPart(ModelPart bone, MeshGeometry mesh, PoseStack pose, VertexConsumer consumer, int color) {
      pose.pushPose();
      bone.translateAndRotate(pose);
      mesh.render(pose.last(), consumer, 15728880, 0, color);
      pose.popPose();
   }

   public static void renderPart(ModelPart bone, MeshGeometry mesh, PoseStack pose, VertexConsumer consumer, int light, int overlay, int color) {
      pose.pushPose();
      bone.translateAndRotate(pose);
      mesh.render(pose.last(), consumer, light, overlay, color);
      pose.popPose();
   }

   public static float modelX(float photoX) {
      return (photoX - 535.0F) * 0.024767801F;
   }

   public static float modelY(float photoY) {
      return (photoY - 68.0F) * 0.024767801F - 8.0F;
   }

   public static Ring ring(float y, float x, float radiusX, float radiusZ) {
      return new Ring(y, x, radiusX, radiusZ);
   }

   public static MeshGeometry mesh(float pivotX, float pivotY, Ring... rings) {
      List<Vertice> vertices = new ArrayList<>();

      for (int j = 0; j < rings.length - 1; j++) {
         Ring top = rings[j];
         Ring bottom = rings[j + 1];

         for (int i = 0; i < 24; i++) {
            boolean back = i >= 12;
            Vertice a = vertex(top, i, pivotX, pivotY, back);
            Vertice b = vertex(bottom, i, pivotX, pivotY, back);
            Vertice c = vertex(bottom, i + 1, pivotX, pivotY, back);
            Vertice d = vertex(top, i + 1, pivotX, pivotY, back);
            vertices.add(a);
            vertices.add(b);
            vertices.add(c);
            vertices.add(d);
         }
      }

      addEnd(vertices, rings[0], pivotX, pivotY, true);
      addEnd(vertices, rings[rings.length - 1], pivotX, pivotY, false);
      return new MeshGeometry(vertices.toArray(Vertice[]::new));
   }

   public static void addEnd(List<Vertice> vertices, Ring ring, float pivotX, float pivotY, boolean top) {
      float y = (modelY(ring.y()) - pivotY) / 16.0F;
      float x = (modelX(ring.x()) - modelX(pivotX)) / 16.0F;
      float u = ring.x() * 4.608295E-4F;
      float v = ring.y() * 6.896552E-4F;
      float normalY = top ? -1.0F : 1.0F;
      Vertice center = new Vertice(x, y, 0.0F, u, v, 0.0F, normalY, 0.0F);

      for (int i = 0; i < 24; i++) {
         Vertice first = vertex(ring, i, pivotX, pivotY, i >= 12);
         Vertice second = vertex(ring, i + 1, pivotX, pivotY, i >= 12);
         first = first.withNormal(0.0F, normalY, 0.0F);
         second = second.withNormal(0.0F, normalY, 0.0F);
         vertices.add(center);
         vertices.add(top ? first : second);
         vertices.add(top ? second : first);
         vertices.add(center);
      }
   }

   public static Vertice vertex(Ring ring, int index, float pivotX, float pivotY, boolean back) {
      double theta = (-Math.PI / 2) + (Math.PI * 2) * index / 24.0;
      float sine = (float)Math.sin(theta);
      float cosine = (float)Math.cos(theta);
      float imageX = ring.x() + ring.radiusX() * sine;
      float x = (modelX(imageX) - modelX(pivotX)) / 16.0F;
      float y = (modelY(ring.y()) - pivotY) / 16.0F;
      float z = -ring.radiusZ() * 0.024767801F * cosine / 16.0F;
      float nx = sine / ring.radiusX();
      float nz = -cosine / ring.radiusZ();
      float norm = (float)Math.sqrt(nx * nx + nz * nz);
      return new Vertice(x, y, z, (back ? 0.5F : 0.0F) + imageX * 4.608295E-4F, ring.y() * 6.896552E-4F, nx / norm, 0.0F, nz / norm);
   }
}
