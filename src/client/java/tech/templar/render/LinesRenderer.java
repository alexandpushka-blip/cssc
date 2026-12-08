package tech.templar.render;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

/** Screen-sized ribbons cached once and uploaded in one draw for each blend pass. */
public final class LinesRenderer {
   private static final int STRIDE = 14;
   private static final int MAX_STROKES = 262144;
   private static final float HALF_WIDTH_PIXELS = 0.65F;
   private final Matrix4f modelView = new Matrix4f();
   private final Matrix4f viewProjection = new Matrix4f();
   private final Matrix4f inverseViewProjection = new Matrix4f();
   private final Matrix4f textureMatrix = new Matrix4f();
   private final Vector4f white = new Vector4f(1.0F);
   private final Vector3f offset = new Vector3f();
   private final Vector4f a = new Vector4f();
   private final Vector4f b = new Vector4f();
   private final Vector4f point = new Vector4f();
   private final Vector4f edge = new Vector4f();
   private float[] strokes = new float[4096 * STRIDE];
   private final GpuBufferSlice[] passVertices = new GpuBufferSlice[4];
   private ByteBuffer staging;
   private int strokeCount;
   private float width;
   private float height;
   private float pathPixels;
   private float clipStart;
   private float clipEnd;

   public boolean begin() {
      this.strokeCount = 0;
      Minecraft mc = Minecraft.getInstance();
      if (OnRenderUtil.projectionMatrix == null || mc.gameRenderer.mainRenderTarget() == null) {
         return false;
      }
      this.width = Math.max(1, mc.getWindow().getScreenWidth());
      this.height = Math.max(1, mc.getWindow().getScreenHeight());
      this.modelView.set(RenderSystem.getModelViewStack());
      this.viewProjection.set(OnRenderUtil.projectionMatrix).mul(this.modelView);
      this.inverseViewProjection.set(this.viewProjection).invert();
      return true;
   }

   public void beginPath() {
      this.pathPixels = 0.0F;
   }

   public void line(float ax, float ay, float az, float alphaA, float bx, float by, float bz, float alphaB,
                    boolean dashed, float dashPixels) {
      if (this.strokeCount >= MAX_STROKES) {
         return;
      }
      this.a.set(ax, ay, az, 1.0F).mul(this.viewProjection);
      this.b.set(bx, by, bz, 1.0F).mul(this.viewProjection);
      // Clip before dividing by w, including the reversed-Z near plane.
      this.clipStart = 0.0F;
      this.clipEnd = 1.0F;
      if (!this.clip(this.a.w - 0.05F, this.b.w - 0.05F)
         || !this.clip(this.a.w - this.a.z, this.b.w - this.b.z)) {
         return;
      }
      float start = this.clipStart;
      float end = this.clipEnd;
      float originalAlpha = alphaA;
      alphaA = originalAlpha + (alphaB - originalAlpha) * start;
      alphaB = originalAlpha + (alphaB - originalAlpha) * end;
      float x1 = this.a.x + (this.b.x - this.a.x) * start;
      float y1 = this.a.y + (this.b.y - this.a.y) * start;
      float z1 = this.a.z + (this.b.z - this.a.z) * start;
      float w1 = this.a.w + (this.b.w - this.a.w) * start;
      float x2 = this.a.x + (this.b.x - this.a.x) * end;
      float y2 = this.a.y + (this.b.y - this.a.y) * end;
      float z2 = this.a.z + (this.b.z - this.a.z) * end;
      float w2 = this.a.w + (this.b.w - this.a.w) * end;
      x1 /= w1;
      y1 /= w1;
      z1 /= w1;
      x2 /= w2;
      y2 /= w2;
      z2 /= w2;
      float pixelX1 = (x1 + 1.0F) * this.width * 0.5F;
      float pixelY1 = (y1 + 1.0F) * this.height * 0.5F;
      float pixelX2 = (x2 + 1.0F) * this.width * 0.5F;
      float pixelY2 = (y2 + 1.0F) * this.height * 0.5F;
      float dx = pixelX2 - pixelX1;
      float dy = pixelY2 - pixelY1;
      float length = (float)Math.hypot(dx, dy);
      if (!Float.isFinite(length) || length < 0.001F) {
         return;
      }
      float phase = this.pathPixels;
      if (dashed) {
         this.pathPixels = (phase + length) % (dashPixels * 2.0F);
      }
      this.clipStart = 0.0F;
      this.clipEnd = 1.0F;
      // The margin includes the widest halo; subdivision work depends on viewport size.
      float margin = 8.0F;
      if (!this.clip(pixelX1 + margin, pixelX2 + margin)
         || !this.clip(this.width + margin - pixelX1, this.width + margin - pixelX2)
         || !this.clip(pixelY1 + margin, pixelY2 + margin)
         || !this.clip(this.height + margin - pixelY1, this.height + margin - pixelY2)) {
         return;
      }
      float normalX = -dy / length * 2.0F / this.width * HALF_WIDTH_PIXELS;
      float normalY = dx / length * 2.0F / this.height * HALF_WIDTH_PIXELS;
      if (!dashed) {
         this.stroke(x1, y1, z1, x2, y2, z2, w1, w2, alphaA, alphaB,
            this.clipStart, this.clipEnd, normalX, normalY);
         return;
      }
      float cursor = this.clipStart * length;
      float limit = this.clipEnd * length;
      float period = dashPixels * 2.0F;
      while (cursor < limit && this.strokeCount < MAX_STROKES) {
         float dashPhase = (phase + cursor) % period;
         if (dashPhase >= dashPixels) {
            cursor += Math.max(0.001F, period - dashPhase);
         } else {
            float stop = Math.min(limit, cursor + dashPixels - dashPhase);
            this.stroke(x1, y1, z1, x2, y2, z2, w1, w2, alphaA, alphaB,
               cursor / length, stop / length, normalX, normalY);
            cursor = stop + 0.001F;
         }
      }
   }

