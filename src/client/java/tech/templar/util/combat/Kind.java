package tech.templar.util.combat;

public enum Kind {
   ENDER_PEARL(0.03, 0.99, 0.8, true, true),
   ARROW(0.05, 0.99, 0.6, false, true),
   TRIDENT(0.05, 0.99, 0.99, false, true),
   ITEM(0.04, 0.98, 0.98, true, false);

   public final double gravity;
   public final double airDrag;
   public final double waterDrag;
   public final boolean updateVelocityBeforeMove;
   public final boolean hitsEntities;

   Kind(double gravity, double airDrag, double waterDrag, boolean updateVelocityBeforeMove, boolean hitsEntities) {
      this.gravity = gravity;
      this.airDrag = airDrag;
      this.waterDrag = waterDrag;
      this.updateVelocityBeforeMove = updateVelocityBeforeMove;
      this.hitsEntities = hitsEntities;
   }

   public double gravity() {
      return this.gravity;
   }

   public double airDrag() {
      return this.airDrag;
   }

   public double waterDrag() {
      return this.waterDrag;
   }

   public boolean updateVelocityBeforeMove() {
      return this.updateVelocityBeforeMove;
   }

   public boolean hitsEntities() {
      return this.hitsEntities;
   }
}
