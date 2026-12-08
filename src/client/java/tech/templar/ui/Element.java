package tech.templar.ui;
import tech.templar.render.BlurAware;

import com.google.gson.JsonObject;
import java.util.function.BooleanSupplier;

public abstract class Element implements BlurAware {
   public static final int MIN_SANE_SIZE = 100;
   public static final float SPRING_K = 380.0F;
   public static final float SPRING_D = 22.0F;
   public final String id;
   public float x;
   public float y;
   public float width;
   public float height;
   public boolean dragging;
   public float springX;
   public float springY;
   public float springVx;
   public float springVy;
   public long physicsMs;
   public boolean positioned;
   public float refW;
   public float refH;
   public float refScale = 1.0F;
   public BooleanSupplier enabled = () -> true;

   public Element(String id, float defaultX, float defaultY) {
      this.id = id;
      this.x = defaultX;
      this.y = defaultY;
      this.springX = defaultX;
      this.springY = defaultY;
   }

   public final void render() {
      if (this.enabled.getAsBoolean()) {
          int sw = mc.getWindow().getWidth();
          int sh = mc.getWindow().getHeight();
         if (sw >= 100 && sh >= 100) {
            this.ensurePositioned(sw, sh);
            this.maybeRescale(sw, sh);
            this.updateSpring();
            this.onRender();
            if (!this.dragging) {
               this.clampToScreen(sw, sh);
            }
         }
      }
   }

   public void ensurePositioned(int sw, int sh) {
      if (!this.positioned) {
         float[] def = this.defaultPosition(sw, sh);
         this.x = this.springX = def[0];
         this.y = this.springY = def[1];
         this.springVx = this.springVy = 0.0F;
         this.positioned = true;
         this.refW = sw;
         this.refH = sh;
         this.refScale = HudManager.getHudScale();
      }
   }

   public void maybeRescale(int sw, int sh) {
      float scale = HudManager.getHudScale();
      if (this.refW < 100.0F || this.refH < 100.0F) {
         this.refW = sw;
         this.refH = sh;
         this.refScale = scale;
      } else if (sw != (int)this.refW || sh != (int)this.refH || scale != this.refScale) {
         float fx = sw / this.refW;
         float fy = sh / this.refH;
         this.x = (this.x + this.resizeAnchorX(this.refScale)) * fx - this.resizeAnchorX(scale);
         this.y = (this.y + this.resizeAnchorY(this.refScale)) * fy - this.resizeAnchorY(scale);
         this.springX = this.x;
         this.springY = this.y;
         this.springVx = this.springVy = 0.0F;
         this.refW = sw;
         this.refH = sh;
         this.refScale = scale;
         this.onViewportChanged();
      }
   }

   public float resizeAnchorX(float scale) {
      return 0.0F;
   }

   public float resizeAnchorY(float scale) {
      return 0.0F;
   }

   public void onViewportChanged() {
   }

   public abstract void onRender();

   public float[] defaultPosition(int screenWidth, int screenHeight) {
      return new float[]{this.x, this.y};
   }

   public final void beginDrag() {
      this.dragging = true;
      this.springX = this.x;
      this.springY = this.y;
      this.springVx = this.springVy = 0.0F;
   }

   public final void endDrag() {
      this.dragging = false;
      this.springX = this.x;
      this.springY = this.y;
      this.springVx = this.springVy = 0.0F;
   }

   public final void setRawPosition(float nx, float ny, boolean snapVisual) {
      this.x = nx;
      this.y = ny;
      if (snapVisual) {
         this.springX = nx;
         this.springY = ny;
         this.springVx = this.springVy = 0.0F;
      }
   }

   public void updateSpring() {
      if (this.dragging) {
         this.springX = this.x;
         this.springY = this.y;
         this.springVx = this.springVy = 0.0F;
         this.physicsMs = System.currentTimeMillis();
      } else {
         long now = System.currentTimeMillis();
         float dt = this.physicsMs == 0L ? 0.016F : Math.min((float)(now - this.physicsMs) / 1000.0F, 0.05F);
         this.physicsMs = now;
         float dx = this.x - this.springX;
         float dy = this.y - this.springY;
         if (Math.abs(dx) > 280.0F || Math.abs(dy) > 280.0F) {
            this.springX = this.x;
            this.springY = this.y;
            this.springVx = this.springVy = 0.0F;
         } else if (Math.abs(dx) < 0.04F && Math.abs(dy) < 0.04F && Math.abs(this.springVx) < 0.4F && Math.abs(this.springVy) < 0.4F) {
            this.springX = this.x;
            this.springY = this.y;
            this.springVx = this.springVy = 0.0F;
         } else {
            this.springVx = this.springVx + (dx * 380.0F - this.springVx * 22.0F) * dt;
            this.springVy = this.springVy + (dy * 380.0F - this.springVy * 22.0F) * dt;
            this.springX = this.springX + this.springVx * dt;
            this.springY = this.springY + this.springVy * dt;
         }
      }
   }

