package tech.templar.render.particle;

public final class ParticleMotionIds {
   public static final int GRAVITY = 0;
   public static final int LEVITATE = 1;
   public static final int VORTEX = 2;
   public static final int MAGNET = 3;
   public static final int REPEL = 4;
   public static final int ORBIT = 5;
   public static final int EXPLODE = 6;
   public static final int FOUNTAIN = 7;
   public static final int SPIRAL = 8;
   public static final int SWARM = 9;
   public static final int TURBULENCE = 10;
   public static final int COMET = 11;
   public static final int C_THEME = 0;
   public static final int C_CUSTOM = 1;
   public static final int C_RAINBOW = 2;
   public static final int C_GRADIENT = 3;
   public static final int C_FIRE = 4;
   public static final int SZ_CONST = 0;
   public static final int SZ_GROW = 1;
   public static final int SZ_SHRINK = 2;
   public static final int SZ_PULSE = 3;
   public static final int SPIN_FREE = 0;
   public static final int SPIN_VELOCITY = 1;
   public static final int SPIN_NONE = 2;
   public static double CX;
   public static double CY;
   public static double CZ;
   public static float OUT_DRAG;

   public static int eventModeId(String ru) {
      String text = ru;
      byte data = -1;
      switch (text.hashCode()) {
         case -1025261414:
            if (text.equals("Турбулентность")) {
               data = 9;
               return 10;
            }
            break;
         case -420450789:
            if (text.equals("Спираль")) {
               data = 7;
               return 8;
            }
            break;
         case 1049563:
            if (text.equals("Рой")) {
               data = 8;
               return 9;
            }
            break;
         case 437512111:
            if (text.equals("Левитация")) {
               boolean flag = false;
               return 1;
            }
            break;
         case 488893685:
            if (text.equals("Отталкивание")) {
               data = 3;
               return 4;
            }
            break;
         case 995534082:
            if (text.equals("Взрыв")) {
               data = 5;
               return 6;
            }
            break;
         case 995568363:
            if (text.equals("Вихрь")) {
               boolean localFlag = true;
               return 2;
            }
            break;
         case 1032144587:
            if (text.equals("Комета")) {
               data = 10;
            }
            break;
         case 1076212872:
            if (text.equals("Магнит")) {
               data = 2;
               return 3;
            }
            break;
         case 1148183415:
            if (text.equals("Орбита")) {
               data = 4;
               return 5;
            }
            break;
         case 1318477836:
            if (text.equals("Фонтан")) {
               data = 6;
               return 7;
            }
      }

      switch (data) {
         case 0:
            return 1;
         case 1:
            return 2;
         case 2:
            return 3;
         case 3:
            return 4;
         case 4:
            return 5;
         case 5:
            return 6;
         case 6:
            return 7;
         case 7:
            return 8;
         case 8:
            return 9;
         case 9:
            return 10;
         case 10:
            return 11;
         default:
            return 0;
      }
   }

   public static int colorId(String ru) {
      String text = ru;
      byte data = -1;
      switch (text.hashCode()) {
         case 1006494840:
            if (text.equals("Огонь")) {
               data = 3;
            }
            break;
         case 1190764860:
            if (text.equals("Радуга")) {
               boolean flag = true;
               return 2;
            }
            break;
         case 1869007923:
            if (text.equals("Градиент")) {
               data = 2;
               return 3;
            }
            break;
         case 2029746065:
            if (text.equals("Custom")) {
               boolean localFlag = false;
               return 1;
            }
      }

      switch (data) {
         case 0:
            return 1;
         case 1:
            return 2;
         case 2:
            return 3;
         case 3:
            return 4;
         default:
            return 0;
      }
   }

   public static int sizeId(String ru) {
      String text = ru;
      byte data = -1;
      switch (text.hashCode()) {
         case 32537791:
            if (text.equals("Рост")) {
               boolean flag = false;
               return 1;
            }
            break;
         case 32568002:
            if (text.equals("Спад")) {
               boolean localFlag = true;
               return 2;
            }
            break;
         case 1007892588:
            if (text.equals("Пульс")) {
               data = 2;
            }
      }

      switch (data) {
         case 0:
            return 1;
         case 1:
            return 2;
         case 2:
            return 3;
         default:
            return 0;
      }
   }

   public static int spinId(String ru) {
      return switch (ru) {
         case "От скорости" -> 1;
         case "Нет" -> 2;
         default -> 0;
      };
   }

