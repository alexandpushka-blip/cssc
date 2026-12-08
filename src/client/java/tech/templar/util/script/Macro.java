package tech.templar.util.script;
import tech.templar.util.render.GetKeyUtil;

import lombok.Generated;

public class Macro {
   public String name;
   public String message;
   public int key;
   public boolean guiOnly;

   public Macro(String name, String message, int key) {
      this.name = name;
      this.message = message;
      this.key = key;
   }

   public String getKeyName() {
      return GetKeyUtil.getKey(this.key);
   }

   @Generated
   public void setName(String name) {
      this.name = name;
   }

   @Generated
   public void setMessage(String message) {
      this.message = message;
   }

   @Generated
   public void setKey(int key) {
      this.key = key;
   }

   @Generated
   public void setGuiOnly(boolean guiOnly) {
      this.guiOnly = guiOnly;
   }

   @Generated
   public String getName() {
      return this.name;
   }

   @Generated
   public String getMessage() {
      return this.message;
   }

   @Generated
   public int getKey() {
      return this.key;
   }

   @Generated
   public boolean isGuiOnly() {
      return this.guiOnly;
   }
}