   /** Intersect a segment with a half-space whose endpoint signed distances are given. */
   private boolean clip(float a, float b) {
      if (a < 0.0F && b < 0.0F) {
         return false;
      }
      if (a < 0.0F) {
         this.clipStart = Math.max(this.clipStart, a / (a - b));
      } else if (b < 0.0F) {
         this.clipEnd = Math.min(this.clipEnd, a / (a - b));
      }
      return this.clipStart <= this.clipEnd;
   }

   private void stroke(float ax, float ay, float az, float bx, float by, float bz, float wa, float wb,
                       float alphaA, float alphaB, float start, float end, float nx, float ny) {
      if (this.strokeCount >= MAX_STROKES || end - start < 1.0E-7F) {
         return;
      }
      int required = (this.strokeCount + 1) * STRIDE;
      if (required > this.strokes.length) {
         this.strokes = Arrays.copyOf(this.strokes, Math.min(MAX_STROKES * STRIDE, this.strokes.length * 2));
      }
      int index = this.strokeCount++ * STRIDE;
      this.endpoint(index, ax + (bx - ax) * start, ay + (by - ay) * start, az + (bz - az) * start, nx, ny,
         this.perspectiveAlpha(alphaA, alphaB, wa, wb, start));
      this.endpoint(index + 7, ax + (bx - ax) * end, ay + (by - ay) * end, az + (bz - az) * end, nx, ny,
         this.perspectiveAlpha(alphaA, alphaB, wa, wb, end));
   }

   private float perspectiveAlpha(float a, float b, float wa, float wb, float t) {
      float inverseW = (1.0F - t) / wa + t / wb;
      return ((1.0F - t) * a / wa + t * b / wb) / inverseW;
   }

   private void endpoint(int index, float x, float y, float z, float nx, float ny, float alpha) {
      this.point.set(x, y, z, 1.0F).mul(this.inverseViewProjection);
      this.point.div(this.point.w);
      this.edge.set(x + nx, y + ny, z, 1.0F).mul(this.inverseViewProjection);
      this.edge.div(this.edge.w);
      this.strokes[index] = this.point.x;
      this.strokes[index + 1] = this.point.y;
      this.strokes[index + 2] = this.point.z;
      this.strokes[index + 3] = this.edge.x - this.point.x;
      this.strokes[index + 4] = this.edge.y - this.point.y;
      this.strokes[index + 5] = this.edge.z - this.point.z;
      this.strokes[index + 6] = alpha;
   }

