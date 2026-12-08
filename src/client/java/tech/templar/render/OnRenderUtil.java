package tech.templar.render;
import tech.templar.world.Entity;

import com.mojang.blaze3d.systems.RenderSystem;
import lombok.Generated;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

public final class OnRenderUtil implements BlurAware {
   public static Matrix4f modelViewMatrix;
   public static Matrix4f projectionMatrix;
   public static final Vector4f clipSpacePos = new Vector4f();
   public static final Matrix4f inverseProjection = new Matrix4f();
   public static final Matrix4f inverseModelView = new Matrix4f();
   public static final Vector4f nearPoint = new Vector4f();
   public static final Vector4f farPoint = new Vector4f();

   public static void onRender(Matrix4fc modelView, Matrix4f projection) {
      if (modelViewMatrix == null) {
         modelViewMatrix = new Matrix4f(modelView);
      } else {
         modelViewMatrix.set(modelView);
      }

      if (projectionMatrix == null) {
         projectionMatrix = new Matrix4f(projection);
      } else {
         projectionMatrix.set(projection);
      }
   }

   public static Vec2 worldToScreen(Vec3 worldCoords) {
      return worldToScreen(worldCoords.x, worldCoords.y, worldCoords.z);
   }

   public static Vec2 worldToScreen(double worldX, double worldY, double worldZ) {
      net.minecraft.client.Camera camera = mc.gameRenderer.mainCamera();
      Vec3 cameraPosition = camera.position();
      clipSpacePos.set((float)(worldX - cameraPosition.x), (float)(worldY - cameraPosition.y), (float)(worldZ - cameraPosition.z), 1.0F);
      clipSpacePos.mul(modelViewMatrix).mul(projectionMatrix);
      if (clipSpacePos.w <= 0.0F) {
         return null;
      }

      clipSpacePos.div(clipSpacePos.w);
      float screenX = (clipSpacePos.x + 1.0F) / 2.0F * mc.getWindow().getScreenWidth();
      float screenY = (1.0F - clipSpacePos.y) / 2.0F * mc.getWindow().getScreenHeight();
      return new Vec2(screenX, screenY);
   }

   public static Vector4f worldToClip(Vec3 worldCoords) {
      if (modelViewMatrix != null && projectionMatrix != null && worldCoords != null) {
         net.minecraft.client.Camera camera = mc.gameRenderer.mainCamera();
         Vec3 cameraPosition = camera.position();
         return new Vector4f(
               (float)(worldCoords.x - cameraPosition.x), (float)(worldCoords.y - cameraPosition.y), (float)(worldCoords.z - cameraPosition.z), 1.0F
            )
            .mul(modelViewMatrix)
            .mul(projectionMatrix);
      } else {
         return null;
      }
   }

   public static float projectionScaleY() {
      return projectionMatrix == null ? 1.428F : projectionMatrix.m11();
   }

   public static Vec3 crosshairOffset(float forward) {
      if (modelViewMatrix != null && projectionMatrix != null) {
         inverseProjection.set(projectionMatrix).invert();
         inverseModelView.set(modelViewMatrix).invert();
         float farDepth = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne() ? 1.0E-6F : -0.999999F;
         unprojectCenter(1.0F, inverseProjection, inverseModelView, nearPoint);
         unprojectCenter(farDepth, inverseProjection, inverseModelView, farPoint);
         double originX = nearPoint.x;
         double originY = nearPoint.y;
         double originZ = nearPoint.z;
         double rayX = farPoint.x - nearPoint.x;
         double rayY = farPoint.y - nearPoint.y;
         double rayZ = farPoint.z - nearPoint.z;
         double rayLengthSqr = rayX * rayX + rayY * rayY + rayZ * rayZ;
         if (rayLengthSqr < 1.0E-8) {
            return null;
         }

         double rayLength = Math.sqrt(rayLengthSqr);
         double directionX = rayX / rayLength;
         double directionY = rayY / rayLength;
         double directionZ = rayZ / rayLength;
         double along = originX * directionX + originY * directionY + originZ * directionZ;
         double originLengthSqr = originX * originX + originY * originY + originZ * originZ;
         double discriminant = along * along - (originLengthSqr - forward * forward);
         if (discriminant < 0.0) {
            return new Vec3(directionX * forward, directionY * forward, directionZ * forward);
         }

         double distance = -along + Math.sqrt(discriminant);
         return new Vec3(originX + directionX * distance, originY + directionY * distance, originZ + directionZ * distance);
      } else {
         return null;
      }
   }

   public static void unprojectCenter(float depth, Matrix4f inverseProjection, Matrix4f inverseModelView, Vector4f output) {
      output.set(0.0F, 0.0F, depth, 1.0F).mul(inverseProjection).mul(inverseModelView);
      if (output.w != 0.0F) {
         output.div(output.w);
      }
   }

   public static Vec3 getInterpolatedPos(net.minecraft.world.entity.Entity entity, float tickDelta) {
      return new Vec3(
         Mth.lerp(tickDelta, entity.xOld, entity.getX()), Mth.lerp(tickDelta, entity.yOld, entity.getY()), Mth.lerp(tickDelta, entity.zOld, entity.getZ())
      );
   }

   public static Vec3 getInterpolatedPos(Vec3 prev, Vec3 pos, float tickDelta) {
      return new Vec3(Mth.lerp(tickDelta, prev.x, pos.x), Mth.lerp(tickDelta, prev.y, pos.y), Mth.lerp(tickDelta, prev.z, pos.z));
   }

   @Generated
   public OnRenderUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