   public void clampToScreen(int sw, int sh) {
      if (sw >= 100 && sh >= 100) {
         float w = Math.max(1.0F, this.width);
         float h = Math.max(1.0F, this.height);
         if (this.clampPreservesCenter()) {
            float cx = this.x + this.width * 0.5F;
            float cy = this.y + this.height * 0.5F;
            float halfW = w * 0.5F;
            float halfH = h * 0.5F;
            cx = Math.max(halfW, Math.min(cx, sw - halfW));
            cy = Math.max(halfH, Math.min(cy, sh - halfH));
            float nx = cx - this.width * 0.5F;
            float ny = cy - this.height * 0.5F;
            float odx = nx - this.x;
            float ody = ny - this.y;
            this.x = nx;
            this.y = ny;
            this.springX += odx;
            this.springY += ody;
         } else {
            float nx = Math.max(0.0F, Math.min(this.x, sw - w));
            float ny = Math.max(0.0F, Math.min(this.y, sh - h));
            float odx = nx - this.x;
            float ody = ny - this.y;
            this.x = nx;
            this.y = ny;
            this.springX += odx;
            this.springY += ody;
         }
      }
   }

   public boolean clampPreservesCenter() {
      return false;
   }

   public final boolean clampPreservesCenterPublic() {
      return this.clampPreservesCenter();
   }

   public boolean isHovered(double mouseX, double mouseY) {
      return mouseX >= this.x && mouseX <= this.x + this.width && mouseY >= this.y && mouseY <= this.y + this.height;
   }

   public boolean draggable() {
      return true;
   }

   public boolean contentClick(double mouseX, double mouseY) {
      return false;
   }

   public boolean doubleClick(double mouseX, double mouseY) {
      return false;
   }

   public void moveTo(float newX, float newY) {
      this.x = newX;
      this.y = newY;
   }

   public void snapTo(float newX, float newY) {
      this.x = newX;
      this.y = newY;
      this.springX = newX;
      this.springY = newY;
      this.springVx = 0.0F;
      this.springVy = 0.0F;
   }

   public boolean hasSettings() {
      return false;
   }

   public float settingsWidth() {
      return 150.0F;
   }

   public float settingsHeight() {
      return 34.0F;
   }

   public float settingsX() {
       int sw = mc.getWindow().getWidth();
      return Math.max(4.0F, Math.min(this.x, sw - this.settingsWidth() - 4.0F));
   }

   public float settingsY() {
       int sh = mc.getWindow().getHeight();
      float sy = this.y + this.height + 6.0F;
      if (sy + this.settingsHeight() > sh - 4) {
         sy = this.y - this.settingsHeight() - 6.0F;
      }

      return Math.max(4.0F, sy);
   }

   public boolean isSettingsHovered(double mouseX, double mouseY) {
      if (!this.hasSettings()) {
         return false;
      }

      float sx = this.settingsX();
      float sy = this.settingsY();
      return mouseX >= sx && mouseX <= sx + this.settingsWidth() && mouseY >= sy && mouseY <= sy + this.settingsHeight();
   }

   public void renderSettings() {
   }

   public void settingsOpened() {
   }

   public void settingsClosing() {
   }

   public boolean settingsCloseFinished() {
      return true;
   }

   public boolean settingsClick(double mouseX, double mouseY) {
      return false;
   }

   public void settingsDrag(double mouseX, double mouseY) {
   }

   public JsonObject saveState() {
      JsonObject object = new JsonObject();
      object.addProperty("positioned", this.positioned);
      object.addProperty("x", this.x);
      object.addProperty("y", this.y);
      object.addProperty("w", this.refW);
      object.addProperty("h", this.refH);
      if (this.resizeAnchorX(this.refScale) != 0.0F || this.resizeAnchorY(this.refScale) != 0.0F) {
         object.addProperty("anchorX", this.x + this.resizeAnchorX(this.refScale));
         object.addProperty("anchorY", this.y + this.resizeAnchorY(this.refScale));
         object.addProperty("anchorScale", this.refScale);
      }

      this.saveCustom(object);
      return object;
   }

