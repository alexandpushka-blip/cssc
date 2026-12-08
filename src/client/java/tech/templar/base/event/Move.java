package tech.templar.base.event;

import lombok.Generated;

public class Move extends Event {
   public float forward;
   public float strafe;
   public boolean jump;
   public boolean sneak;
   public boolean sprint;
   public final boolean keyStatePass;

   @Generated
   public float getForward() {
      return this.forward;
   }

   @Generated
   public float getStrafe() {
      return this.strafe;
   }

   @Generated
   public boolean isJump() {
      return this.jump;
   }

   @Generated
   public boolean isSneak() {
      return this.sneak;
   }

   @Generated
   public boolean isSprint() {
      return this.sprint;
   }

   @Generated
   public boolean isKeyStatePass() {
      return this.keyStatePass;
   }

   @Generated
   public void setForward(float forward) {
      this.forward = forward;
   }

   @Generated
   public void setStrafe(float strafe) {
      this.strafe = strafe;
   }

   @Generated
   public void setJump(boolean jump) {
      this.jump = jump;
   }

   @Generated
   public void setSneak(boolean sneak) {
      this.sneak = sneak;
   }

   @Generated
   public void setSprint(boolean sprint) {
      this.sprint = sprint;
   }

   @Generated
   public Move(float forward, float strafe, boolean jump, boolean sneak, boolean sprint, boolean keyStatePass) {
      this.forward = forward;
      this.strafe = strafe;
      this.jump = jump;
      this.sneak = sneak;
      this.sprint = sprint;
      this.keyStatePass = keyStatePass;
   }
}
