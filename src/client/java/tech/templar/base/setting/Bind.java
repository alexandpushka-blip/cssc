package tech.templar.base.setting;
import tech.templar.util.render.GetKeyUtil;

import lombok.Generated;

public class Bind {
   public int key;
   public ActionType actionType;

   public String stringKey() {
      return GetKeyUtil.getKey(this.key);
   }

   @Generated
   public int getKey() {
      return this.key;
   }

   @Generated
   public ActionType getActionType() {
      return this.actionType;
   }

   @Generated
   public void setKey(int key) {
      if (this.key != key) {
         tech.templar.config.ConfigManager.markDirty();
      }

      this.key = key;
   }

   @Generated
   public void setActionType(ActionType actionType) {
      if (this.actionType != actionType) {
         tech.templar.config.ConfigManager.markDirty();
      }

      this.actionType = actionType;
   }

   @Generated
   public Bind(int key, ActionType actionType) {
      this.key = key;
      this.actionType = actionType;
   }
}