   public void draw(int rgb, boolean glow) {
      if (this.strokeCount == 0) {
         return;
      }
      RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      if (target == null) {
         return;
      }
      int bytes = this.strokeCount * 6 * 16;
      if (this.staging == null) {
         this.staging = MemoryUtil.memAlloc(bytes);
      } else if (this.staging.capacity() < bytes) {
         this.staging = MemoryUtil.memRealloc(this.staging, bytes);
      }
      CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
      GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
         .writeTransform(this.modelView, this.white, this.offset, this.textureMatrix);
      GpuTextureView colorTarget = RenderSystem.outputColorTextureOverride != null
         ? RenderSystem.outputColorTextureOverride : target.getColorTextureView();
      GpuTextureView depthTarget = RenderSystem.outputDepthTextureOverride != null
         ? RenderSystem.outputDepthTextureOverride : target.getDepthTextureView();
      if (glow) {
         this.passVertices[0] = this.uploadPass(encoder, rgb, 4.0F, 0.08F);
         this.passVertices[1] = this.uploadPass(encoder, rgb, 2.5F, 0.15F);
         this.passVertices[2] = this.uploadPass(encoder, rgb, 1.5F, 0.25F);
      }
      this.passVertices[3] = this.uploadPass(encoder, rgb, 1.0F, 1.0F);
      try (RenderPass pass = encoder.createRenderPass(() -> "templar/lines", colorTarget, Optional.empty(), depthTarget, OptionalDouble.empty())) {
         for (int i = glow ? 0 : 3; i < 4; i++) {
            // Existing MC 26.2 pipelines use reversed depth testing, no depth writes, and no culling.
            pass.setPipeline(i < 3 ? ShapeBatch.SHAPE_ADDITIVE : ShapeBatch.SHAPE_PIPELINE);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setVertexBuffer(0, this.passVertices[i]);
            pass.draw(this.strokeCount * 6, 1, 0, 0);
         }
      } finally {
         Arrays.fill(this.passVertices, null);
      }
   }

   private GpuBufferSlice uploadPass(CommandEncoder encoder, int rgb, float widthScale, float alphaScale) {
      this.staging.clear();
      for (int i = 0; i < this.strokeCount; i++) {
         int a = i * STRIDE;
         int b = a + 7;
         this.vertex(a, -widthScale, rgb, alphaScale);
         this.vertex(a, widthScale, rgb, alphaScale);
         this.vertex(b, widthScale, rgb, alphaScale);
         this.vertex(a, -widthScale, rgb, alphaScale);
         this.vertex(b, widthScale, rgb, alphaScale);
         this.vertex(b, -widthScale, rgb, alphaScale);
      }
      this.staging.flip();
      return encoder.transientMemory().uploadGpu(this.staging, 4L, 32);
   }

   private void vertex(int index, float side, int rgb, float alphaScale) {
      int alpha = Math.clamp(Math.round(this.strokes[index + 6] * alphaScale * 255.0F), 0, 255);
      this.staging.putFloat(this.strokes[index] + this.strokes[index + 3] * side)
         .putFloat(this.strokes[index + 1] + this.strokes[index + 4] * side)
         .putFloat(this.strokes[index + 2] + this.strokes[index + 5] * side)
         .put((byte)(rgb >>> 16)).put((byte)(rgb >>> 8)).put((byte)rgb).put((byte)alpha);
   }

   public void clear() {
      this.strokeCount = 0;
      if (this.staging != null) {
         MemoryUtil.memFree(this.staging);
         this.staging = null;
      }
      if (this.strokes.length > 4096 * STRIDE) {
         this.strokes = new float[4096 * STRIDE];
      }
   }
}