   public void loadState(JsonObject object) {
      if (object.has("x")) {
         this.x = object.get("x").getAsFloat();
      }

      if (object.has("y")) {
         this.y = object.get("y").getAsFloat();
      }

      if (object.has("w")) {
         this.refW = object.get("w").getAsFloat();
      }

      if (object.has("h")) {
         this.refH = object.get("h").getAsFloat();
      }

      this.refScale = object.has("anchorScale") ? object.get("anchorScale").getAsFloat() : HudManager.getHudScale();
      if (!Float.isFinite(this.refScale) || this.refScale <= 0.0F) {
         this.refScale = 1.0F;
      }

      if (object.has("anchorX")) {
         this.x = object.get("anchorX").getAsFloat() - this.resizeAnchorX(this.refScale);
      }

      if (object.has("anchorY")) {
         this.y = object.get("anchorY").getAsFloat() - this.resizeAnchorY(this.refScale);
      }

      this.springX = this.x;
      this.springY = this.y;
      this.springVx = this.springVy = 0.0F;
      this.loadCustom(object);
      this.positioned = !object.has("positioned") || object.get("positioned").getAsBoolean();
   }

   public void saveCustom(JsonObject object) {
   }

   public void loadCustom(JsonObject object) {
   }

   public String getId() {
      return this.id;
   }

   public float getX() {
      return (this.positioned ? this.springX : this.x) / HudManager.getHudScale();
   }

   public float getY() {
      return (this.positioned ? this.springY : this.y) / HudManager.getHudScale();
   }

   public float getWidth() {
      return this.width;
   }

   public float getHeight() {
      return this.height;
   }

   public void setWidth(float width) {
       this.width = width * HudManager.getHudScale();
   }

   /** Publish the complete drawn bounds before reading the render position. */
   public void setSize(float width, float height) {
       float scale = HudManager.getHudScale();
       float newWidth = width * scale;
       float newHeight = height * scale;
       if (this.positioned && !this.dragging) {
          // Keep a centered dynamic panel centered when its text or rows change.
          double centerX = mc.getWindow().getWidth() / 2.0;
          double centerY = mc.getWindow().getHeight() / 2.0;
          if (this.width > 0.0F && Math.abs(this.x + this.width / 2.0 - centerX) < 0.001) {
             float nx = (float)(centerX - newWidth / 2.0);
             this.springX += nx - this.x;
             this.x = nx;
          }
          if (this.height > 0.0F && Math.abs(this.y + this.height / 2.0 - centerY) < 0.001) {
             float ny = (float)(centerY - newHeight / 2.0);
             this.springY += ny - this.y;
             this.y = ny;
          }
       }
       this.width = newWidth;
       this.height = newHeight;
       HudManager.onElementSizeChanged(this);
   }

   public void setWidthKeepingCenter(float width) {
      float scale = HudManager.getHudScale();
      float scaledWidth = Math.max(0.0F, width) * scale;
      float center = (this.positioned ? this.springX : this.x) + this.width * 0.5F;
      if (this.width <= 1.0F && width > 0.0F) {
         center = this.positioned ? this.springX : this.x;
      }

      this.width = scaledWidth;
      this.x = center - scaledWidth * 0.5F;
      this.springX = this.x;
   }

   public void setHeightKeepingCenter(float height) {
      float scale = HudManager.getHudScale();
      float scaledHeight = Math.max(0.0F, height) * scale;
      float center = (this.positioned ? this.springY : this.y) + this.height * 0.5F;
      if (this.height <= 1.0F && height > 0.0F) {
         center = this.positioned ? this.springY : this.y;
      }

      this.height = scaledHeight;
      this.y = center - scaledHeight * 0.5F;
      this.springY = this.y;
   }

   public void setHeight(float height) {
      this.height = height * HudManager.getHudScale();
   }

   public boolean isDragging() {
      return this.dragging;
   }

   public float rawX() {
      return this.x;
   }

   public float rawY() {
      return this.y;
   }

   public boolean enabledInHud() {
      return this.enabled.getAsBoolean();
   }

   public void setEnabledSupplier(BooleanSupplier enabled) {
      this.enabled = enabled;
   }
}
