package tech.templar.util.io;
import tech.templar.util.math.KneeFlexionUtil;
import tech.templar.render.ArmMesh;
import tech.templar.render.Pose;
import tech.templar.render.RigModel;
import tech.templar.render.RiggedMesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;

public final class Imported extends RigModel {
   public static final Map<String, RiggedMesh> ASSETS = new HashMap<>();
   public final RiggedMesh mesh;
   public final ModelPart[] bones;
   public final float[] jointOffsets = new float[30];

   public static Imported create(String name, String resourceKey) {
      RiggedMesh mesh = asset(resourceKey);
      return new Imported(resourceKey, mesh, bones(mesh));
   }

   public static RiggedMesh asset(String name) {
      return ASSETS.computeIfAbsent(name, key -> {
         String resource = "/assets/templar/models/custommodels/" + key + ".jpm.gz";

         try (InputStream stream = Imported.class.getResourceAsStream(resource)) {
            if (stream == null) {
               throw new IOException("Missing " + resource);
            } else {
               return RiggedMesh.read(stream);
            }
         } catch (IOException ex) {
            throw new IllegalStateException("Cannot load custom player model " + key, ex);
         }
      });
   }

   public Imported(String resourceKey, RiggedMesh mesh, ModelPart[] parts) {
      super(
         Identifier.fromNamespaceAndPath("templar", "textures/custommodels/" + resourceKey + ".png"),
         parts[0],
         parts[1],
         parts[2],
         parts[3],
         parts[4],
         parts[5],
         parts[6],
         new ModelPart[]{parts[1]}
      );
      this.mesh = mesh;
      this.bones = parts;
   }

   public static ModelPart[] bones(RiggedMesh mesh) {
      ModelPart[] parts = new ModelPart[11];

      for (int i = 0; i < parts.length; i++) {
         parts[i] = new ModelPart(List.of(), Map.of());
         if (i > 0) {
            parts[i].x = mesh.pivots[(i - 1) * 3] * 16.0F;
            parts[i].y = mesh.pivots[(i - 1) * 3 + 1] * 16.0F;
            parts[i].z = mesh.pivots[(i - 1) * 3 + 2] * 16.0F;
         }
      }

      return parts;
   }

   public static float headRim(String name) {
      return -0.5F - asset(name).pivots[1];
   }

   public void correctHand(HumanoidArm arm, PoseStack pose) {
      int side = arm == HumanoidArm.LEFT ? 0 : 1;
      int pivot = (side == 0 ? 2 : 3) * 3;
      pose.translate(
         this.mesh.hands[side * 3] - this.mesh.pivots[pivot],
         KneeFlexionUtil.handOffsetY(this.mesh.hands[side * 3 + 1], this.mesh.pivots[pivot + 1]),
         this.mesh.hands[side * 3 + 2] - this.mesh.pivots[pivot + 2]
      );
   }

   public void applyHeldItem(HumanoidArm arm, PoseStack pose) {
      int side = arm == HumanoidArm.LEFT ? 0 : 1;
      ModelPart armPart = side == 0 ? this.leftArm : this.rightArm;
      pose.translate(armPart.x, armPart.y, armPart.z);
      rotateAtOrigin(armPart, pose);
      this.correctHand(arm, pose);
   }

   public void applyHeadAttachment(PoseStack pose) {
      pose.translate(this.head.x, this.head.y, this.head.z);
      rotateAtOrigin(this.head, pose);
   }

   public static void rotateAtOrigin(ModelPart part, PoseStack pose) {
      float x = part.x;
      float y = part.y;
      float z = part.z;
      part.x = part.y = part.z = 0.0F;

      try {
         part.translateAndRotate(pose);
      } finally {
         part.x = x;
         part.y = y;
         part.z = z;
      }
   }

   @Override
   public void copyAngles(PlayerModel vanilla) {
      super.copyAngles(vanilla);
      this.copyJointOffset(0, vanilla.head);
      this.copyJointOffset(1, vanilla.body);
      this.copyJointOffset(2, vanilla.leftArm);
      this.copyJointOffset(3, vanilla.rightArm);
      this.copyJointOffset(4, vanilla.leftLeg);
      this.copyJointOffset(5, vanilla.rightLeg);
      float[] targets = this.mesh.posedPivots(this.angles(), this.jointOffsets);

      for (int i = 1; i < this.bones.length; i++) {
         this.bones[i].x = targets[(i - 1) * 3] * 16.0F;
         this.bones[i].y = targets[(i - 1) * 3 + 1] * 16.0F;
         this.bones[i].z = targets[(i - 1) * 3 + 2] * 16.0F;
      }
   }

