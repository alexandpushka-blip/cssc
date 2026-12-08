package tech.templar.features.module.visuals;

import java.util.ArrayList;
import java.util.Random;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import tech.templar.base.event.Event;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Size;
import tech.templar.render.LinesRenderer;
import tech.templar.ui.ThemeManager;

@ModuleInfo(name = "Lines", desc = "Светящиеся линии вокруг игрока", category = Category.Visuals)
public class Lines extends Module {
   public static Lines INSTANCE;
   private static final long SEED = 93882L;
   private static final int MAX_GLYPHS = 400;
   private static final int[][] DIRECTIONS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
   private static final float CROSS_RADIUS = 0.018F;

   public final Size count = new Size("Количество").mmi(10, 200, 1).defaultValue(70);
   public final Glow slowSpeed = new Glow("Медленная скорость").defaultValue(false);
   public final Glow dashed = new Glow("Пунктир").defaultValue(false);
   public final Size dashPixels = new Size("Длина пунктира (px)").mmi(2, 24, 1).defaultValue(8).setVisible(this.dashed::getValue);
   public final Glow glow = new Glow("Свечение").defaultValue(true);

   private final Random random = new Random(SEED);
   private final ArrayList<Glyph> glyphs = new ArrayList<>(MAX_GLYPHS);
   private final LinesRenderer renderer = new LinesRenderer();
   private final Vector3f forward = new Vector3f();
   private ClientLevel level;

