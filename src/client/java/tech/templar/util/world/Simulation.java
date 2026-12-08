package tech.templar.util.world;

public final class Simulation {
   public static final int POINT_COUNT = 16;
   public static final int ITERATIONS = 30;
   public static final float STICK_LENGTH = 1.0F;
   public static final float MAX_BEND = 20.0F;
   public static final float STEP = 0.05F;
   public final float[] x = new float[16];
   public final float[] y = new float[16];
   public final float[] z = new float[16];
   public final float[] px = new float[16];
   public final float[] py = new float[16];
   public final float[] pz = new float[16];
   public boolean sneaking;

   public void reset() {
      this.sneaking = false;

      for (int i = 0; i < 16; i++) {
         this.x[i] = -i;
         this.y[i] = -i;
         this.z[i] = 0.0F;
         this.px[i] = this.x[i];
         this.py[i] = this.y[i];
         this.pz[i] = this.z[i];
      }

      this.move(1.0F, 1.0F, 0.0F);

      for (int i = 0; i < 5; i++) {
         this.simulate(false, false, 0.0F);
      }
   }

   public void step(float dx, float dy, float dz, float bodyYaw, boolean crouching, boolean inWater, boolean swimming, float pitch) {
      swimming &= inWater;
      float yaw = (float)Math.toRadians(bodyYaw);
      float sin = (float)Math.sin(yaw);
      float cos = (float)Math.cos(yaw);
      float fall = clamp(-dy * 10.0F, 0.0F, 1.0F);
      float changeX = -dx * sin + dz * cos + fall;
      float changeY = dy * (inWater ? 10 : 5);
      if (crouching && !this.sneaking) {
         changeX += 3.0F;
         changeY++;
      }

      float strafeX = cos * dx + sin * dz;
      float changeZ = -strafeX * 3.0F;
      if (swimming) {
         float angle = (float)Math.toRadians(pitch + 90.0F);
         float oldX = changeX;
         changeX = (float)(Math.cos(angle) * oldX - Math.sin(angle) * changeY);
         changeY = (float)(Math.sin(angle) * oldX + Math.cos(angle) * changeY);
      }

      this.sneaking = crouching;
      this.move(changeX, changeY, changeZ);
      this.simulate(inWater, swimming, pitch);
   }

   public void move(float dx, float dy, float dz) {
      this.px[0] = this.x[0];
      this.py[0] = this.y[0];
      this.pz[0] = this.z[0];
      this.x[0] = this.x[0] + dx;
      this.y[0] = this.y[0] + dy;
      this.z[0] = this.z[0] + dz;
   }

   public void simulate(boolean inWater, boolean swimming, float pitch) {
      float gravity = 25.0F * (inWater ? 0.1F : 1.0F);
      float gravityX = 0.0F;
      float gravityY = -1.0F;
      if (swimming) {
         float angle = (float)Math.toRadians(pitch + 90.0F);
         gravityX = (float)Math.sin(angle);
         gravityY = (float)(-Math.cos(angle));
      }

      for (int i = 1; i < 16; i++) {
         this.px[i] = this.x[i];
         this.py[i] = this.y[i];
         this.pz[i] = this.z[i];
         this.x[i] = this.x[i] + gravityX * gravity * 0.05F;
         this.y[i] = this.y[i] + gravityY * gravity * 0.05F;
      }

      this.preventClipping();
      this.preventSelfClipping();

      for (int pass = 0; pass < 30; pass++) {
         for (int i = 14; i >= 0; i--) {
            this.constrain(i, i + 1);
         }
      }

      this.preventSelfClipping();
      this.preventHardBends();
      this.limitLength();
   }

   public void constrain(int a, int b) {
      float dx = this.x[a] - this.x[b];
      float dy = this.y[a] - this.y[b];
      float dz = this.z[a] - this.z[b];
      float length = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (!(length < 1.0E-6F)) {
         float cx = dx / length;
         float cy = dy / length;
         float cz = dz / length;
         float midX = (this.x[a] + this.x[b]) * 0.5F;
         float midY = (this.y[a] + this.y[b]) * 0.5F;
         float midZ = (this.z[a] + this.z[b]) * 0.5F;
         if (a != 0) {
            this.x[a] = midX + cx * 1.0F * 0.5F;
            this.y[a] = midY + cy * 1.0F * 0.5F;
            this.z[a] = midZ + cz * 1.0F * 0.5F;
         }

         this.x[b] = midX - cx * 1.0F * 0.5F;
         this.y[b] = midY - cy * 1.0F * 0.5F;
         this.z[b] = midZ - cz * 1.0F * 0.5F;
      }
   }

