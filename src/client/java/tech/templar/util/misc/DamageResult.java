package tech.templar.util.misc;

public class DamageResult {
   public boolean canDamage;
   public boolean canKnockback;
   public boolean canDismount;
   public boolean hitImpact;

   public DamageResult(boolean canDamage, boolean canKnockback, boolean canDismount, boolean hitImpact) {
      this.canDamage = canDamage;
      this.canKnockback = canKnockback;
      this.canDismount = canDismount;
      this.hitImpact = hitImpact;
   }
}
