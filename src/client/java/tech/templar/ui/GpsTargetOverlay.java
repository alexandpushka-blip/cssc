package tech.templar.ui;
import tech.templar.render.core.Color;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.RenderOverlayEvent;
import tech.templar.render.Batch;
import tech.templar.render.BlurAware;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.OnRenderUtil;
import tech.templar.render.RectColors;
import tech.templar.render.RoundedRectDraw;
import tech.templar.render.TextureIdResolver;
import tech.templar.render.UiTextBatch;
import tech.templar.world.PlayerTarget;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.gltextureutils.atlas.TextureBorder;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import lombok.Generated;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import tech.templar.features.module.visuals.Interface;

public final class GpsTargetOverlay implements Listener, BlurAware {
   public static final GpsTargetOverlay INSTANCE = new GpsTargetOverlay();
   public static final Identifier DIAMOND = Identifier.fromNamespaceAndPath("templar", "textures/hud/gps_diamond.png");
   public static final TextureBorder FULL_UV = new TextureBorder(0.0F, 0.0F, 1.0F, 1.0F);
   public boolean enabled;
   public double targetX;
   public double targetZ;
   public final Map<String, PlayerTarget> playerTargets = new LinkedHashMap<>();
   public double anchorY = Double.NaN;
   public long anchorUpdatedAt;

   public GpsTargetOverlay() {
      EventBus.register(this);
   }

   public void setTarget(double x, double z) {
      this.targetX = x;
      this.targetZ = z;
      this.anchorY = Double.NaN;
   }

   public void setEnabled(boolean enabled) {
      this.enabled = enabled;
      if (enabled) {
         this.anchorY = Double.NaN;
      }
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void addPlayerTarget(String name, double x, double z) {
      this.playerTargets.clear();
      this.playerTargets.put(name.toLowerCase(Locale.ROOT), new PlayerTarget(name, x, z));
   }

   public boolean removePlayerTarget(String name) {
      return this.playerTargets.remove(name.toLowerCase(Locale.ROOT)) != null;
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof RenderOverlayEvent && (this.enabled || !this.playerTargets.isEmpty()) && mc.player != null) {
         if (!Interface.clickGuiVisible()) {
            try {
               if (this.enabled) {
                  this.render(this.targetX, this.targetZ, null);
               }

               for (PlayerTarget target : this.playerTargets.values()) {
                  this.render(target.x(), target.z(), target.name());
               }
            } catch (Throwable t) {
               t.printStackTrace();
            }
         }
      }
   }

   public void render(double x, double z, String name) {
      Font text = FontRegistry.sfbold(13);
      Font icon = FontRegistry.icons(12);
      double dx = x - mc.player.getX();
      double dz = z - mc.player.getZ();
      int dist = (int)Math.sqrt(dx * dx + dz * dz);
      String distText = dist + "m";
      int sw = mc.getWindow().getScreenWidth();
      int sh = mc.getWindow().getScreenHeight();
      Vec2 projected = OnRenderUtil.worldToScreen(new Vec3(x, this.smoothedAnchorY(), z));
      float margin = 20.0F;
      boolean onScreen = projected != null && projected.x >= margin && projected.x <= sw - margin && projected.y >= margin && projected.y <= sh - margin;
      if (onScreen) {
         this.drawPoint(projected.x, projected.y, distText, name, text, icon);
      } else {
         this.drawEdge(x, z, distText, name, text, icon, sw, sh);
      }
   }

   public double smoothedAnchorY() {
      double eye = mc.player.getEyeY();
      long now = System.currentTimeMillis();
      if (Double.isNaN(this.anchorY)) {
         this.anchorY = eye;
         this.anchorUpdatedAt = now;
         return this.anchorY;
      } else {
         double dt = Math.min(0.1, (now - this.anchorUpdatedAt) / 1000.0);
         this.anchorUpdatedAt = now;
         this.anchorY = this.anchorY + (eye - this.anchorY) * (1.0 - Math.exp(-2.5 * dt));
         return this.anchorY;
      }
   }

   public void drawPoint(float px, float py, String distText, String name, Font text, Font icon) {
      long now = System.currentTimeMillis();
      float bobPhase = (float)(Math.sin(now / 286.0) * 0.5 + 0.5);
      float bob = bobPhase * 7.0F;
      float cy = py - 12.0F + bob;
      int texture = this.diamondTexture();
      if (texture != -1) {
         float half = 13.0F;
         new Batch()
            .setTexture(texture)
            .rectSized(px - half, cy - half, half * 2.0F, half * 2.0F, RectColors.oneColor(this.markerColor(name, 255)), FULL_UV)
            .build()
            .tryDraw()
            .close();
      } else {
         this.diamond(px, cy, 8.0F, this.markerColor(name, 55));
         this.diamond(px, cy, 6.4F, this.markerColor(name, 130));
         this.diamond(px, cy, 5.0F, this.markerColor(name, 255));
      }

      String glyph = name == null ? "\uf1db" : "\ue55a";
      float w = UiTextBatch.pillWidth(icon, glyph, text, distText);
      this.drawMarkerPills(px - w / 2.0F, py + 14.0F, icon, glyph, text, distText, name);
   }