   public void limitLength() {
      for (int i = 0; i < 15; i++) {
         float dx = this.x[i] - this.x[i + 1];
         float dy = this.y[i] - this.y[i + 1];
         float dz = this.z[i] - this.z[i + 1];
         float length = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
         if (length > 1.0E-6F) {
            this.x[i + 1] = this.x[i] - dx / length * 1.0F;
            this.y[i + 1] = this.y[i] - dy / length * 1.0F;
            this.z[i + 1] = this.z[i] - dz / length * 1.0F;
         }
      }
   }

   public void preventClipping() {
      for (int i = 1; i < 16; i++) {
         if (this.x[i] > this.x[0]) {
            this.x[i] = this.x[0];
         }

         float depth = i / 16.0F;
         float maxZ = depth * depth * 5.0F;
         this.z[i] = clamp(this.z[i], this.z[0] - maxZ, this.z[0] + maxZ);
      }
   }

   public void preventSelfClipping() {
      int runs = 0;

      boolean clipped;
      do {
         clipped = false;

         for (int a = 0; a < 16; a++) {
            for (int b = a + 1; b < 16; b++) {
               float dx = this.x[a] - this.x[b];
               float dy = this.y[a] - this.y[b];
               float dz = this.z[a] - this.z[b];
               float squared = dx * dx + dy * dy + dz * dz;
               if (!(squared >= 0.99F) && !(squared < 1.0E-8F)) {
                  clipped = true;
                  runs++;
                  float length = (float)Math.sqrt(squared);
                  float centerX = (this.x[a] + this.x[b]) * 0.5F;
                  float centerY = (this.y[a] + this.y[b]) * 0.5F;
                  float centerZ = (this.z[a] + this.z[b]) * 0.5F;
                  float half = 0.5F / length;
                  if (a != 0) {
                     this.x[a] = centerX + dx * half;
                     this.y[a] = centerY + dy * half;
                     this.z[a] = centerZ + dz * half;
                  }

                  this.x[b] = centerX - dx * half;
                  this.y[b] = centerY - dy * half;
                  this.z[b] = centerZ - dz * half;
               }
            }
         }
      } while (clipped && runs < 32);
   }

   public void preventHardBends() {
      for (int i = 1; i < 14; i++) {
         float angle = angle(this.x[i], this.y[i], this.x[i - 1], this.y[i - 1], this.x[i + 1], this.y[i + 1]);
         if (!(Math.abs(angle) <= 20.0F)) {
            float target = Math.copySign(40.0F, angle);
            float vx = this.x[i] - this.x[i - 1];
            float vy = this.y[i] - this.y[i - 1];
            float radians = (float)Math.toRadians(target);
            float rx = (float)Math.cos(radians) * vx - (float)Math.sin(radians) * vy;
            float ry = (float)Math.sin(radians) * vx + (float)Math.cos(radians) * vy;
            this.x[i + 1] = this.x[i] + rx;
            this.y[i + 1] = this.y[i] + ry;
            this.z[i + 1] = this.z[i] * 2.0F - this.z[i - 1];
         }
      }
   }

   public static float angle(float ax, float ay, float bx, float by, float cx, float cy) {
      float abx = bx - ax;
      float aby = by - ay;
      float cbx = bx - cx;
      float cby = by - cy;
      return (float)Math.toDegrees(Math.atan2(abx * cby - aby * cbx, abx * cbx + aby * cby));
   }

   public float lerpX(int i, float alpha) {
      return this.px[i] + (this.x[i] - this.px[i]) * alpha;
   }

   public float lerpY(int i, float alpha) {
      return this.py[i] + (this.y[i] - this.py[i]) * alpha;
   }

   public float lerpZ(int i, float alpha) {
      return this.pz[i] + (this.z[i] - this.pz[i]) * alpha;
   }

   public static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }
}
