package tech.templar.render.ambience.autumn;

import net.minecraft.world.phys.Vec3;

/** Tick state only. The world adapter supplies swept collision and support, including fluid flow. */
public final class AutumnLeaf {
   public interface World {
      Surface collide(Vec3 from, Vec3 to);
      Surface support(Vec3 position, boolean water);
   }
   public record Surface(Vec3 position, boolean water, Vec3 flow) { }
   public final int id;
   public final int sprite;
   public final int color;
   public final float size;
   public final double phase;
   public final double fallSpeed;
   public Vec3 previous;
   public Vec3 position;
   public double vx, vy, vz;
   public float pitch, yaw, roll;
   public float previousPitch, previousYaw, previousRoll;
   public int age, groundAge, light;
   public boolean grounded, onWater;

   public AutumnLeaf(int id, int sprite, int color, float size, Vec3 position, double phase, double fallSpeed) {
      this.id = id;
      this.sprite = sprite;
      this.color = color;
      this.size = size;
      this.previous = this.position = position;
      this.phase = phase;
      this.fallSpeed = fallSpeed;
      this.vy = -fallSpeed;
      this.pitch = this.previousPitch = (float)phase;
      this.yaw = this.previousYaw = (float)(phase * 0.73);
      this.roll = this.previousRoll = (float)(phase * 1.31);
   }

   public boolean tick(World world, Vec3 wind, float flutter, int lifetimeTicks) {
      this.previous = this.position;
      this.previousPitch = this.pitch;
      this.previousYaw = this.yaw;
      this.previousRoll = this.roll;
      this.age++;
      if (this.grounded) {
         this.groundAge++;
         if (this.groundAge >= lifetimeTicks) return false;
         if (this.onWater || (this.age + this.id) % 8 == 0) {
            Surface support = world.support(this.position, this.onWater);
            if (support == null) {
               this.grounded = this.onWater = false;
               this.vy = -this.fallSpeed;
            } else if (support.water) {
               Vec3 next = this.position.add(support.flow.scale(0.04));
               Surface nextSupport = world.support(next, true);
               if (nextSupport == null) {
                  this.position = next;
                  this.grounded = this.onWater = false;
               } else {
                  this.position = new Vec3(next.x, nextSupport.position.y + 0.003
                     + Math.sin(this.age * 0.1 + this.phase) * 0.004, next.z);
                  this.yaw += 0.004F;
               }
            } else {
               this.onWater = false;
               this.position = support.position.add(0.0, groundOffset(this.id), 0.0);
            }
         }
         if (this.grounded) return true;
      }
      this.vx = wind.x + Math.sin(this.age * 0.18 + this.phase) * 0.035 * flutter;
      this.vz = wind.z + Math.cos(this.age * 0.15 + this.phase) * 0.035 * flutter;
      this.vy = -this.fallSpeed;
      Vec3 next = this.position.add(this.vx, this.vy, this.vz);
      Surface hit = world.collide(this.position, next);
      if (hit != null) {
         this.grounded = true;
         this.onWater = hit.water;
         this.groundAge = 0;
         this.position = hit.position.add(0.0, hit.water ? 0.003 : groundOffset(this.id), 0.0);
         this.pitch = (float)(Math.PI * 0.5);
         this.roll = 0.0F;
         this.yaw = (float)this.phase;
      } else {
         this.position = next;
         float spin = 0.012F + (float)Math.sqrt(this.vx * this.vx + this.vz * this.vz) * 0.35F;
         this.pitch += spin * (float)Math.sin(this.phase + this.age * 0.025);
         this.yaw += spin * 0.6F;
         this.roll += spin * (float)Math.cos(this.phase + this.age * 0.018);
      }
      return true;
   }

   public float alpha(float partial, int lifetimeTicks) {
      float appear = Math.min(1.0F, (this.age + partial) / 8.0F);
      return appear * (this.grounded ? Math.clamp((lifetimeTicks - this.groundAge - partial) / 40.0F, 0.0F, 1.0F) : 1.0F);
   }

   public static double groundOffset(int id) {
      return 0.004 + (id & 15) * 0.0008;
   }
}
