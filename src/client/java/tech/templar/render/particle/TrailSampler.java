package tech.templar.render.particle;
import tech.templar.render.ModelMeshCapture;
import tech.templar.render.ShapeBatch;
import tech.templar.util.render.Boxe;
import tech.templar.util.ui.Entry;
import tech.templar.util.player.FriendOptions;
import tech.templar.util.render.Iterator;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class TrailSampler {
   public static final int MIN_SAMPLES = 6;
   public static final int MAX_SAMPLES = 40;
   public static final int GRID = 24;
   public static final int MAX_POINTS = 3000;
   public static final long MIN_INTERVAL = 8L;
   public static final long FRESH_WINDOW = 80L;
   public static final float SPAWN_FADE = 220.0F;
   public static final float PIXELS = 16.0F;
   public static final float SURFACE_OFFSET = 0.02F;
   public static final float FADE_IN_PUSHES = 2.0F;
   public static final float HALO_WIDTH = 2.5F;
   public static final float HALO_ALPHA = 0.45F;
   public static final float ALPHA_SCALE = 0.75F;
   public static final float FULL_SPEED = 0.25F;
   public static final double POWER_RISE_MS = 190.0;
   public static final float POWER_CUTOFF = 0.01F;
   public static final int STRIP = 42;
   public static final int VERTEX_BUDGET = 250000;
   public static final float MIN_ALPHA = 0.002F;
   public static final float GRADIENT_SPAN = 0.4F;
   public static final Int2ObjectOpenHashMap<Iterator> TRAILS = new Int2ObjectOpenHashMap();
   public static final Vector3f NORMAL = new Vector3f();
   public static final Vector3f EDGE_U = new Vector3f();
   public static final Vector3f EDGE_V = new Vector3f();
   public static final Vector3f SWIRL = new Vector3f();
   public static final int[] STEP_SLOT = new int[40];
   public static final float[] STEP_X = new float[40];
   public static final float[] STEP_Y = new float[40];
   public static final float[] STEP_Z = new float[40];
   public static final float[] STEP_AGE = new float[40];
   public static final float[] STEP_POWER = new float[40];
   public static final float[] STEP_FADE = new float[40];
   public static final float[] PX = new float[42];
   public static final float[] PY = new float[42];
   public static final float[] PZ = new float[42];
   public static final float[] AT = new float[42];
   public static final float[] AA = new float[42];
   public static final float[] AW = new float[42];
   public static final float[] SX = new float[42];
   public static final float[] SY = new float[42];
   public static final float[] SZ = new float[42];
   public static final int[] CORE = new int[42];
   public static final int[] HALO = new int[42];
   public static final int[] EDGE = new int[42];
   public static int hotLo = -1;
   public static int hotHi = -1;
   public static boolean renderGlow;
   public static boolean renderThroughWalls;

   public static void clear() {
      TRAILS.clear();
   }

   public static void update(AbstractClientPlayer entity, float partialTick, FriendOptions options) {
      int samples = Mth.clamp(options.samples(), 6, 40);
      int entityId = entity.getId();
      Iterator current = (Iterator)TRAILS.get(entityId);
      if (current == null || current.cap != samples || current.spacing != options.spacing()) {
         current = new Iterator(samples, options.spacing());
         TRAILS.put(entityId, current);
      }

      long now = System.currentTimeMillis();
      current.lastSeen = now;
      current.head = options.head();
      current.tail = options.tail();
      double originX = Mth.lerp(partialTick, entity.xOld, entity.getX());
      double originY = Mth.lerp(partialTick, entity.yOld, entity.getY());
      double originZ = Mth.lerp(partialTick, entity.zOld, entity.getZ());
      double moveX = entity.getX() - entity.xOld;
      double moveZ = entity.getZ() - entity.zOld;
      float target = Mth.clamp(((float)Math.sqrt(moveX * moveX + moveZ * moveZ) - options.minSpeed()) / 0.25F, 0.0F, 1.0F);
      long elapsed = current.lastPower == 0L ? 0L : Mth.clamp(now - current.lastPower, 0L, 250L);
      current.lastPower = now;
      current.smoothPower = current.smoothPower + (target - current.smoothPower) * (1.0F - (float)Math.exp(-elapsed / 190.0));
      current.livePower = current.smoothPower;
      if (!(current.livePower <= 0.01F)) {
         current.liveAnchorX = originX;
         current.liveAnchorY = originY;
         current.liveAnchorZ = originZ;
         List<Boxe> boxes = ModelMeshCapture.capture(entity, partialTick);
         if (!boxes.isEmpty()) {
            boolean push = now - current.lastPush >= Math.max(8L, options.lifetime() / samples);
            if (push) {
               current.openSlot(now, options.lifetime(), current.livePower, originX, originY, originZ);
            }

            Arrays.fill(current.faceLive, 0, current.faceCount, false);

            for (int i = 0; i < boxes.size(); i++) {
               sampleBox(current, boxes.get(i), i, options, now, push, originX, originY, originZ);
            }
         }
      }
   }

   public static void render(FriendOptions options, int hiddenEntityId) {
      if (!TRAILS.isEmpty()) {
         long now = System.currentTimeMillis();
         Minecraft mc = Minecraft.getInstance();
         Vec3 camera = mc.gameRenderer.mainCamera().position();
         int written = 0;
         float fadeMs = Math.max(1.0F, (float)Math.max(8L, options.lifetime() / Mth.clamp(options.samples(), 6, 40)) * 2.0F);
         renderGlow = options.glow();
         renderThroughWalls = options.throughWalls();
         ShapeBatch.begin();
         ObjectIterator<it.unimi.dsi.fastutil.ints.Int2ObjectMap.Entry<Iterator>> iterator = TRAILS.int2ObjectEntrySet().iterator();

         label98:
         while (iterator.hasNext()) {
            it.unimi.dsi.fastutil.ints.Int2ObjectMap.Entry<Iterator> entry = (it.unimi.dsi.fastutil.ints.Int2ObjectMap.Entry<Iterator>)iterator.next();
            Iterator current = (Iterator)entry.getValue();
            if (!prune(current, now, options.lifetime())) {
               iterator.remove();
            } else if (entry.getIntKey() != hiddenEntityId) {
               float hr = (current.head >>> 16 & 0xFF) / 255.0F;
               float hg = (current.head >>> 8 & 0xFF) / 255.0F;
               float hb = (current.head & 0xFF) / 255.0F;
               float tr = (current.tail >>> 16 & 0xFF) / 255.0F;
               float tg = (current.tail >>> 8 & 0xFF) / 255.0F;
               float tb = (current.tail & 0xFF) / 255.0F;
               int depth = Math.min(current.cap, current.pushes);
               boolean fresh = now - current.lastSeen <= 80L && current.livePower > 0.0F;
               float liveX = (float)(current.liveAnchorX - camera.x);
               float liveY = (float)(current.liveAnchorY - camera.y);
               float liveZ = (float)(current.liveAnchorZ - camera.z);

               for (int face = 0; face < current.faceCount; face++) {
                  long mask = current.faceMask[face];
                  boolean live = fresh && current.faceLive[face];
                  if (mask != 0L || live) {
                     int stepCount = mask == 0L ? 0 : steps(current, mask, depth, now, camera.x, camera.y, camera.z, options.opacity(), fadeMs);
                     if (stepCount != 0 || live) {
                        float spawn = Mth.clamp((float)(now - current.faceBorn[face]) / 220.0F, 0.0F, 1.0F);
                        int base = current.faceBase[face];
                        int count = Byte.toUnsignedInt(current.faceU[face]) * Byte.toUnsignedInt(current.faceV[face]);

                        for (int point = base; point < base + count; point++) {
                           if (written >= 250000) {
                              break label98;
                           }

                           int n = strip(current, options, current.cap, point, stepCount, spawn, live, liveX, liveY, liveZ);
                           if (n >= 2 && hotHi >= 0) {
                              int lo = hotLo > 0 ? hotLo - 1 : 0;
                              int hi = hotHi + 1 < n ? hotHi + 1 : n - 1;
                              if (hi > lo) {
                                 sides(n, lo, hi);
                                 written += ribbon(lo, hi, hr, hg, hb, tr, tg, tb);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         flushBatch();
      }
   }

   public static void sampleBox(
      Iterator current, Boxe box, int boxIndex, FriendOptions options, long now, boolean push, double originX, double originY, double originZ
   ) {
      float[] verts = box.verts;
      float[] uvs = box.uvs;
      int texture = box.texture.hashCode();

      for (int quad = 0; quad < box.quadCount; quad++) {
         int o = quad * 12;
         float ax = verts[o];
         float ay = verts[o + 1];
         float az = verts[o + 2];
         float ux = verts[o + 3] - ax;
         float uy = verts[o + 4] - ay;
         float uz = verts[o + 5] - az;
         float vx = verts[o + 9] - ax;
         float vy = verts[o + 10] - ay;
         float vz = verts[o + 11] - az;
         float lengthU = (float)Math.sqrt(ux * ux + uy * uy + uz * uz);
         float lengthV = (float)Math.sqrt(vx * vx + vy * vy + vz * vz);
         if (!(lengthU < 1.0E-4F) && !(lengthV < 1.0E-4F)) {
            NORMAL.set(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx);
            if (!(NORMAL.lengthSquared() < 1.0E-9F)) {
               NORMAL.normalize();
               if (NORMAL.x * (ax + (ux + vx) * 0.5F) + NORMAL.y * (ay + (uy + vy) * 0.5F) + NORMAL.z * (az + (uz + vz) * 0.5F) < 0.0F) {
                  NORMAL.mul(-1.0F);
               }

               int stepsU = Mth.clamp(Math.round(lengthU * 16.0F / options.spacing()), 1, 24);
               int stepsV = Mth.clamp(Math.round(lengthV * 16.0F / options.spacing()), 1, 24);
               int face = current.openFace(faceKey(texture, uvs, quad, boxIndex), stepsU, stepsV, now);
               if (face >= 0) {
                  current.faceLive[face] = true;
                  if (push) {
                     current.faceMask[face] = current.faceMask[face] | 1L << current.write;
                     current.facePushed[face] = now;
                  }

                  EDGE_U.set(ux, uy, uz);
                  EDGE_V.set(vx, vy, vz);
                  int base = current.faceBase[face];

                  for (int i = 0; i < stepsU; i++) {
                     float u = (i + 0.5F) / stepsU;

                     for (int j = 0; j < stepsV; j++) {
                        float v = (j + 0.5F) / stepsV;
                        float px = box.cx + ax + EDGE_U.x * u + EDGE_V.x * v + NORMAL.x * 0.02F;
                        float py = box.cy + ay + EDGE_U.y * u + EDGE_V.y * v + NORMAL.y * 0.02F;
                        float pz = box.cz + az + EDGE_U.z * u + EDGE_V.z * v + NORMAL.z * 0.02F;
                        feed(current, base + i * stepsV + j, px, py, pz, push, originX + px, originY + py, originZ + pz);
                     }
                  }
               }
            }
         }
      }
   }

   public static void feed(Iterator current, int point, float px, float py, float pz, boolean push, double worldX, double worldY, double worldZ) {
      current.liveX[point] = px;
      current.liveY[point] = py;
      current.liveZ[point] = pz;
      if (push) {
         curl(worldX, worldY, worldZ, SWIRL);
         SWIRL.mul(0.9F).fma(0.65F, NORMAL);
         if (SWIRL.lengthSquared() > 1.0E-6F) {
            SWIRL.normalize();
         }

         int index = point * current.cap + current.write;
         current.hx[index] = px;
         current.hy[index] = py;
         current.hz[index] = pz;
         current.dx[index] = SWIRL.x;
         current.dy[index] = SWIRL.y;
         current.dz[index] = SWIRL.z;
      }
   }

   public static int steps(Iterator current, long mask, int depth, long now, double camX, double camY, double camZ, float opacity, float fadeMs) {
      int count = 0;

      for (int k = 0; k < depth; k++) {
         int slot = current.write - k;
         if (slot < 0) {
            slot += current.cap;
         }

         if ((mask & 1L << slot) != 0L) {
            STEP_SLOT[count] = slot;
            STEP_X[count] = (float)(current.pushX[slot] - camX);
            STEP_Y[count] = (float)(current.pushY[slot] - camY);
            STEP_Z[count] = (float)(current.pushZ[slot] - camZ);
            float lived = (float)(now - current.pushTime[slot]);
            STEP_AGE[count] = lived / current.pushDuration[slot];
            STEP_POWER[count] = opacity * 0.75F * current.pushIntensity[slot];
            float fade = Mth.clamp(lived / fadeMs, 0.0F, 1.0F);
            STEP_FADE[count] = fade * fade * (3.0F - 2.0F * fade);
            count++;
         }
      }

      return count;
   }

   public static int strip(
      Iterator current, FriendOptions options, int cap, int point, int steps, float spawn, boolean live, float liveX, float liveY, float liveZ
   ) {
      float invLife = current.lifeInv[point];
      float bright = current.brightScale[point] * spawn;
      float width = options.width() * current.widthScale[point];
      int cursor = point * cap;
      int n = 0;
      hotLo = -1;
      hotHi = -1;
      if (live) {
         PX[0] = liveX + current.liveX[point];
         PY[0] = liveY + current.liveY[point];
         PZ[0] = liveZ + current.liveZ[point];
         AT[0] = 0.0F;
         AA[0] = 0.0F;
         AW[0] = width;
         n = 1;
      }

      for (int k = 0; k < steps && n < 42; k++) {
         float age = STEP_AGE[k] * invLife;
         if (age >= 1.0F) {
            break;
         }

         int source = cursor + STEP_SLOT[k];
         float travel = options.drift() * age * Mth.sqrt(age);
         float rest = 1.0F - age;
         float alpha = STEP_POWER[k] * bright * STEP_FADE[k] * rest * rest;
         float x = STEP_X[k] + current.hx[source] + current.dx[source] * travel;
         float y = STEP_Y[k] + current.hy[source] + current.dy[source] * travel + options.rise() * age;
         float z = STEP_Z[k] + current.hz[source] + current.dz[source] * travel;
         if (n > 0) {
            float dx = x - PX[n - 1];
            float dy = y - PY[n - 1];
            float dz = z - PZ[n - 1];
            if (dx * dx + dy * dy + dz * dz < 1.0E-8F) {
               continue;
            }
         }

         PX[n] = x;
         PY[n] = y;
         PZ[n] = z;
         AT[n] = age;
         AA[n] = alpha;
         AW[n] = width * (1.0F - options.shrink() * age);
         if (alpha > 0.002F) {
            if (hotLo < 0) {
               hotLo = n;
            }

            hotHi = n;
         }

         n++;
      }

      return n;
   }

   public static void sides(int count, int from, int to) {
      for (int k = from; k <= to; k++) {
         int prev = k > 0 ? k - 1 : 0;
         int next = k + 1 < count ? k + 1 : count - 1;
         float tx = PX[next] - PX[prev];
         float ty = PY[next] - PY[prev];
         float tz = PZ[next] - PZ[prev];
         float tangent = (float)Math.sqrt(tx * tx + ty * ty + tz * tz);
         if (tangent < 1.0E-6F) {
            tx = 0.0F;
            ty = 1.0F;
            tz = 0.0F;
            tangent = 1.0F;
         }

         tx /= tangent;
         ty /= tangent;
         tz /= tangent;
         float vx = PX[k];
         float vy = PY[k];
         float vz = PZ[k];
         float view = (float)Math.sqrt(vx * vx + vy * vy + vz * vz);
         if (view < 1.0E-4F) {
            vx = 0.0F;
            vy = 0.0F;
            vz = 1.0F;
            view = 1.0F;
         }

         vx /= view;
         vy /= view;
         vz /= view;
         float sx = ty * vz - tz * vy;
         float sy = tz * vx - tx * vz;
         float sz = tx * vy - ty * vx;
         float side = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
         if (side < 1.0E-5F) {
            sx = ty;
            sy = -tx;
            sz = 0.0F;
            side = (float)Math.sqrt(sx * sx + sy * sy);
            if (side < 1.0E-5F) {
               sx = 1.0F;
               sy = 0.0F;
               sz = 0.0F;
               side = 1.0F;
            }
         }

         SX[k] = sx / side;
         SY[k] = sy / side;
         SZ[k] = sz / side;
      }
   }

   public static int ribbon(int from, int to, float hr, float hg, float hb, float tr, float tg, float tb) {
      for (int i = from; i <= to; i++) {
         float k = Mth.clamp(AT[i] / 0.4F, 0.0F, 1.0F);
         float red = Mth.lerp(k, hr, tr);
         float green = Mth.lerp(k, hg, tg);
         float blue = Mth.lerp(k, hb, tb);
         int core = pack(red, green, blue, AA[i]);
         CORE[i] = core;
         HALO[i] = pack(red, green, blue, AA[i] * 0.45F);
         EDGE[i] = core & 16777215;
      }

      int written = 0;

      for (int k = from; k < to; k++) {
         if (!(AA[k] <= 0.002F) || !(AA[k + 1] <= 0.002F)) {
            if ((HALO[k] | HALO[k + 1]) >>> 24 != 0) {
               span(k, AW[k] * 2.5F * 0.5F, AW[k + 1] * 2.5F * 0.5F, HALO[k], HALO[k + 1], EDGE[k], EDGE[k + 1]);
               written += 8;
            }

            if ((CORE[k] | CORE[k + 1]) >>> 24 != 0) {
               span(k, AW[k] * 0.5F, AW[k + 1] * 0.5F, CORE[k], CORE[k + 1], EDGE[k], EDGE[k + 1]);
               written += 8;
            }
         }
      }

      return written;
   }

   public static void span(int k, float halfA, float halfB, int coreA, int coreB, int edgeA, int edgeB) {
      if (!ShapeBatch.hasCapacity(12)) {
         flushBatch();
      }

      float axL = PX[k] - SX[k] * halfA;
      float ayL = PY[k] - SY[k] * halfA;
      float azL = PZ[k] - SZ[k] * halfA;
      float axR = PX[k] + SX[k] * halfA;
      float ayR = PY[k] + SY[k] * halfA;
      float azR = PZ[k] + SZ[k] * halfA;
      float bxL = PX[k + 1] - SX[k + 1] * halfB;
      float byL = PY[k + 1] - SY[k + 1] * halfB;
      float bzL = PZ[k + 1] - SZ[k + 1] * halfB;
      float bxR = PX[k + 1] + SX[k + 1] * halfB;
      float byR = PY[k + 1] + SY[k + 1] * halfB;
      float bzR = PZ[k + 1] + SZ[k + 1] * halfB;
      quad(axL, ayL, azL, edgeA, PX[k], PY[k], PZ[k], coreA, PX[k + 1], PY[k + 1], PZ[k + 1], coreB, bxL, byL, bzL, edgeB);
      quad(PX[k], PY[k], PZ[k], coreA, axR, ayR, azR, edgeA, bxR, byR, bzR, edgeB, PX[k + 1], PY[k + 1], PZ[k + 1], coreB);
   }

   public static void quad(
      float x0, float y0, float z0, int c0, float x1, float y1, float z1, int c1, float x2, float y2, float z2, int c2, float x3, float y3, float z3, int c3
   ) {
      ShapeBatch.tri(x0, y0, z0, c0, x1, y1, z1, c1, x2, y2, z2, c2);
      ShapeBatch.tri(x0, y0, z0, c0, x2, y2, z2, c2, x3, y3, z3, c3);
   }

   public static void flushBatch() {
      if (renderGlow) {
         ShapeBatch.flushAdditive(renderThroughWalls);
      } else {
         ShapeBatch.flush(renderThroughWalls);
      }
   }

   public static boolean prune(Iterator current, long now, int lifetime) {
      if (now - current.lastSeen > lifetime + 1000L) {
         return false;
      }

      boolean fresh = now - current.lastSeen <= 80L;
      boolean alive = false;

      for (int face = 0; face < current.faceCount; face++) {
         if (current.faceBorn[face] >= 0L) {
            if (current.faceLive[face] && fresh) {
               alive = true;
            } else if (current.faceMask[face] != 0L && now - current.facePushed[face] <= lifetime) {
               alive = true;
            } else {
               current.faceBorn[face] = -1L;
               current.faceMask[face] = 0L;
            }
         }
      }

      return alive || fresh;
   }

   public static void curl(double x, double y, double z, Vector3f dest) {
      double s = 0.85;
      dest.set(
         (float)(Mth.sin((float)(y * s * 1.7 + z * s * 0.9)) + 0.5 * Mth.cos((float)(z * s * 2.3 - x * s * 1.1))),
         (float)(Mth.sin((float)(z * s * 1.3 + x * s * 1.9)) + 0.5 * Mth.cos((float)(x * s * 2.1 - y * s * 0.7))),
         (float)(Mth.sin((float)(x * s * 1.1 + y * s * 2.1)) + 0.5 * Mth.cos((float)(y * s * 1.9 - z * s * 1.3)))
      );
      if (dest.lengthSquared() > 1.0E-6F) {
         dest.normalize();
      }
   }

   public static int faceKey(int texture, float[] uvs, int quad, int boxIndex) {
      int o = quad * 8;
      int hash = texture * 31 + boxIndex * 8 + quad;
      hash = hash * 31 + Math.round(uvs[o] * 4096.0F);
      hash = hash * 31 + Math.round(uvs[o + 1] * 4096.0F);
      hash = hash * 31 + Math.round(uvs[o + 2] * 4096.0F);
      hash = hash * 31 + Math.round(uvs[o + 3] * 4096.0F);
      hash = hash * 31 + Math.round(uvs[o + 6] * 4096.0F);
      return hash * 31 + Math.round(uvs[o + 7] * 4096.0F);
   }

   public static int pack(float red, float green, float blue, float alpha) {
      return Mth.clamp(Math.round(alpha * 255.0F), 0, 255) << 24
         | Mth.clamp(Math.round(red * 255.0F), 0, 255) << 16
         | Mth.clamp(Math.round(green * 255.0F), 0, 255) << 8
         | Mth.clamp(Math.round(blue * 255.0F), 0, 255);
   }

   public static float hash01(long key, int salt) {
      long mixed = key * -7046029254386353131L + salt * 7146057691288625177L;
      mixed = (mixed ^ mixed >>> 33) * -9143259669804075067L;
      mixed ^= mixed >>> 33;
      return (float)(mixed >>> 40) / 1.6777216E7F;
   }
}