   public void copyJointOffset(int bone, ModelPart vanillaPart) {
      PartPose initial = vanillaPart.getInitialPose();
      int p = bone * 3;
      this.jointOffsets[p] = (vanillaPart.x - initial.x()) / 16.0F;
      this.jointOffsets[p + 1] = (vanillaPart.y - initial.y()) / 16.0F;
      this.jointOffsets[p + 2] = (vanillaPart.z - initial.z()) / 16.0F;
   }

   public float[][] angles() {
      float[][] angles = new float[10][3];

      for (int i = 0; i < 6; i++) {
         angles[i][0] = this.bones[i + 1].xRot;
         angles[i][1] = this.bones[i + 1].yRot;
         angles[i][2] = this.bones[i + 1].zRot;
      }

      angles[6][0] = this.knee(this.leftLeg.xRot);
      angles[7][0] = this.knee(this.rightLeg.xRot);
      angles[8][0] = -(this.leftLeg.xRot + angles[6][0]);
      angles[9][0] = -(this.rightLeg.xRot + angles[7][0]);
      return angles;
   }

   public float knee(float legAngle) {
      return KneeFlexionUtil.kneeFlexion(legAngle);
   }

   public boolean renderFirstPersonArm(PlayerModel vanilla, HumanoidArm side, PoseStack stack, SubmitNodeCollector collector, int light) {
      boolean left = side == HumanoidArm.LEFT;
      ArmMesh armMesh = this.mesh.firstPersonArm(left, this.angles(), this.jointOffsets);
      if (armMesh.indices().length == 0) {
         return false;
      }

      ModelPart arm = left ? vanilla.leftArm : vanilla.rightArm;
      PartPose originalPose = arm.storePose();

      try {
         arm.resetPose();
         arm.zRot = left ? -0.1F : 0.1F;
         stack.pushPose();

         try {
            arm.translateAndRotate(stack);
            collector.submitCustomGeometry(
               stack,
               RenderTypes.entityTranslucent(this.texture),
               (matrix, consumer) -> this.emit(armMesh.vertices(), armMesh.indices(), matrix, consumer, light, OverlayTexture.NO_OVERLAY, -1)
            );
         } finally {
            stack.popPose();
         }
      } finally {
         arm.loadPose(originalPose);
      }

      return true;
   }

   public void submit(PoseStack pose, SubmitNodeCollector collector, RenderType layer, int light, int overlay, int color, int outlineColor) {
      float[] vertices = this.mesh.pose(this.angles(), this.jointOffsets);
      collector.submitCustomGeometry(pose, layer, (matrix, consumer) -> this.emit(vertices, matrix, consumer, light, overlay, color));
      if (outlineColor != 0) {
         collector.submitCustomGeometry(
            pose, RenderTypes.outline(this.texture), (matrix, consumer) -> this.emit(vertices, matrix, consumer, light, overlay, outlineColor | 0xFF000000)
         );
      }
   }

   public void renderGhost(PoseStack pose, VertexConsumer consumer, int color) {
      this.emit(this.mesh.pose(this.angles(), this.jointOffsets), pose.last(), consumer, 15728880, 0, color);
   }

   public void emit(float[] posed, com.mojang.blaze3d.vertex.PoseStack.Pose matrix, VertexConsumer consumer, int light, int overlay, int color) {
      this.emit(posed, this.mesh.indices, matrix, consumer, light, overlay, color);
   }

   public void emit(float[] posed, int[] indices, com.mojang.blaze3d.vertex.PoseStack.Pose matrix, VertexConsumer consumer, int light, int overlay, int color) {
      for (int triangle = 0; triangle < indices.length; triangle += 3) {
         for (int corner = 0; corner < 4; corner++) {
            int vertex = indices[triangle + Math.min(corner, 2)];
            int p = vertex * 6;
            int uv = vertex * 18 + 6;
            consumer.addVertex(matrix, posed[p], posed[p + 1], posed[p + 2])
               .setColor(color)
               .setUv(this.mesh.vertices[uv], this.mesh.vertices[uv + 1])
               .setOverlay(overlay)
               .setLight(light)
               .setNormal(matrix, posed[p + 3], posed[p + 4], posed[p + 5]);
         }
      }
   }
}
