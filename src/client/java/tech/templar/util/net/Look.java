package tech.templar.util.net;
import tech.templar.base.event.Event;

import lombok.Generated;

public class Look extends Event {
   public double yaw;
   public double pitch;

   @Generated
   public double getYaw() {
      return this.yaw;
   }

   @Generated
   public double getPitch() {
      return this.pitch;
   }

   @Generated
   public void setYaw(double yaw) {
      this.yaw = yaw;
   }

   @Generated
   public void setPitch(double pitch) {
      this.pitch = pitch;
   }

   @Generated
   public Look(double yaw, double pitch) {
      this.yaw = yaw;
      this.pitch = pitch;
   }
}
