package tech.templar.world;

public final class BlockLightCache {
   public long tick;
   public long position;
   public int age;
   public int light;
   public boolean valid;

   public boolean matches(long tick, int age, long position) {
      return this.valid && this.tick == tick && this.age == age && this.position == position;
   }

   public int light() {
      return this.light;
   }

   public void store(long tick, int age, long position, int light) {
      this.tick = tick;
      this.age = age;
      this.position = position;
      this.light = light;
      this.valid = true;
   }

   public void clear() {
      this.valid = false;
   }
}