   public int diamondTexture() {
      try {
         AbstractTexture loaded = mc.getTextureManager().getTexture(DIAMOND);
         return TextureIdResolver.id(loaded);
      } catch (Throwable t) {
         return -1;
      }
   }

   public void diamond(float cx, float cy, float half, Color color) {
      Matrix4f rotation = new Matrix4f().translate(cx, cy, 0.0F).rotateZ((float)Math.toRadians(45.0)).translate(-cx, -cy, 0.0F);
      float[] c = color.getColor();
      new RoundedRectDraw(() -> CometRenderer.getShaderColor().setColor(new Vector4f(c[0], c[1], c[2], c[3])))
         .rectPositioned(cx - half, cy - half, cx + half, cy + half, rotation)
         .build()
         .tryDraw()
         .close();
   }

   public Color markerColor(String name, int alpha) {
      return name == null ? UiTextBatch.accent(alpha) : Color.of(255, 71, 83, alpha);
   }

   public void drawMarkerPills(float px, float py, Font icon, String glyph, Font text, String distText, String name) {
      if (name == null) {
         UiTextBatch.pill(icon, glyph, text, distText, px, py, 20.0F);
      } else {
         float width = UiTextBatch.pillWidth(icon, glyph, text, distText);
         this.drawPlayerPanel(px, py, width);
         UiTextBatch.text(icon, glyph, px + 7.0F, UiTextBatch.centerY(icon, py, 20.0F), this.markerColor(name, 255));
         UiTextBatch.text(
            text, distText, px + 7.0F + UiTextBatch.textWidth(icon, glyph) + 4.0F, UiTextBatch.centerY(text, py, 20.0F), UiTextBatch.white(255.0)
         );
         float nameWidth = UiTextBatch.pillWidth(icon, "", text, name);
         float nameX = px + (width - nameWidth) / 2.0F;
         this.drawPlayerPanel(nameX, py + 23.0F, nameWidth);
         UiTextBatch.text(text, name, nameX + 7.0F, UiTextBatch.centerY(text, py + 23.0F, 20.0F), this.markerColor(name, 255));
      }
   }

   public void drawPlayerPanel(float x, float y, float width) {
      UiTextBatch.rect(x, y, width, 20.0F, 6.5F, Color.of(56, 18, 23, 230));
   }

   public void drawEdge(double x, double z, String distText, String name, Font text, Font icon, int sw, int sh) {
      double angleTo = Math.toDegrees(Math.atan2(z - mc.player.getZ(), x - mc.player.getX())) - 90.0;
      float rot = Mth.wrapDegrees((float)(angleTo - mc.player.getYRot()));
      double rad = Math.toRadians(rot);
      float dirX = (float)Math.sin(rad);
      float dirY = (float)(-Math.cos(rad));
      float cx = sw / 2.0F;
      float cy = sh / 2.0F;
      float pad = 34.0F;
      float scale = Float.MAX_VALUE;
      if (dirX != 0.0F) {
         scale = Math.min(scale, (cx - pad) / Math.abs(dirX));
      }

      if (dirY != 0.0F) {
         scale = Math.min(scale, (cy - pad) / Math.abs(dirY));
      }

      float ex = cx + dirX * scale;
      float ey = cy + dirY * scale;
      String chevron = Math.abs(dirX) >= Math.abs(dirY) ? (dirX > 0.0F ? "\ue5cc" : "\ue5cb") : (dirY > 0.0F ? "\ue5c5" : "\ue5c7");
      float h = 20.0F;
      float w = UiTextBatch.pillWidth(icon, chevron, text, distText);
      float fullWidth = name == null ? w : Math.max(w, UiTextBatch.pillWidth(icon, "", text, name));
      float centerX = Math.max(fullWidth / 2.0F + 4.0F, Math.min(ex, sw - fullWidth / 2.0F - 4.0F));
      this.drawMarkerPills(centerX - w / 2.0F, Math.max(4.0F, Math.min(ey - h / 2.0F, sh - h - (name == null ? 4 : 27))), icon, chevron, text, distText, name);
   }

   @Generated
   public double getTargetX() {
      return this.targetX;
   }

   @Generated
   public double getTargetZ() {
      return this.targetZ;
   }
}
