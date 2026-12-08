package tech.templar.util.world;

public record BestY(boolean hit, float delta, float guide) {

   public static BestY none() {
      return new BestY(false, 0.0F, Float.NaN);
   }

   public static BestY better(BestY cur, float delta, float guide) {
      float d = Math.abs(delta);
      if (d > 8.0F) {
         return cur;
      } else {
         return cur.hit && !(d < Math.abs(cur.delta)) ? cur : new BestY(true, delta, guide);
      }
   }
}