   public static float applyEvent(Particle p, ParticlePhysics m, double tx, double ty, double tz, int phase) {
      OUT_DRAG = m.drag;
      if (p.age == 0 && m.speed != 1.0F) {
         p.vx = p.vx * m.speed;
         p.vy = p.vy * m.speed;
         p.vz = p.vz * m.speed;
      }

      float f = m.force;
      float g;
      switch (m.mode) {
         case 1:
            g = -0.0016F * m.lift;
            double s = phase * 0.05 + p.seedPhase;
            p.vx = p.vx + Math.sin(s) * 8.0E-4 * m.lift;
            p.vz = p.vz + Math.cos(s) * 8.0E-4 * m.lift;
            break;
         case 2: {
            double dx = tx - p.x;
            double dz = tz - p.z;
            double r = Math.sqrt(dx * dx + dz * dz) + 0.05;
            double tanx = -dz / r;
            double tanz = dx / r;
            double inx = dx / r;
            double inz = dz / r;
            p.vx = p.vx + (tanx * 0.012 * f + inx * (0.003 * m.pull));
            p.vz = p.vz + (tanz * 0.012 * f + inz * (0.003 * m.pull));
            p.vy = p.vy + 9.0E-4 * m.updraft;
            g = -4.0E-4F;
            break;
         }
         case 3: {
            double dx = tx - p.x;
            double dy = ty - p.y;
            double dz = tz - p.z;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.2;
            double a = 0.007 * f;
            p.vx += dx / d * a;
            p.vy += dy / d * a;
            p.vz += dz / d * a;
            g = 0.0F;
            break;
         }
         case 4: {
            double dx = p.x - tx;
            double dy = p.y - ty;
            double dz = p.z - tz;
            double dsq = dx * dx + dy * dy + dz * dz + m.range;
            double a = 0.02 * f / dsq;
            p.vx += dx * a;
            p.vy += dy * a;
            p.vz += dz * a;
            g = 0.001F;
            break;
         }
         case 5: {
            double dx = p.x - tx;
            double dz = p.z - tz;
            double r = Math.sqrt(dx * dx + dz * dz) + 0.001;
            double nx = dx / r;
            double nz = dz / r;
            double err = m.orbitR - r;
            p.vx += -nz * 0.012 * f + nx * err * 0.02;
            p.vz += nx * 0.012 * f + nz * err * 0.02;
            p.vy = p.vy + (ty - p.y) * 0.006;
            g = 0.0F;
            break;
         }
         case 6:
            if (p.age == 0) {
               double k = 1.5 * m.power;
               p.vx *= k;
               p.vy = p.vy * k + 0.03;
               p.vz *= k;
            }

            g = 0.008F;
            OUT_DRAG = 0.9F;
            break;
         case 7:
            if (p.age == 0) {
               p.vy = p.vy + 0.16F * m.jet;
            }

            g = 0.012F;
            break;
         case 8: {
            double a = p.age * m.step + p.seedPhase;
            p.vx = p.vx + Math.cos(a) * 0.011 * f;
            p.vz = p.vz + Math.sin(a) * 0.011 * f;
            g = -0.0016F * m.lift;
            break;
         }
         case 9: {
            double dx = tx - p.x;
            double dy = ty - p.y;
            double dz = tz - p.z;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.5;
            p.vx += dx / d * 0.0018 * f;
            p.vy += dy / d * 0.0018 * f;
            p.vz += dz / d * 0.0018 * f;
            double w = phase * 0.02;
            p.vx = p.vx + Math.cos(w) * 0.0022 * f;
            p.vz = p.vz + Math.sin(w) * 0.0022 * f;
            double sp = p.x * 2.3 + p.z * 1.7 + p.seedPhase;
            p.vx = p.vx + Math.sin(sp) * 0.004 * m.liveliness;
            p.vz = p.vz + Math.cos(sp * 1.1) * 0.004 * m.liveliness;
            p.vy = p.vy + Math.sin(sp * 0.7) * 0.002 * m.liveliness;
            g = -3.0E-4F;
            break;
         }
         case 10:
            curl(p.x, p.y, p.z, m.curlScale, phase * 0.03 + p.seedPhase);
            p.vx = p.vx + CX * 0.004 * f;
            p.vy = p.vy + CY * 0.0025 * f;
            p.vz = p.vz + CZ * 0.004 * f;
            g = 0.0F;
            break;
         case 11: {
            p.vx = p.vx * m.squash;
            p.vz = p.vz * m.squash;
            p.vy = p.vy * (m.squash + 0.04);
            double dx = tx - p.x;
            double dy = ty - p.y;
            double dz = tz - p.z;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.3;
            p.vx += dx / d * 0.004 * f;
            p.vy += dy / d * 0.004 * f;
            p.vz += dz / d * 0.004 * f;
            g = 0.001F;
            OUT_DRAG = 0.94F;
            break;
         }
         default:
            g = m.gravity;
      }

      if (m.turb > 0.001F) {
         curl(p.x, p.y, p.z, m.curlScale, phase * 0.06 + p.seedPhase);
         p.vx = p.vx + CX * 0.005 * m.turb;
         p.vy = p.vy + CY * 0.003 * m.turb;
         p.vz = p.vz + CZ * 0.005 * m.turb;
      }

      p.vx = Math.clamp(p.vx, -0.6, 0.6);
      p.vy = Math.clamp(p.vy, -0.6, 0.6);
      p.vz = Math.clamp(p.vz, -0.6, 0.6);
      return g;
   }

