package tech.templar.render.core;
import tech.templar.render.VertexPacker;
import tech.templar.util.render.Origin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.SplittableRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;

public final class Mesh {
   public static PlayerModel wide;
   public static PlayerModel slim;
   public final Identifier skin;
   public final float minY;
   public final float maxY;
   public final float[] vertices;
   public final float[] areas;
   public final float totalArea;
   public final float[] clipped = new float[30];

   public Mesh(Identifier skin, float[] vertices) {
      this.skin = skin;
      this.vertices = vertices;
      float bottom = Float.POSITIVE_INFINITY;
      float top = Float.NEGATIVE_INFINITY;

      for (int i = 1; i < vertices.length; i += 5) {
         bottom = Math.min(bottom, vertices[i]);
         top = Math.max(top, vertices[i]);
      }

      this.minY = bottom;
      this.maxY = top;
      this.areas = new float[vertices.length / 20];
      float sum = 0.0F;

      for (int q = 0; q < this.areas.length; q++) {
         int p = q * 20;
         float ax = vertices[p + 5] - vertices[p];
         float ay = vertices[p + 6] - vertices[p + 1];
         float az = vertices[p + 7] - vertices[p + 2];
         float bx = vertices[p + 15] - vertices[p];
         float by = vertices[p + 16] - vertices[p + 1];
         float bz = vertices[p + 17] - vertices[p + 2];
         float x = ay * bz - az * by;
         float y = az * bx - ax * bz;
         float z = ax * by - ay * bx;
         sum += (float)Math.sqrt(x * x + y * y + z * z);
         this.areas[q] = sum;
      }

      this.totalArea = sum;
   }

   public static Mesh capture(AbstractClientPlayer player) {
      if (Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(player, 1.0F) instanceof AvatarRenderState state && state.skin != null) {
         boolean thin = state.skin.model() == PlayerModelType.SLIM;
         PlayerModel model;
         if (thin) {
            if (slim == null) {
               slim = bake(true);
            }

            model = slim;
         } else {
            if (wide == null) {
               wide = bake(false);
            }

            model = wide;
         }

         return capture(model, state, state.skin.body().texturePath());
      } else {
         return null;
      }
   }

   public static PlayerModel bake(boolean thin) {
      return new PlayerModel(LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, thin), 64, 64).bakeRoot(), thin);
   }

   public static Mesh capture(PlayerModel model, AvatarRenderState state, Identifier skin) {
      model.setupAnim(state);
      model.hat.visible = model.jacket.visible = model.leftSleeve.visible = model.rightSleeve.visible = false;
      model.leftPants.visible = model.rightPants.visible = false;
      PoseStack pose = new PoseStack();
      pose.scale(state.scale, state.scale, state.scale);
      pose.mulPose(Axis.YP.rotationDegrees(180.0F - state.bodyRot));
      if (state.isFallFlying) {
         pose.mulPose(Axis.XP.rotationDegrees(state.fallFlyingScale() * (-90.0F - state.xRot)));
         if (state.shouldApplyFlyingYRot) {
            pose.mulPose(Axis.YP.rotation(state.flyingYRot));
         }
      } else if (state.swimAmount > 0.0F) {
         pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(state.swimAmount, 0.0F, state.isInWater ? -90.0F - state.xRot : -90.0F)));
         if (state.isVisuallySwimming) {
            pose.translate(0.0F, -1.0F, 0.3F);
         }
      }

      pose.scale(-0.9375F, -0.9375F, 0.9375F);
      pose.translate(0.0F, -1.501F, 0.0F);
      VertexPacker consumer = new VertexPacker();
      model.head.render(pose, consumer, 15728880, 0, -1);
      model.body.render(pose, consumer, 15728880, 0, -1);
      model.rightArm.render(pose, consumer, 15728880, 0, -1);
      model.leftArm.render(pose, consumer, 15728880, 0, -1);
      model.rightLeg.render(pose, consumer, 15728880, 0, -1);
      model.leftLeg.render(pose, consumer, 15728880, 0, -1);
      return consumer.data.isEmpty() ? null : new Mesh(skin, consumer.data.toFloatArray());
   }

   public Origin sample(SplittableRandom random) {
      float area = random.nextFloat() * this.totalArea;
      int face = 0;

      while (face < this.areas.length - 1 && this.areas[face] < area) {
         face++;
      }

      int p = face * 20;
      float u = random.nextFloat();
      float v = random.nextFloat();
      return new Origin(
         this.vertices[p] + (this.vertices[p + 5] - this.vertices[p]) * u + (this.vertices[p + 15] - this.vertices[p]) * v,
         this.vertices[p + 1] + (this.vertices[p + 6] - this.vertices[p + 1]) * u + (this.vertices[p + 16] - this.vertices[p + 1]) * v,
         this.vertices[p + 2] + (this.vertices[p + 7] - this.vertices[p + 2]) * u + (this.vertices[p + 17] - this.vertices[p + 2]) * v
      );
   }

   public void emit(VertexConsumer out, double dx, double dy, double dz, float lowerY, float upperY, float scale, int tint) {
      float center = (this.minY + this.maxY) * 0.5F;

      for (int face = 0; face < this.vertices.length; face += 20) {
         if (lowerY <= this.minY && upperY >= this.maxY) {
            for (int v = 0; v < 4; v++) {
               vertex(out, this.vertices, face + v * 5, dx, dy, dz, center, scale, tint);
            }
         } else {
            boolean keepBelow = upperY < this.maxY;
            float boundary = keepBelow ? upperY : lowerY;
            int count = 0;

            for (int i = 0; i < 4; i++) {
               int a = face + (i + 3) % 4 * 5;
               int b = face + i * 5;
               boolean insideA = keepBelow ? this.vertices[a + 1] <= boundary : this.vertices[a + 1] >= boundary;
               boolean insideB = keepBelow ? this.vertices[b + 1] <= boundary : this.vertices[b + 1] >= boundary;
               if (insideA != insideB) {
                  float t = (boundary - this.vertices[a + 1]) / (this.vertices[b + 1] - this.vertices[a + 1]);

                  for (int axis = 0; axis < 5; axis++) {
                     this.clipped[count * 5 + axis] = Mth.lerp(t, this.vertices[a + axis], this.vertices[b + axis]);
                  }

                  count++;
               }

               if (insideB) {
                  System.arraycopy(this.vertices, b, this.clipped, count * 5, 5);
                  count++;
               }
            }

            for (int i = 1; i < count - 1; i++) {
               vertex(out, this.clipped, 0, dx, dy, dz, center, scale, tint);
               vertex(out, this.clipped, i * 5, dx, dy, dz, center, scale, tint);
               vertex(out, this.clipped, (i + 1) * 5, dx, dy, dz, center, scale, tint);
               vertex(out, this.clipped, (i + 1) * 5, dx, dy, dz, center, scale, tint);
            }
         }
      }
   }

   public static void vertex(VertexConsumer out, float[] data, int i, double dx, double dy, double dz, float center, float scale, int tint) {
      out.addVertex((float)dx + data[i] * scale, (float)dy + center + (data[i + 1] - center) * scale, (float)dz + data[i + 2] * scale)
         .setColor(tint)
         .setUv(data[i + 3], data[i + 4]);
   }
}
