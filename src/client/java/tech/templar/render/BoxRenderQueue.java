package tech.templar.render;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.util.render.Animation;
import tech.templar.util.math.Easing;
import tech.templar.util.world.Queue;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class BoxRenderQueue {
   public static final float BOX_INSET = 0.05F;
   public static final float FILL_ALPHA = 0.22F;
   public static final float RIM_ALPHA = 0.85F;
   public static final int FILL_VERTS = 36;
   public static final int SHELL_VERTS = 72;
   public static final int BOX_VERTS = 108;
   public static final List<RenderQueue> QUEUES = new CopyOnWriteArrayList<>();
   public static final Listener LISTENER = BoxRenderQueue::onRender;
   public static boolean installed;

   public static void register(ConcurrentLinkedQueue<? extends Queue> queue) {
      register(queue, null);
   }

   public static void register(ConcurrentLinkedQueue<? extends Queue> queue, Runnable renderer) {
      boolean registered = false;

      for (RenderQueue entry : QUEUES) {
         if (entry.queue() == queue) {
            registered = true;
            break;
         }
      }

      if (!registered) {
         QUEUES.add(new RenderQueue(queue, renderer));
      }

      if (!installed) {
         installed = true;
         EventBus.register(LISTENER);
      }
   }

   public static void onRender(Event event) {
      if (event instanceof WorldRenderEvent) {
         Minecraft client = Minecraft.getInstance();
         if (client.level != null && client.player != null) {
            boolean any = false;

            for (RenderQueue entry : QUEUES) {
               if (!entry.queue().isEmpty()) {
                  any = true;
                  break;
               }
            }

            if (any) {
               Vec3 camera = client.gameRenderer.mainCamera().position();
               float camX = (float)camera.x;
               float camY = (float)camera.y;
               float camZ = (float)camera.z;
               long now = System.nanoTime();
               ShapeBatch.begin();

               for (RenderQueue entry : QUEUES) {
                  if (entry.renderer() == null) {
                     renderQueue(entry.queue(), camX, camY, camZ, now);
                  }
               }

               ShapeBatch.flush(true);

               for (RenderQueue entry : QUEUES) {
                  if (entry.renderer() != null && !entry.queue().isEmpty()) {
                     entry.renderer().run();
                  }
               }
            }
         }
      }
   }

   public static void renderFadingBoxes(ConcurrentLinkedQueue<? extends Queue> queue) {
      Minecraft client = Minecraft.getInstance();
      if (client.level != null && client.player != null && !queue.isEmpty()) {
         Vec3 camera = client.gameRenderer.mainCamera().position();
         queue.removeIf(visualx -> visualx.getAnimation().getValue() <= 0.0);
         ShapeBatch.begin();

         for (Queue visual : queue) {
            Animation animation = visual.getAnimation();
            animation.setEasing(Easing.EASE_OUT_BACK);
            animation.animate(0.0);
            animation.setDuration(1500L);
            animation.update();
            float alpha = (float)Math.clamp(animation.getValue(), 0.0, 1.0);
            if (!(alpha <= 0.0F)) {
               if (!ShapeBatch.hasCapacity(468)) {
                  ShapeBatch.flush(true);
                  ShapeBatch.begin();
               }

               BlockPos pos = visual.getBlockPos();
               float x0 = (float)(pos.getX() - camera.x);
               float value = x0 + 1.0F;
               float y0 = (float)(pos.getY() - camera.y);
               value = y0 + 1.0F;
               float z0 = (float)(pos.getZ() - camera.z);
               value = z0 + 1.0F;
               int color = argb(alpha, visual.r, visual.g, visual.b);
               emitFill(x0 + 0.5F, y0 + 0.5F, z0 + 0.5F, (float)(1.0 - Math.min(animation.getValue(), 1.0)) / 2.0F, color);
            }
         }

         ShapeBatch.flush(true);
      }
   }

   public static void emitOutlineCuboid(float x0, float y0, float z0, float x1, float y1, float z1, int color) {
      quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, color);
      quad(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, color);
      quad(x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, color);
      quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, color);
      quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, color);
      quad(x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, color);
   }

   public static void renderQueue(ConcurrentLinkedQueue<? extends Queue> queue, float camX, float camY, float camZ, long now) {
      if (!queue.isEmpty()) {
         queue.removeIf(visualx -> visualx.isFading() && visualx.getAnimation().getValue() == 0.0);

         for (Queue visual : queue) {
            visual.updateFrame(now);
            if (!visual.isFading() || visual.getAnimation().getValue() != 0.0) {
               if (!ShapeBatch.hasCapacity(108)) {
                  ShapeBatch.flush(true);
                  ShapeBatch.begin();
               }

               BlockPos pos = visual.getBlockPos();
               float cx = pos.getX() - camX + 0.5F;
               float cy = pos.getY() - camY + 0.5F;
               float cz = pos.getZ() - camZ + 0.5F;
               if (visual.isMining()) {
                  visual.renderMining(cx, cy, cz);
               } else {
                  visual.renderPlacement(cx, cy, cz);
               }
            }
         }
      }
   }

   public static void emitFill(float cx, float cy, float cz, float extent, int argb) {
      float x0 = cx - extent;
      float y0 = cy - extent;
      float z0 = cz - extent;
      float x1 = cx + extent;
      float y1 = cy + extent;
      float z1 = cz + extent;
      quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, argb);
      quad(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, argb);
      quad(x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, argb);
      quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, argb);
      quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, argb);
      quad(x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, argb);
   }

   public static void emitShell(float cx, float cy, float cz, float extent, int rim, int core) {
      float x0 = cx - extent;
      float y0 = cy - extent;
      float z0 = cz - extent;
      float x1 = cx + extent;
      float y1 = cy + extent;
      float z1 = cz + extent;
      faceShell(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, cx, y0, cz, rim, core);
      faceShell(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, cx, y1, cz, rim, core);
      faceShell(x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, cx, cy, z0, rim, core);
      faceShell(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, cx, cy, z1, rim, core);
      faceShell(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, cy, cz, rim, core);
      faceShell(x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, cy, cz, rim, core);
   }

   public static void faceShell(
      float ax,
      float ay,
      float az,
      float bx,
      float by,
      float bz,
      float dx,
      float dy,
      float dz,
      float ex,
      float ey,
      float ez,
      float mx,
      float my,
      float mz,
      int rim,
      int core
   ) {
      ShapeBatch.tri(ax, ay, az, rim, bx, by, bz, rim, mx, my, mz, core);
      ShapeBatch.tri(bx, by, bz, rim, dx, dy, dz, rim, mx, my, mz, core);
      ShapeBatch.tri(dx, dy, dz, rim, ex, ey, ez, rim, mx, my, mz, core);
      ShapeBatch.tri(ex, ey, ez, rim, ax, ay, az, rim, mx, my, mz, core);
   }

   public static void drawBox(float cx, float cy, float cz, float scale, float alpha, float cr, float cg, float cb) {
      if (!(scale <= 0.01F) && !(alpha <= 0.01F)) {
         float extent = 0.45F * scale;
         emitFill(cx, cy, cz, extent, argb(alpha * 0.22F, cr, cg, cb));
         emitShell(cx, cy, cz, extent, argb(alpha * 0.85F, cr, cg, cb), argb(0.0F, cr, cg, cb));
      }
   }

   public static void quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int argb) {
      ShapeBatch.tri(ax, ay, az, bx, by, bz, cx, cy, cz, argb);
      ShapeBatch.tri(ax, ay, az, cx, cy, cz, dx, dy, dz, argb);
   }

   public static int argb(float alpha, float r, float g, float b) {
      int a = Math.clamp((int)(alpha * 255.0F), 0, 255);
      int red = Math.clamp((int)(r * 255.0F), 0, 255);
      int green = Math.clamp((int)(g * 255.0F), 0, 255);
      int blue = Math.clamp((int)(b * 255.0F), 0, 255);
      return a << 24 | red << 16 | green << 8 | blue;
   }

   public static float easeOutBack(float t) {
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float p = t - 1.0F;
      return 1.0F + c3 * p * p * p + c1 * p * p;
   }

   public static float easeOutCubic(float t) {
      float p = 1.0F - t;
      return 1.0F - p * p * p;
   }

   public static float smoothFade(float t) {
      float s = 1.0F - t;
      return s * s * (3.0F - 2.0F * s);
   }

   public static float lerp(float from, float to, float t) {
      return from + (to - from) * t;
   }
}