   public static void curl(double x, double y, double z, float freq, double t) {
      double a = x * freq + t;
      double b = y * freq + t * 1.3;
      double c = z * freq + t * 0.7;
      CX = Math.sin(c) + Math.cos(b);
      CY = Math.sin(a) + Math.cos(c);
      CZ = Math.sin(b) + Math.cos(a);
   }

   public static void juice(Particle p, ParticlePhysics m, int phase) {
      switch (m.colorMode) {
         case 2:
            float hue = (phase * m.rainbowSpeed + p.seedPhase * (float) (180.0 / Math.PI)) / 360.0F;
            p.color = 0xFF000000 | hsv(hue - (float)Math.floor(hue), 0.85F, 1.0F);
            break;
         case 3: {
            float t = p.maxAge > 0 ? (float)p.age / p.maxAge : 0.0F;
            p.color = 0xFF000000 | lerpRGB(p.baseColor, m.color2, t);
            break;
         }
         case 4: {
            float t = p.maxAge > 0 ? (float)p.age / p.maxAge : 0.0F;
            p.color = 0xFF000000 | fireRamp(t);
         }
      }

      float lt = p.maxAge > 0 ? (float)p.age / p.maxAge : 0.0F;
      switch (m.sizeMode) {
         case 1:
            p.size = p.baseSize * (0.3F + 0.7F * lt);
            break;
         case 2:
            p.size = p.baseSize * (1.0F - 0.8F * lt);
            break;
         case 3:
            p.size = p.baseSize * (0.75F + 0.25F * (float)Math.sin(phase * 0.25 + p.seedPhase * 6.28F));
            break;
         default:
            p.size = p.baseSize;
      }

      if (m.groundFade && lt > 0.75F) {
         p.size *= (1.0F - lt) * 4.0F;
      }

      switch (m.spinMode) {
         case 1:
            p.spinSpeed = (float)(Math.sqrt(p.vx * p.vx + p.vz * p.vz) * 900.0) * (p.seedPhase > 3.14F ? 1 : -1);
            break;
         case 2:
            p.spin = 0.0F;
            p.spinSpeed = 0.0F;
      }
   }

   public static int hsv(float h, float s, float v) {
      int i = (int)(h * 6.0F);
      float f = h * 6.0F - i;
      float p = v * (1.0F - s);
      float q = v * (1.0F - f * s);
      float t = v * (1.0F - (1.0F - f) * s);
      float r;
      float g;
      float b;
      switch (i % 6) {
         case 0:
            r = v;
            g = t;
            b = p;
            break;
         case 1:
            r = q;
            g = v;
            b = p;
            break;
         case 2:
            r = p;
            g = v;
            b = t;
            break;
         case 3:
            r = p;
            g = q;
            b = v;
            break;
         case 4:
            r = t;
            g = p;
            b = v;
            break;
         default:
            r = v;
            g = p;
            b = q;
      }

      return (int)(r * 255.0F) << 16 | (int)(g * 255.0F) << 8 | (int)(b * 255.0F);
   }

   public static int lerpRGB(int a, int b, float t) {
      int ar = a >> 16 & 0xFF;
      int ag = a >> 8 & 0xFF;
      int ab = a & 0xFF;
      int br = b >> 16 & 0xFF;
      int bg = b >> 8 & 0xFF;
      int bb = b & 0xFF;
      return (int)(ar + (br - ar) * t) << 16 | (int)(ag + (bg - ag) * t) << 8 | (int)(ab + (bb - ab) * t);
   }

   public static int fireRamp(float t) {
      if (t < 0.25F) {
         return lerpRGB(16777215, 16773248, t / 0.25F);
      } else if (t < 0.55F) {
         return lerpRGB(16773248, 16742936, (t - 0.25F) / 0.3F);
      } else {
         return t < 0.85F ? lerpRGB(16742936, 9181704, (t - 0.55F) / 0.3F) : lerpRGB(9181704, 2101264, (t - 0.85F) / 0.15F);
      }
   }
}