   public Lines() {
      INSTANCE = this;
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(this::clear));
   }

   @Override
   public void onEnable() {
      this.clear();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.clear();
      super.onDisable();
   }

   private void clear() {
      this.glyphs.clear();
      this.level = null;
      this.random.setSeed(SEED);
      this.renderer.clear();
   }

   @Override
   public void onEvent(Event event) {
      if (!(event instanceof TickEvent) && !(event instanceof WorldRenderEvent)) {
         return;
      }
      if (this.level != mc.level || mc.player == null) {
         this.clear();
         this.level = mc.level;
      }
      if (this.level == null || mc.player == null) {
         return;
      }
      if (event instanceof TickEvent) {
         if (!mc.isPaused()) {
            this.tick();
         }
      } else {
         this.render();
      }
   }

   private void tick() {
      int desired = Math.clamp(this.count.getValue().intValue(), 10, 200);
      int active = 0;
      for (Glyph glyph : this.glyphs) {
         if (!glyph.removing) {
            active++;
         }
      }
      // Keep old paths visible while a count reduction fades them away.
      for (int i = 0; i < this.glyphs.size() && active > desired; i++) {
         Glyph glyph = this.glyphs.get(i);
         if (!glyph.removing) {
            glyph.remove();
            active--;
         }
      }
      active = 0;
      double speed = this.slowSpeed.getValue() ? 0.06 : 0.12;
      for (int i = this.glyphs.size() - 1; i >= 0; i--) {
         Glyph glyph = this.glyphs.get(i);
         glyph.previousHead = glyph.head;
         glyph.previousAlpha = glyph.alpha;
         if (glyph.removing) {
            float remaining = Math.max(0.0F, 1.0F - ++glyph.removalTicks / 16.0F);
            glyph.alpha = glyph.removalAlpha * remaining * remaining; // QUAD_OUT toward zero
            if (glyph.alpha <= 0.0F && glyph.previousAlpha <= 0.0F) {
               this.glyphs.remove(i);
            }
            continue;
         }
         float progress = Math.min(1.0F, ++glyph.age / 10.0F);
         glyph.alpha = 1.0F - (1.0F - progress) * (1.0F - progress);
         glyph.head += speed;
         double end = glyph.distance[glyph.segments];
         if (glyph.head >= end) {
            if (glyph.segments >= glyph.targetSegments || !this.extend(glyph)) {
               glyph.head = end;
               glyph.remove();
            }
         }
         if (!glyph.removing) {
            active++;
         }
      }
      // Bound collision work as well as storage; an empty scene fills over a few ticks.
      int attempts = Math.min(desired - active, 16);
      for (int i = 0; i < attempts && this.glyphs.size() < MAX_GLYPHS; i++) {
         Glyph glyph = this.spawn();
         if (glyph != null) {
            this.glyphs.add(glyph);
         }
      }
   }

   private Glyph spawn() {
      net.minecraft.client.Camera camera = mc.gameRenderer.mainCamera();
      Vec3 origin = camera.position();
      camera.rotation().transform(this.forward.set(0.0F, 0.0F, -1.0F));
      double yaw = Math.atan2(this.forward.z, this.forward.x);
      for (int attempt = 0; attempt < 16; attempt++) {
         double angle = yaw + Math.toRadians(this.random.nextDouble() * 270.0 - 135.0);
         double radius = 6.0 + this.random.nextDouble() * 18.0;
         double x = origin.x + Math.cos(angle) * radius;
         double y = origin.y + this.random.nextDouble() * 12.0;
         double z = origin.z + Math.sin(angle) * radius;
         if (!this.clearSegment(x, y, z, x, y, z)) {
            continue;
         }
         Glyph glyph = new Glyph(x, y, z, 7 + this.random.nextInt(5));
         if (this.extend(glyph)) {
            return glyph;
         }
      }
      return null;
   }

   private boolean extend(Glyph glyph) {
      int index = glyph.segments;
      for (int attempt = 0; attempt < 8; attempt++) {
         int direction = this.random.nextInt(DIRECTIONS.length);
         int[] next = DIRECTIONS[direction];
         if (glyph.direction >= 0) {
            int[] previous = DIRECTIONS[glyph.direction];
            if (next[0] * previous[0] + next[1] * previous[1] + next[2] * previous[2] != 0) {
               continue;
            }
         }
         int length = 1 + this.random.nextInt(3);
         double x = glyph.x[index] + next[0] * length;
         double y = glyph.y[index] + next[1] * length;
         double z = glyph.z[index] + next[2] * length;
         if (this.clearSegment(glyph.x[index], glyph.y[index], glyph.z[index], x, y, z)) {
            glyph.x[index + 1] = x;
            glyph.y[index + 1] = y;
            glyph.z[index + 1] = z;
            glyph.distance[index + 1] = glyph.distance[index] + length;
            glyph.direction = direction;
            glyph.segments++;
            return true;
         }
      }
      return false;
   }

   private boolean clearSegment(double ax, double ay, double az, double bx, double by, double bz) {
      BlockPos start = BlockPos.containing(ax, ay, az);
      BlockPos end = BlockPos.containing(bx, by, bz);
      if (this.level.isOutsideBuildHeight(start) || this.level.isOutsideBuildHeight(end)
         || !this.level.hasChunkAt(start) || !this.level.hasChunkAt(end)) {
         return false;
      }
      // Sweeping the entire axis-aligned segment also catches thin collision shapes.
      double padding = 0.04;
      if (!this.level.noCollision(mc.player, new AABB(
         Math.min(ax, bx) - padding, Math.min(ay, by) - padding, Math.min(az, bz) - padding,
         Math.max(ax, bx) + padding, Math.max(ay, by) + padding, Math.max(az, bz) + padding
      ))) {
         return false;
      }
      for (BlockPos pos : BlockPos.betweenClosed(start, end)) {
         if (!this.level.getFluidState(pos).isEmpty()) {
            return false;
         }
      }
      return true;
   }

   private void render() {
      if (this.glyphs.isEmpty() || !this.renderer.begin()) {
         return;
      }
      float partial = Math.clamp(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true), 0.0F, 1.0F);
      Vec3 camera = mc.gameRenderer.mainCamera().position();
      boolean useDashes = this.dashed.getValue();
      float dashLength = Math.clamp(this.dashPixels.getValue(), 2.0F, 24.0F);
      for (Glyph glyph : this.glyphs) {
         float alpha = glyph.previousAlpha + (glyph.alpha - glyph.previousAlpha) * partial;
         double head = glyph.previousHead + (glyph.head - glyph.previousHead) * partial;
         if (alpha <= 0.001F || head <= 0.0) {
            continue;
         }
         // Resolve the interpolated path once; every pass uses the renderer's cached ribbons.
         int points = 1;
         glyph.frameX[0] = (float)(glyph.x[0] - camera.x);
         glyph.frameY[0] = (float)(glyph.y[0] - camera.y);
         glyph.frameZ[0] = (float)(glyph.z[0] - camera.z);
         for (int i = 1; i <= glyph.segments && glyph.distance[i - 1] < head; i++) {
            double distance = Math.min(head, glyph.distance[i]);
            double t = (distance - glyph.distance[i - 1]) / (glyph.distance[i] - glyph.distance[i - 1]);
            glyph.frameX[points] = (float)(glyph.x[i - 1] + (glyph.x[i] - glyph.x[i - 1]) * t - camera.x);
            glyph.frameY[points] = (float)(glyph.y[i - 1] + (glyph.y[i] - glyph.y[i - 1]) * t - camera.y);
            glyph.frameZ[points] = (float)(glyph.z[i - 1] + (glyph.z[i] - glyph.z[i - 1]) * t - camera.z);
            points++;
         }
         for (int i = 0; i < points; i++) {
            glyph.frameAlpha[i] = alpha * (0.25F + i / (float)points / 1.75F);
         }
         this.renderer.beginPath();
         for (int i = 1; i < points; i++) {
            this.renderer.line(glyph.frameX[i - 1], glyph.frameY[i - 1], glyph.frameZ[i - 1], glyph.frameAlpha[i - 1],
               glyph.frameX[i], glyph.frameY[i], glyph.frameZ[i], glyph.frameAlpha[i], useDashes, dashLength);
         }
         for (int i = 0; i < points; i++) {
            float x = glyph.frameX[i];
            float y = glyph.frameY[i];
            float z = glyph.frameZ[i];
            float a = glyph.frameAlpha[i];
            this.renderer.line(x - CROSS_RADIUS, y, z, a, x + CROSS_RADIUS, y, z, a, false, dashLength);
            this.renderer.line(x, y - CROSS_RADIUS, z, a, x, y + CROSS_RADIUS, z, a, false, dashLength);
            this.renderer.line(x, y, z - CROSS_RADIUS, a, x, y, z + CROSS_RADIUS, a, false, dashLength);
         }
      }
      this.renderer.draw(ThemeManager.primary(), this.glow.getValue());
   }

   private static final class Glyph {
      private final double[] x = new double[12];
      private final double[] y = new double[12];
      private final double[] z = new double[12];
      private final double[] distance = new double[12];
      private final float[] frameX = new float[12];
      private final float[] frameY = new float[12];
      private final float[] frameZ = new float[12];
      private final float[] frameAlpha = new float[12];
      private final int targetSegments;
      private int segments;
      private int direction = -1;
      private double head;
      private double previousHead;
      private float alpha;
      private float previousAlpha;
      private float removalAlpha;
      private int age;
      private int removalTicks;
      private boolean removing;

      private void remove() {
         if (!this.removing) {
            this.removing = true;
            this.removalAlpha = this.alpha;
            this.removalTicks = 0;
         }
      }

      private Glyph(double x, double y, double z, int targetSegments) {
         this.x[0] = x;
         this.y[0] = y;
         this.z[0] = z;
         this.targetSegments = targetSegments;
      }
   }
}
