package tech.templar.render;
import tech.templar.util.player.Selected;
import tech.templar.util.render.WindMode;
import tech.templar.util.world.Simulation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class CapeGeometrySubmitter {
   public static final int SEGMENTS = 16;
   public static final float CAPE_THICKNESS = 0.015625F;
   public static final Simulation simulation = new Simulation();
   public static LocalPlayer trackedPlayer;
   public static ClientLevel trackedLevel;
   public static int lastTick;
   public static double lastPlayerX;
   public static double lastPlayerY;
   public static double lastPlayerZ;

   public static void submit(
      SubmitNodeCollector collector, PoseStack pose, RenderType renderType, AvatarRenderState state, int light, int overlay, int outlineColor
   ) {
      Minecraft client = Minecraft.getInstance();
      LocalPlayer player = client.player;
      if (player != null && client.level != null && state.skin != null && state.skin.cape() != null) {
         if (trackedPlayer != player || trackedLevel != client.level) {
            reset(client);
         }

         float alpha = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         boolean windActive = player != null && player.onGround() && CapePhysicsConfig.WIND_MODE == WindMode.WAVES;
         long phase = (long)((player.tickCount + alpha) * 50.0 / (player.isInWater() ? 9 : 3)) % 360L;
         float[] mesh = buildMesh(alpha, windActive, phase);
         boolean fullImage = state.skin.cape().texturePath().equals(Selected.WHITE.texture().texturePath());
         collector.submitCustomGeometry(pose, renderType, (matrix, consumer) -> renderMesh(matrix, consumer, mesh, light, overlay, -1, fullImage));
         if (outlineColor != 0 && state.skin.cape() != null) {
            collector.submitCustomGeometry(
               pose,
               RenderTypes.outline(state.skin.cape().texturePath()),
               (matrix, consumer) -> renderMesh(matrix, consumer, mesh, light, overlay, outlineColor, fullImage)
            );
         }
      }
   }

   public static void tick(Minecraft client) {
      LocalPlayer player = client.player;
      if (player == null || client.level == null) {
         trackedPlayer = null;
         trackedLevel = null;
      } else if (!client.isPaused()) {
         if (trackedPlayer == player && trackedLevel == client.level) {
            advance(
               player.tickCount,
               player.getX(),
               player.getY(),
               player.getZ(),
               player.yBodyRot,
               player.isCrouching(),
               player.isInWater(),
               player.isSwimming(),
               player.getXRot()
            );
         } else {
            reset(client);
         }
      }
   }

   public static void advance(int tick, double x, double y, double z, float bodyYaw, boolean crouching, boolean inWater, boolean swimming, float pitch) {
      if (lastTick != tick) {
         lastTick = tick;
         double dx = x - lastPlayerX;
         double dy = y - lastPlayerY;
         double dz = z - lastPlayerZ;
         lastPlayerX = x;
         lastPlayerY = y;
         lastPlayerZ = z;
         if (dx * dx + dy * dy + dz * dz > 64.0) {
            simulation.reset();
         } else {
            simulation.step((float)dx, (float)dy, (float)dz, bodyYaw, crouching, inWater, swimming, pitch);
         }
      }
   }

   public static void reset(Minecraft client) {
      trackedPlayer = client.player;
      trackedLevel = client.level;
      lastTick = trackedPlayer.tickCount;
      lastPlayerX = trackedPlayer.getX();
      lastPlayerY = trackedPlayer.getY();
      lastPlayerZ = trackedPlayer.getZ();
      simulation.reset();
   }

   public static float[] buildMesh(float alpha, boolean windActive, long phase) {
      float[] mesh = new float[204];
      float baseX = simulation.lerpX(0, alpha);
      float baseY = simulation.lerpY(0, alpha);
      float baseZ = simulation.lerpZ(0, alpha);
      Matrix4f transform = new Matrix4f();
      Vector3f vertex = new Vector3f();

      for (int part = 0; part < 16; part++) {
         float x = Math.min(0.0F, simulation.lerpX(part, alpha) - baseX);
         float y = baseY - part - simulation.lerpY(part, alpha);
         float z = baseZ - simulation.lerpZ(part, alpha);
         int anglePart = Math.min(part, 14);
         float deltaX = simulation.lerpX(anglePart + 1, alpha) - simulation.lerpX(anglePart, alpha);
         float deltaY = simulation.lerpY(anglePart + 1, alpha) - simulation.lerpY(anglePart, alpha);
         float rotation = (float)Math.atan2(deltaX, deltaY) + (float) Math.PI;
         float wind = windActive ? (float)Math.sin(Math.toRadians((part + 1.0F) / 16.0F * 360.0F - (float)phase)) * 3.0F : 0.0F;
         transform.identity()
            .translate(0.0F, 0.0F, 0.125F)
            .rotateX((float)Math.toRadians(6.0F + wind))
            .rotateY((float) Math.PI)
            .translate(-z / 16.0F, y / 16.0F, x / 16.0F)
            .translate(0.0F, 0.0078125F + part / 16.0F, -0.0078125F)
            .rotateX(-rotation)
            .translate(0.0F, -part / 16.0F - 0.0078125F, 0.0078125F);
         if (part == 0) {
            writeRow(mesh, 0, transform, 0.0F, vertex);
         }

         writeRow(mesh, part + 1, transform, (part + 1.0F) * 0.96F / 16.0F, vertex);
      }

      return mesh;
   }

   public static void writeRow(float[] mesh, int row, Matrix4f transform, float y, Vector3f vertex) {
      for (int corner = 0; corner < 4; corner++) {
         float x = corner != 0 && corner != 3 ? 0.3F : -0.3F;
         float z = corner < 2 ? 0.0F : -0.015625F;
         transform.transformPosition(x, y, z, vertex);
         int offset = row * 12 + corner * 3;
         mesh[offset] = vertex.x;
         mesh[offset + 1] = vertex.y;
         mesh[offset + 2] = vertex.z;
      }
   }

   public static void renderMesh(
      com.mojang.blaze3d.vertex.PoseStack.Pose pose, VertexConsumer out, float[] mesh, int light, int overlay, int tint, boolean fullImage
   ) {
      float imageMinU = 0.1875F;
      float imageMaxU = 0.8125F;

      for (int part = 0; part < 16; part++) {
         int top = part * 4;
         int bottom = (part + 1) * 4;
         float v0 = fullImage ? part / 16.0F : (part + 1.0F) / 32.0F;
         float v1 = fullImage ? (part + 1.0F) / 16.0F : (part + 2.0F) / 32.0F;
         quad(
            pose, out, mesh, top, top + 1, bottom + 1, bottom, fullImage ? imageMinU : 0.1875F, fullImage ? imageMaxU : 0.34375F, v0, v1, tint, light, overlay
         );
         quad(
            pose,
            out,
            mesh,
            top + 2,
            top + 3,
            bottom + 3,
            bottom + 2,
            fullImage ? imageMinU : 0.015625F,
            fullImage ? imageMaxU : 0.171875F,
            v0,
            v1,
            tint,
            light,
            overlay
         );
         quad(
            pose,
            out,
            mesh,
            top + 3,
            top,
            bottom,
            bottom + 3,
            fullImage ? imageMinU : 0.0F,
            fullImage ? imageMinU + 0.005F : 0.015625F,
            v0,
            v1,
            tint,
            light,
            overlay
         );
         quad(
            pose,
            out,
            mesh,
            top + 1,
            top + 2,
            bottom + 2,
            bottom + 1,
            fullImage ? imageMaxU - 0.005F : 0.171875F,
            fullImage ? imageMaxU : 0.1875F,
            v0,
            v1,
            tint,
            light,
            overlay
         );
      }

      quad(
         pose,
         out,
         mesh,
         3,
         2,
         1,
         0,
         fullImage ? imageMinU : 0.015625F,
         fullImage ? imageMaxU : 0.171875F,
         0.0F,
         fullImage ? 0.005F : 0.03125F,
         tint,
         light,
         overlay
      );
      int bottom = 64;
      quad(
         pose,
         out,
         mesh,
         bottom,
         bottom + 1,
         bottom + 2,
         bottom + 3,
         fullImage ? imageMinU : 0.171875F,
         fullImage ? imageMaxU : 0.328125F,
         fullImage ? 0.995F : 0.0F,
         fullImage ? 1.0F : 0.03125F,
         tint,
         light,
         overlay
      );
   }

   public static void quad(
      com.mojang.blaze3d.vertex.PoseStack.Pose pose,
      VertexConsumer out,
      float[] mesh,
      int a,
      int b,
      int c,
      int d,
      float u0,
      float u1,
      float v0,
      float v1,
      int color,
      int light,
      int overlay
   ) {
      int ai = a * 3;
      int bi = b * 3;
      int di = d * 3;
      float ux = mesh[bi] - mesh[ai];
      float uy = mesh[bi + 1] - mesh[ai + 1];
      float uz = mesh[bi + 2] - mesh[ai + 2];
      float vx = mesh[di] - mesh[ai];
      float vy = mesh[di + 1] - mesh[ai + 1];
      float vz = mesh[di + 2] - mesh[ai + 2];
      float nx = uy * vz - uz * vy;
      float ny = uz * vx - ux * vz;
      float nz = ux * vy - uy * vx;
      float length = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
      if (length > 1.0E-6F) {
         nx /= length;
         ny /= length;
         nz /= length;
      }

      vertex(out, pose, mesh, a, u0, v0, color, light, overlay, nx, ny, nz);
      vertex(out, pose, mesh, b, u1, v0, color, light, overlay, nx, ny, nz);
      vertex(out, pose, mesh, c, u1, v1, color, light, overlay, nx, ny, nz);
      vertex(out, pose, mesh, d, u0, v1, color, light, overlay, nx, ny, nz);
   }

   public static void vertex(
      VertexConsumer out,
      com.mojang.blaze3d.vertex.PoseStack.Pose pose,
      float[] mesh,
      int index,
      float u,
      float v,
      int color,
      int light,
      int overlay,
      float nx,
      float ny,
      float nz
   ) {
      int offset = index * 3;
      out.addVertex(pose, mesh[offset], mesh[offset + 1], mesh[offset + 2])
         .setColor(color)
         .setUv(u, v)
         .setOverlay(overlay)
         .setLight(light)
         .setNormal(pose, nx, ny, nz);
   }
}
