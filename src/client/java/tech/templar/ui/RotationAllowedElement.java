package tech.templar.ui;

import com.google.gson.JsonObject;

public abstract class RotationAllowedElement extends Element {
   public boolean vertical;

   public RotationAllowedElement(String id, float x, float y) {
      super(id, x, y);
   }

   public boolean rotationAllowed() {
      return true;
   }

   public final boolean vertical() {
      return this.rotationAllowed() && this.vertical;
   }

   @Override
   public final boolean doubleClick(double mouseX, double mouseY) {
      if (!this.rotationAllowed()) {
         return false;
      }

      this.vertical = !this.vertical;
      return true;
   }

   @Override
   public void saveCustom(JsonObject object) {
      super.saveCustom(object);
      object.addProperty("vertical", this.vertical());
   }

   @Override
   public void loadCustom(JsonObject object) {
      super.loadCustom(object);
      if (object.has("vertical")) {
         this.vertical = object.get("vertical").getAsBoolean();
      }
   }
}
