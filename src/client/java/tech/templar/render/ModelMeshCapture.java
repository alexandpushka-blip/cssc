package tech.templar.render;
import tech.templar.util.render.Boxe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;

public final class ModelMeshCapture {
   public static final int MAX_VERTICES = 24000;
   public static final float CORNER_EPS = 1.0E-4F;
   public static final CaptureVertexConsumer CONSUMER = new CaptureVertexConsumer();
   public static final PoseStack POSE = new PoseStack();
   public static PlayerModel wideModel;
   public static PlayerModel slimModel;

   public static List<Boxe> capture(AbstractClientPlayer player, float partialTick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return Collections.emptyList();
      }

      if (mc.getEntityRenderDispatcher().extractEntity(player, partialTick) instanceof AvatarRenderState state && state.skin != null) {
         PlayerModel model = model(state.skin.model() == PlayerModelType.SLIM);
         model.setupAnim(state);
         model.hat.visible = false;
         model.jacket.visible = false;
         model.leftSleeve.visible = false;
         model.rightSleeve.visible = false;
         model.leftPants.visible = false;
         model.rightPants.visible = false;
         POSE.setIdentity();
         POSE.pushPose();
         applyEntityTransform(state, POSE);
         CONSUMER.reset(24000, state.skin.body().texturePath());
         int light = 15728880;
         int overlay = OverlayTexture.NO_OVERLAY;
         if (model.head.visible) {
            model.head.render(POSE, CONSUMER, light, overlay, -1);
         }

         if (model.body.visible) {
            model.body.render(POSE, CONSUMER, light, overlay, -1);
         }

         if (model.rightArm.visible) {
            model.rightArm.render(POSE, CONSUMER, light, overlay, -1);
         }

         if (model.leftArm.visible) {
            model.leftArm.render(POSE, CONSUMER, light, overlay, -1);
         }

         if (model.rightLeg.visible) {
            model.rightLeg.render(POSE, CONSUMER, light, overlay, -1);
         }

         if (model.leftLeg.visible) {
            model.leftLeg.render(POSE, CONSUMER, light, overlay, -1);
         }

         POSE.popPose();
         return buildBoxes(CONSUMER);
      } else {
         return Collections.emptyList();
      }
   }

   public static PlayerModel model(boolean slim) {
      Minecraft mc = Minecraft.getInstance();
      if (slim) {
         if (slimModel == null) {
            slimModel = new PlayerModel(LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, true), 64, 64).bakeRoot(), true);
         }

         return slimModel;
      } else {
         if (wideModel == null) {
            wideModel = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
         }

         return wideModel;
      }
   }

   public static void applyEntityTransform(AvatarRenderState state, PoseStack pose) {
      float entityScale = state.scale;
      pose.scale(entityScale, entityScale, entityScale);
      pose.mulPose(Axis.YP.rotationDegrees(180.0F - state.bodyRot));
      if (state.deathTime > 0.0F) {
         float fall = Mth.clamp(Mth.sqrt((state.deathTime - 1.0F) / 20.0F * 1.6F), 0.0F, 1.0F);
         pose.mulPose(Axis.ZP.rotationDegrees(fall * 90.0F));
      } else if (state.isAutoSpinAttack) {
         pose.mulPose(Axis.XP.rotationDegrees(-90.0F - state.xRot));
         pose.mulPose(Axis.YP.rotationDegrees(state.ageInTicks * -75.0F));
      } else if (state.isFallFlying) {
         float flight = state.fallFlyingScale();
         pose.mulPose(Axis.XP.rotationDegrees(flight * (-90.0F - state.xRot)));
         if (state.shouldApplyFlyingYRot) {
            pose.mulPose(Axis.YP.rotation(state.flyingYRot));
         }
      } else if (state.swimAmount > 0.0F) {
         float target = state.isInWater ? -90.0F - state.xRot : -90.0F;
         pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(state.swimAmount, 0.0F, target)));
         if (state.isVisuallySwimming) {
            pose.translate(0.0F, -1.0F, 0.3F);
         }
      }

      pose.scale(-1.0F, -1.0F, 1.0F);
      pose.scale(0.9375F, 0.9375F, 0.9375F);
      pose.translate(0.0F, -1.501F, 0.0F);
   }

   public static List<Boxe> buildBoxes(CaptureVertexConsumer consumer) {
      float[] positions = consumer.positions.elements();
      float[] uvs = consumer.uvs.elements();
      int quadCount = consumer.vertexCount() / 4;
      ArrayList<Boxe> result = new ArrayList<>();
      int q = 0;

      while (q < quadCount) {
         int take = q + 6 <= quadCount && uniqueCorners(positions, q, 6) == 8 ? 6 : 1;
         result.add(makeBox(positions, uvs, q, take, consumer.texture));
         q += take;
      }

      return result;
   }

   public static int uniqueCorners(float[] positions, int quad, int count) {
      int vertices = count * 4;
      int base = quad * 12;
      int unique = 0;

      for (int i = 0; i < vertices; i++) {
         int io = base + i * 3;
         float x = positions[io];
         float y = positions[io + 1];
         float z = positions[io + 2];
         boolean seen = false;

         for (int j = 0; j < i; j++) {
            int jo = base + j * 3;
            if (Math.abs(positions[jo] - x) < 1.0E-4F && Math.abs(positions[jo + 1] - y) < 1.0E-4F && Math.abs(positions[jo + 2] - z) < 1.0E-4F) {
               seen = true;
               break;
            }
         }

         if (!seen) {
            if (++unique > 8) {
               return unique;
            }
         }
      }

      return unique;
   }

   public static Boxe makeBox(float[] positions, float[] allUvs, int quad, int count, Identifier texture) {
      int vertices = count * 4;
      int posBase = quad * 12;
      float cx = 0.0F;
      float cy = 0.0F;
      float cz = 0.0F;

      for (int i = 0; i < vertices; i++) {
         cx += positions[posBase + i * 3];
         cy += positions[posBase + i * 3 + 1];
         cz += positions[posBase + i * 3 + 2];
      }

      cx /= vertices;
      cy /= vertices;
      cz /= vertices;
      float[] verts = new float[vertices * 3];
      float[] uvs = new float[vertices * 2];

      for (int i = 0; i < vertices; i++) {
         verts[i * 3] = positions[posBase + i * 3] - cx;
         verts[i * 3 + 1] = positions[posBase + i * 3 + 1] - cy;
         verts[i * 3 + 2] = positions[posBase + i * 3 + 2] - cz;
         uvs[i * 2] = allUvs[(quad * 4 + i) * 2];
         uvs[i * 2 + 1] = allUvs[(quad * 4 + i) * 2 + 1];
      }

      return new Boxe(cx, cy, cz, verts, uvs, texture, count);
   }
}
