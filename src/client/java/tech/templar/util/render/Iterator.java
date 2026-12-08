package tech.templar.util.render;
import tech.templar.render.particle.TrailSampler;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.Arrays;

public final class Iterator {
   public final int cap;
   public final float spacing;
   public final long[] pushTime;
   public final float[] pushDuration;
   public final float[] pushIntensity;
   public final double[] pushX;
   public final double[] pushY;
   public final double[] pushZ;
   public int write = -1;
   public int pushes;
   public long lastPush;
   public long lastSeen;
   public int head;
   public int tail;
   public final Int2IntOpenHashMap faceIndex = new Int2IntOpenHashMap();
   public int faceCount;
   public int[] faceBase = new int[16];
   public byte[] faceU = new byte[16];
   public byte[] faceV = new byte[16];
   public long[] faceBorn = new long[16];
   public long[] facePushed = new long[16];
   public long[] faceMask = new long[16];
   public boolean[] faceLive = new boolean[16];
   public double liveAnchorX;
   public double liveAnchorY;
   public double liveAnchorZ;
   public float livePower;
   public float smoothPower;
   public long lastPower;
   public int pointCount;
   public float[] lifeInv = new float[0];
   public float[] widthScale = new float[0];
   public float[] brightScale = new float[0];
   public float[] liveX = new float[0];
   public float[] liveY = new float[0];
   public float[] liveZ = new float[0];
   public float[] hx = new float[0];
   public float[] hy = new float[0];
   public float[] hz = new float[0];
   public float[] dx = new float[0];
   public float[] dy = new float[0];
   public float[] dz = new float[0];

   public Iterator(int cap, float spacing) {
      this.cap = cap;
      this.spacing = spacing;
      this.pushTime = new long[cap];
      this.pushDuration = new float[cap];
      this.pushIntensity = new float[cap];
      this.pushX = new double[cap];
      this.pushY = new double[cap];
      this.pushZ = new double[cap];
      this.faceIndex.defaultReturnValue(-1);
      Arrays.fill(this.faceBorn, -1L);
   }

   public void openSlot(long now, float duration, float intensity, double x, double y, double z) {
      this.write = this.write + 1 >= this.cap ? 0 : this.write + 1;
      this.pushes++;
      this.lastPush = now;
      this.pushTime[this.write] = now;
      this.pushDuration[this.write] = Math.max(1.0F, duration);
      this.pushIntensity[this.write] = intensity;
      this.pushX[this.write] = x;
      this.pushY[this.write] = y;
      this.pushZ[this.write] = z;
      long clear = ~(1L << this.write);

      for (int face = 0; face < this.faceCount; face++) {
         this.faceMask[face] = this.faceMask[face] & clear;
      }
   }

   public int openFace(int key, int stepsU, int stepsV, long now) {
      int existing = this.faceIndex.get(key);
      if (existing >= 0) {
         if (Byte.toUnsignedInt(this.faceU[existing]) == stepsU && Byte.toUnsignedInt(this.faceV[existing]) == stepsV) {
            if (this.faceBorn[existing] < 0L) {
               this.faceBorn[existing] = now;
               this.facePushed[existing] = now;
               this.faceMask[existing] = 0L;
            }

            return existing;
         } else {
            return -1;
         }
      } else {
         int need = stepsU * stepsV;
         if (this.pointCount + need > 3000) {
            return -1;
         }

         if (this.faceCount == this.faceBase.length) {
            this.growFaces(this.faceCount * 2);
         }

         this.growPoints(this.pointCount + need);
         int face = this.faceCount++;
         this.faceBase[face] = this.pointCount;
         this.faceU[face] = (byte)stepsU;
         this.faceV[face] = (byte)stepsV;
         this.faceBorn[face] = now;
         this.facePushed[face] = now;
         this.faceMask[face] = 0L;
         this.faceIndex.put(key, face);

         for (int i = 0; i < stepsU; i++) {
            for (int j = 0; j < stepsV; j++) {
               int point = this.pointCount + i * stepsV + j;
               long hash = (long)key << 16 | (long)i << 8 | j;
               this.lifeInv[point] = 1.0F / (0.55F + 0.45F * TrailSampler.hash01(hash, 1));
               this.widthScale[point] = 0.55F + 0.9F * TrailSampler.hash01(hash, 2);
               this.brightScale[point] = 0.6F + 0.4F * TrailSampler.hash01(hash, 3);
            }
         }

         this.pointCount += need;
         return face;
      }
   }

   public void growFaces(int size) {
      this.faceBase = Arrays.copyOf(this.faceBase, size);
      this.faceU = Arrays.copyOf(this.faceU, size);
      this.faceV = Arrays.copyOf(this.faceV, size);
      int old = this.faceBorn.length;
      this.faceBorn = Arrays.copyOf(this.faceBorn, size);
      Arrays.fill(this.faceBorn, old, size, -1L);
      this.facePushed = Arrays.copyOf(this.facePushed, size);
      this.faceMask = Arrays.copyOf(this.faceMask, size);
      this.faceLive = Arrays.copyOf(this.faceLive, size);
   }

   public void growPoints(int size) {
      if (this.lifeInv.length < size) {
         int room = Math.min(3000, Math.max(size, Math.max(64, this.lifeInv.length * 2)));
         this.lifeInv = Arrays.copyOf(this.lifeInv, room);
         this.widthScale = Arrays.copyOf(this.widthScale, room);
         this.brightScale = Arrays.copyOf(this.brightScale, room);
         this.liveX = Arrays.copyOf(this.liveX, room);
         this.liveY = Arrays.copyOf(this.liveY, room);
         this.liveZ = Arrays.copyOf(this.liveZ, room);
         int slots = room * this.cap;
         this.hx = Arrays.copyOf(this.hx, slots);
         this.hy = Arrays.copyOf(this.hy, slots);
         this.hz = Arrays.copyOf(this.hz, slots);
         this.dx = Arrays.copyOf(this.dx, slots);
         this.dy = Arrays.copyOf(this.dy, slots);
         this.dz = Arrays.copyOf(this.dz, slots);
      }
   }
}
