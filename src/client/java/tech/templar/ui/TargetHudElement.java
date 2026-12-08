package tech.templar.ui;

import tech.templar.render.core.Color;
import tech.templar.util.render.AccentUtil;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.HudIcons;
import tech.templar.render.TextureIdResolver;
import tech.templar.render.UiTextBatch;
import tech.templar.util.render.Animation;
import tech.templar.util.math.Easing;
import tech.templar.ui.ThemeManager;
import tech.templar.util.text.ClientText;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Formatter;
import org.joml.Matrix4fStack;
import org.joml.Vector4d;
import java.util.Locale;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import tech.templar.Templar;
import tech.templar.features.module.combat.Aura;
import tech.templar.features.module.combat.KillAura;

/**
 * Target HUD with the original Wonderfull card and a compact Wexside layout.
 */
public class TargetHudElement extends Element {
   public enum Style {
      WONDERFULL("wonderfull", "1"),
      WEXSIDE("wexside", "2");

      public final String id;
      public final String label;

      Style(String id, String label) {
         this.id = id;
         this.label = label;
      }
   }

   public static final float WEXSIDE_H = 60.0F;
   public static final float WEXSIDE_HEAD = 44.0F;
   public static final float WEXSIDE_ITEM = 12.0F;
   public static final float WEXSIDE_ITEM_GAP = 2.0F;
   public static final float WEXSIDE_RING_R = 18.0F;
   public static final float SETTINGS_W = 236.0F;
   public static final float SETTINGS_H = 74.0F;
   public static final float SETTINGS_ROW_H = 30.0F;
   public static final float SETTINGS_GAP = 6.0F;
   public Style style = Style.WONDERFULL;
   public final Animation settingsOpen = new Animation(160L, Easing.EASE_OUT_QUAD);
   public static final float CARD_H = 64.0F;
   public static final float CARD_R = 11.0F;
   public static final float PAD = 6.0F;
   public static final float HEAD = 48.0F;
   public static final float HEAD_R = 9.0F;
   public static final float GAP = 8.0F;
   public static final float BAR_H = 7.0F;
   public static final float MIN_TEXT_W = 98.0F;
   public static final float MAX_TEXT_W = 132.0F;
   public static final float EQ_ROW_H = 26.0F;
   public static final float EQ_ICON = 20.0F;
   public static final float EQ_GAP = 3.0F;
   public static final float EQ_PAD = 10.0F;
   public static final int BG_RGB = 0x0C0D10;
   public static final int BAR_FROM = 0x3E97C1;
   public static final int BAR_TO = 0x6FC4E6;
   public static final int ABS_FROM = 0xB8860B;
   public static final int ABS_TO = 0xFFD24A;
   public static final EquipmentSlot[] EQUIPMENT_SLOTS = new EquipmentSlot[]{
      EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
   };

   public final Animation fade = new Animation(250L, Easing.EASE_OUT_EXPO);
   public final Animation appear = new Animation(430L, Easing.EASE_OUT_BACK);
   public final Animation health = new Animation(300L, Easing.EASE_OUT_QUART);
   public final Animation healthGhost = new Animation(950L, Easing.EASE_OUT_QUART);
   public final Animation absorption = new Animation(280L, Easing.EASE_OUT_QUART);
   public final Animation headHit = new Animation(320L, Easing.EASE_OUT_CUBIC);

   public LivingEntity lastTarget;
   public int lastHurtTime;
   public float lastSeenHp = -1.0F;
   public float lastSeenAbsorption = -1.0F;

   public final StringBuilder formatBuffer = new StringBuilder(16);
   public final Formatter formatter = new Formatter(this.formatBuffer, Locale.US);
   public boolean hpTextValid;
   public int formattedHpBits;
   public String formattedHpText;

   public TargetHudElement() {
      super("targethud", 640.0F, 360.0F);
      this.appear.setValue(1.0);
   }

   @Override
   public float[] defaultPosition(int screenWidth, int screenHeight) {
      return new float[]{screenWidth / 2.0F - 72.0F, screenHeight / 2.0F + 90.0F};
   }

   @Override
   public void onRender() {
      if (mc.level == null) {
         this.lastTarget = null;
      }

      LivingEntity target = this.pickTarget();
      boolean visible = target != null;
      this.fade.animate(visible);
      this.fade.update();
      this.appear.update();

      if (!visible && this.fade.isFinished()) {
         this.lastTarget = null;
         this.lastSeenHp = -1.0F;
         this.lastSeenAbsorption = -1.0F;
      }

      if (target != null && target != this.lastTarget) {
         this.snapBars(target);
         this.lastHurtTime = target.hurtTime;
         this.lastSeenHp = target.getHealth();
         this.lastSeenAbsorption = target.getAbsorptionAmount();
         this.headHit.setValue(1.0);
         this.appear.setValue(0.0);
         this.appear.animate(1.0);
      }

      if (target != null) {
         this.lastTarget = target;
      }

      LivingEntity live = this.lastTarget;
      float fadeValue = Math.clamp((float)this.fade.getValue(), 0.0F, 1.0F);
      if (live == null || fadeValue <= 0.0F) {
         this.setWidth(0.0F);
         this.setHeight(0.0F);
         return;
      }

      this.tickHeadHit(live);
      if (this.style == Style.WEXSIDE) {
         this.drawWexside(live, fadeValue);
         this.drawEditorHint();
         return;
      }

      Font nameFont = FontRegistry.sfbold(14);
      Font hpFont = FontRegistry.sfbold(11);
      float hp = Math.max(0.0F, live.getHealth());
      float abs = Math.max(0.0F, live.getAbsorptionAmount());
      float maxHp = Math.max(live.getMaxHealth(), 1.0F);
      String name = live.getName().getString();
      String hpText = "HP: " + Math.round(hp + abs);
      float hpW = UiTextBatch.textWidth(hpFont, hpText);
      float textW = Math.clamp(
         Math.max(Math.max(UiTextBatch.textWidth(nameFont, name), hpW), MIN_TEXT_W), MIN_TEXT_W, MAX_TEXT_W
      );
      name = this.fitName(nameFont, name, textW);
         float headColumn = HEAD + GAP;
        float cardW = PAD + headColumn + textW + PAD + 2.0F;
       this.setSize(cardW, CARD_H + EQ_ROW_H);
       float x = this.getX();
       float y = this.getY();

      float cardY = y + EQ_ROW_H;
       float textX = x + PAD + headColumn;
      float hpFraction = Math.clamp(hp / maxHp, 0.0F, 1.0F);
      float absorptionFraction = Math.clamp(abs / maxHp, 0.0F, 1.0F);
      this.tickBars(hpFraction, absorptionFraction);
      Color.globalAlpha(fadeValue);
      this.drawCard(x, cardY, cardW);
      this.drawEquipment(live, x, y, cardW);
      UiTextBatch.text(nameFont, name, textX, cardY + 11.0F, UiTextBatch.white(255.0));
      UiTextBatch.text(hpFont, hpText, textX, cardY + 31.0F, UiTextBatch.white(228.0));
        this.drawHead(live, x + PAD, cardY + (CARD_H - HEAD) * 0.5F);
      this.drawBar(
         textX,
         cardY + 48.0F,
         textW,
         hpFraction,
         (float)this.health.getValue(),
         (float)this.healthGhost.getValue(),
         absorptionFraction,
         (float)this.absorption.getValue()
      );
      Color.globalAlpha(1.0F);
      this.drawEditorHint();
   }

   public void drawEditorHint() {
      if (!HudManager.isEditorOpen() || this.dragging || HudManager.settingsElement == this
         || !this.isHovered(HudManager.getMouseX(), HudManager.getMouseY())) {
         return;
      }
      Font font = FontRegistry.sfregular(10);
      String hint = "Двойной клик — стиль · ПКМ — выбор";
      float scale = HudManager.getHudScale();
       float screenWidth = mc.getWindow().getWidth() / scale;
       float screenHeight = mc.getWindow().getHeight() / scale;
      float width = UiTextBatch.textWidth(font, hint) + 16.0F;
      float x = Math.max(4.0F, Math.min(this.getX() + (this.getWidth() / scale - width) * 0.5F, screenWidth - width - 4.0F));
      float y = this.getY() + this.getHeight() / scale + 6.0F;
      if (y + 22.0F > screenHeight - 28.0F) {
         y = Math.max(4.0F, this.getY() - 28.0F);
      }
      UiTextBatch.panel(x, y, width, 22.0F, 6.0F);
      UiTextBatch.text(font, hint, x + 8.0F, UiTextBatch.centerYText(font, hint, y + 11.0F), UiTextBatch.white(190.0));
   }

   public void drawWexside(LivingEntity live, float reveal) {
      Font nameFont = FontRegistry.sfbold(14);
      float hp = Math.max(0.0F, live.getHealth());
      float abs = Math.max(0.0F, live.getAbsorptionAmount());
      float maxHp = Math.max(live.getMaxHealth(), 1.0F);
      String name = live.getName().getString();
      String hpText = Integer.toString(Math.round(hp + abs));
      int hpFontSize = 14;
      Font hpFont = FontRegistry.sfbold(hpFontSize);
      while (hpFontSize > 7 && UiTextBatch.textWidth(hpFont, hpText) > 28.0F) {
         hpFont = FontRegistry.sfbold(--hpFontSize);
      }
      int equipmentCount = 0;
      for (EquipmentSlot slot : EQUIPMENT_SLOTS) {
         if (!live.getItemBySlot(slot).isEmpty()) {
            equipmentCount++;
         }
      }
      float equipmentW = EQUIPMENT_SLOTS.length * WEXSIDE_ITEM + (EQUIPMENT_SLOTS.length - 1) * WEXSIDE_ITEM_GAP;
      float textW = Math.clamp(UiTextBatch.textWidth(nameFont, name), Math.max(equipmentW, MIN_TEXT_W), MAX_TEXT_W);
      name = this.fitName(nameFont, name, textW);
       float ringWidth = WEXSIDE_RING_R * 2.0F + 4.0F;
         float headColumn = WEXSIDE_HEAD + GAP;
        float cardW = PAD + headColumn + textW + GAP + ringWidth + PAD;
       this.setSize(cardW, WEXSIDE_H);
       float x = this.getX();
       float y = this.getY();
        float textX = x + PAD + headColumn;
      float cx = x + cardW * 0.5F;
      float cy = y + WEXSIDE_H * 0.5F;
      float ringX = x + cardW - PAD - ringWidth * 0.5F;
      this.tickBars(Math.clamp(hp / maxHp, 0.0F, 1.0F), Math.clamp(abs / maxHp, 0.0F, 1.0F));

      // Flush both sides of the transform so the shared HUD batches keep their own matrices.
      boolean collecting = UiTextBatch.isCollectingFrame();
      float drawScale = UiTextBatch.textScale();
      if (collecting) {
         UiTextBatch.flushFrame();
      }

      Matrix4fStack modelView = RenderSystem.getModelViewStack();
      modelView.pushMatrix();
      float previousAlpha = Color.getGlobalAlpha();
      try {
         modelView.translate(cx * drawScale, cy * drawScale, 0.0F);
         modelView.scale(reveal, reveal, 1.0F);
         modelView.translate(-cx * drawScale, -cy * drawScale, 0.0F);
         if (collecting) {
            UiTextBatch.beginFrame();
         }

         Color.globalAlpha(previousAlpha * reveal);
         UiTextBatch.panel(x, y, cardW, WEXSIDE_H, CARD_R);
           this.drawHead(live, x + PAD, y + (WEXSIDE_H - WEXSIDE_HEAD) * 0.5F, WEXSIDE_HEAD, HEAD_R);
         float nameY = equipmentCount > 0 ? y + 12.0F : UiTextBatch.centerYText(nameFont, name, cy);
         UiTextBatch.text(nameFont, name, textX, nameY, UiTextBatch.white(255.0));
         UiTextBatch.arc(ringX, cy, WEXSIDE_RING_R, 3.0F, -90.0F, 360.0F, AccentUtil.highlight(24.0), false);
         float sweep = Math.clamp((float)this.health.getValue(), 0.0F, 1.0F) * 360.0F;
         int healthEnd = ThemeManager.secondary();
         UiTextBatch.arc(ringX, cy, WEXSIDE_RING_R, 3.0F, -90.0F, sweep, Color.ofRGBA(0xFF000000 | healthEnd), false);
         float smoothAbsorption = Math.clamp((float)this.absorption.getValue(), 0.0F, 1.0F);
         if (smoothAbsorption > 0.002F) {
            UiTextBatch.arc(ringX, cy, WEXSIDE_RING_R, 3.0F, -90.0F, smoothAbsorption * 360.0F,
               Color.ofRGBA(0xFF000000 | ABS_TO), false);
         }
         UiTextBatch.textCentered(hpFont, hpText, ringX, UiTextBatch.centerYText(hpFont, hpText, cy), UiTextBatch.white(255.0));

         // Item rendering is deferred to the GUI pass and does not inherit modelView.
         int itemIndex = 0;
         for (EquipmentSlot slot : EQUIPMENT_SLOTS) {
            ItemStack stack = live.getItemBySlot(slot);
            if (stack.isEmpty()) {
               continue;
            }
            float itemX = textX + WEXSIDE_ITEM * 0.5F + itemIndex * (WEXSIDE_ITEM + WEXSIDE_ITEM_GAP);
            float itemY = y + 40.0F;
            float iconX = cx + (itemX - cx) * reveal;
            float iconY = cy + (itemY - cy) * reveal;
            float iconSize = WEXSIDE_ITEM * reveal;
            float alpha = previousAlpha * reveal;
            SetGuiPassUtil.submit(stack, iconX, iconY, iconSize, alpha);
            SubmitRemoveButtonUtil.submitDurability(stack, iconX, iconY, iconSize, alpha);
            itemIndex++;
         }
      } finally {
         try {
            if (collecting) {
               UiTextBatch.flushFrame();
            }
         } finally {
            Color.globalAlpha(previousAlpha);
            modelView.popMatrix();
            if (collecting) {
               UiTextBatch.beginFrame();
            }
         }
      }
   }

   public void tickBars(float hpFraction, float absorptionFraction) {
      this.health.animate(hpFraction);
      this.health.update();
      if (this.healthGhost.getValue() < this.health.getValue()) {
         this.healthGhost.setValue(this.health.getValue());
      } else {
         this.healthGhost.animate(hpFraction);
      }

      this.healthGhost.update();
      this.absorption.animate(absorptionFraction);
      this.absorption.update();
   }

   public void drawCard(float x, float y, float w) {
      UiTextBatch.panel(x, y, w, CARD_H, CARD_R);
   }

   public void drawEquipment(LivingEntity live, float x, float rowY, float cardW) {
      int count = 0;

      for (EquipmentSlot slot : EQUIPMENT_SLOTS) {
         if (!live.getItemBySlot(slot).isEmpty()) {
            count++;
         }
      }

      if (count == 0) {
         return;
      }

      float left = x + EQ_PAD;
      float usable = Math.max(EQ_ICON, cardW - EQ_PAD * 2.0F - EQ_ICON);
      float step = count > 1 ? usable / (float)(count - 1) : 0.0F;
      float cy = rowY + EQ_ICON * 0.5F + 1.0F;
      int index = 0;

      for (EquipmentSlot slot : EQUIPMENT_SLOTS) {
         ItemStack stack = live.getItemBySlot(slot);
         if (stack.isEmpty()) {
            continue;
         }

         float iconX = count > 1 ? left + index * step + EQ_ICON * 0.5F : x + cardW * 0.5F;
         SetGuiPassUtil.submit(stack, iconX, cy, EQ_ICON, 1.0F);
         SubmitRemoveButtonUtil.submitDurability(stack, iconX, cy, EQ_ICON, 1.0F);
         index++;
      }
   }

   public void drawBar(
      float barX, float barY, float barW, float fraction, float smooth, float ghost, float absorptionFraction, float smoothAbsorption
   ) {
      float round = BAR_H * 0.5F;
      UiTextBatch.rect(barX, barY, barW, BAR_H, round, AccentUtil.highlight(24.0));
      if (ghost > fraction) {
         UiTextBatch.rect(barX, barY, barW * Math.clamp(ghost, 0.0F, 1.0F), BAR_H, round, AccentUtil.highlight(70.0));
      }

      if (smooth > 0.002F) {
         this.drawBarFill(barX, barY, barW, smooth, ThemeManager.primary(), ThemeManager.secondary());
      }

      if (smoothAbsorption > 0.002F) {
         this.drawBarFill(barX, barY, barW, Math.clamp(smoothAbsorption, 0.0F, 1.0F), ABS_FROM, ABS_TO);
      }
   }

   /**
    * Draws the filled part of the bar as a run of solid-colour segments. Left side is
    * slightly darker, right side keeps the base colour (no bright highlight).
    */
   public void drawBarFill(float barX, float barY, float barW, float fill, int fromRgb, int toRgb) {
      float filled = barW * Math.clamp(fill, 0.0F, 1.0F);
      float radius = BAR_H * 0.5F;
      int steps = Math.max(2, (int)Math.ceil(filled / 2.0F));
      float stepW = filled / steps;

      for (int i = 0; i < steps; i++) {
         float t = (float)i / (float)(steps - 1);
         Color color = barColor(fromRgb, toRgb, t);
         float sx = barX + i * stepW;
         float w = i == steps - 1 ? stepW : stepW + 0.35F;
         Vector4d corners;
         if (i == 0 && i == steps - 1) {
            corners = new Vector4d(radius, radius, radius, radius);
         } else if (i == 0) {
            corners = new Vector4d(radius, radius, 0.0, 0.0);
         } else if (i == steps - 1) {
            corners = new Vector4d(0.0, 0.0, radius, radius);
         } else {
            corners = new Vector4d(0.0, 0.0, 0.0, 0.0);
         }

         UiTextBatch.rect(sx, barY, w, BAR_H, corners, color);
      }
   }

   public static Color barColor(int fromRgb, int toRgb, float t) {
      int fr = fromRgb >> 16 & 0xFF;
      int fg = fromRgb >> 8 & 0xFF;
      int fb = fromRgb & 0xFF;
      int tr = toRgb >> 16 & 0xFF;
      int tg = toRgb >> 8 & 0xFF;
      int tb = toRgb & 0xFF;
      return Color.of(
         Math.round(fr + (tr - fr) * t), Math.round(fg + (tg - fg) * t), Math.round(fb + (tb - fb) * t), 255
      );
   }

   public String formatAbs(float abs) {
      if (Math.abs(abs - Math.rint(abs)) < 0.05F) {
         return String.valueOf(Math.round(abs));
      }

      return this.formatHp(abs);
   }

   public void drawHead(LivingEntity live, float hx, float hy) {
      this.drawHead(live, hx, hy, HEAD, HEAD_R);
   }

   public void drawHead(LivingEntity live, float hx, float hy, float headSize, float headRadius) {
      float red = Math.clamp(1.0F - (float)this.headHit.getValue(), 0.0F, 1.0F);
      float pop = 0.88F + 0.12F * Math.clamp((float)this.appear.getValue(), 0.0F, 1.2F);
      float size = headSize * pop;
      hx += (headSize - size) * 0.5F;
      hy += (headSize - size) * 0.5F;
      float round = headRadius * pop;
      if (!(live instanceof Player)) {
         Font font = FontRegistry.sfbold(Math.max(18, Math.round(size * 0.72F)));
         Color color = Color.interpolateColors(AccentUtil.textPrimary(255.0), Color.of(255, 70, 70, 255), red);
         UiTextBatch.textCentered(font, "?", hx + size * 0.5F, UiTextBatch.centerYCap(font, hy + size * 0.5F), color);
         return;
      }
      int skin = this.skinTextureId(live);
      Color tint = Color.of(255, (int)(255.0F * (1.0F - 0.78F * red)), (int)(255.0F * (1.0F - 0.82F * red)), 255);
      if (skin != -1) {
         UiTextBatch.submitRoundedTexture(skin, hx, hy, size, size, round, tint, 0.125F, 0.125F, 0.25F, 0.25F, true);
          UiTextBatch.submitRoundedTexture(skin, hx, hy, size, size, round, tint, 0.625F, 0.125F, 0.75F, 0.25F, true);
      } else {
         UiTextBatch.rect(hx, hy, size, size, round, UiTextBatch.panelBgSoft());
         HudIcons.PLAYER.draw(
            Math.max(11, Math.round(size * 0.55F)),
            hx + size * 0.5F,
            hy + size * 0.5F,
            red > 0.2F ? Color.of(255, 90, 90, 255) : AccentUtil.accentIcon(255.0)
         );
      }

      if (red > 0.05F) {
         UiTextBatch.rect(hx, hy, size, size, round, Color.of(255, 40, 40, (int)(88.0F * red)));
      }
   }

   public String fitName(Font font, String name, float maxWidth) {
      if (UiTextBatch.textWidth(font, name) <= maxWidth) {
         return name;
      }

      String shortened = name;

      while (shortened.length() > 1 && UiTextBatch.textWidth(font, shortened + "..") > maxWidth) {
         shortened = shortened.substring(0, shortened.length() - 1);
      }

      return shortened + "..";
   }

   public void tickHeadHit(LivingEntity live) {
      float hp = live.getHealth();
      float abs = Math.max(0.0F, live.getAbsorptionAmount());
      float lostHp = this.lastSeenHp >= 0.0F ? Math.max(0.0F, this.lastSeenHp - hp) : 0.0F;
      float lostAbsorption = this.lastSeenAbsorption >= 0.0F ? Math.max(0.0F, this.lastSeenAbsorption - abs) : 0.0F;
      if (live.hurtTime > this.lastHurtTime || lostHp > 0.05F || lostAbsorption > 0.05F) {
         this.headHit.setValue(0.0);
      }

      this.headHit.animate(1.0);
      this.headHit.update();
      this.lastHurtTime = live.hurtTime;
      this.lastSeenHp = hp;
      this.lastSeenAbsorption = abs;
   }

   public void snapBars(LivingEntity target) {
      float maxHp = Math.max(target.getMaxHealth(), 1.0F);
      float hpFrac = Math.clamp(target.getHealth() / maxHp, 0.0F, 1.0F);
      float absFrac = Math.clamp(target.getAbsorptionAmount() / maxHp, 0.0F, 1.0F);
      this.health.setValue(hpFrac);
      this.healthGhost.setValue(hpFrac);
      this.absorption.setValue(absFrac);
   }

   public String formatHp(float hp) {
      int bits = Float.floatToIntBits(hp);
      if (!this.hpTextValid || bits != this.formattedHpBits) {
         this.formattedHpText = this.formatNumber("%.1f", hp);
         this.formattedHpBits = bits;
         this.hpTextValid = true;
      }

      return this.formattedHpText;
   }

   public String formatNumber(String pattern, float value) {
      this.formatBuffer.setLength(0);
      this.formatter.format(pattern, value);
      return this.formatBuffer.toString();
   }

   public LivingEntity pickTarget() {
      KillAura killAura = Templar.getInstance() != null && Templar.getInstance().getModuleManager() != null
         ? Templar.getInstance().getModuleManager().find(KillAura.class) : null;
      if (killAura != null && killAura.isEnabled() && killAura.target != null && killAura.target.isAlive()) {
         return killAura.target;
      }
      // Цель AttackAura — приоритетная для TargetHud, чтобы HUD показывал именно ту,
      // кого бьёт киллаура; без активной ауры показываем то, что под прицелом.
      Aura aura = Templar.getInstance() != null && Templar.getInstance().getModuleManager() != null
         ? Templar.getInstance().getModuleManager().find(Aura.class)
         : null;
      if (aura != null && aura.isEnabled() && aura.target != null && aura.target.isAlive()) {
         return aura.target;
      }

      if (mc.crosshairPickEntity instanceof LivingEntity living && living.isAlive() && living != mc.player) {
         return living;
      } else {
         return HudManager.isEditorOpen() ? mc.player : null;
      }
   }

   @Override
   public boolean isHovered(double mouseX, double mouseY) {
      if (this.style != Style.WEXSIDE) {
         return super.isHovered(mouseX, mouseY);
      }

      float reveal = Math.clamp((float)this.fade.getValue(), 0.0F, 1.0F);
      float scale = HudManager.getHudScale();
      float left = this.getX() * scale + this.getWidth() * (1.0F - reveal) * 0.5F;
      float top = this.getY() * scale + this.getHeight() * (1.0F - reveal) * 0.5F;
      return reveal > 0.0F && this.getWidth() > 0.0F && this.getHeight() > 0.0F
         && mouseX >= left && mouseX <= left + this.getWidth() * reveal
         && mouseY >= top && mouseY <= top + this.getHeight() * reveal;
   }

   @Override
   public boolean doubleClick(double mouseX, double mouseY) {
      Style[] styles = Style.values();
      this.style = styles[(this.style.ordinal() + 1) % styles.length];
      return true;
   }

   @Override
   public boolean hasSettings() {
      return true;
   }

   @Override
   public float settingsWidth() {
      return SETTINGS_W;
   }

   @Override
   public float settingsHeight() {
      return SETTINGS_H;
   }

   @Override
   public float settingsX() {
       float screenWidth = mc.getWindow().getWidth() / HudManager.getHudScale();
      return Math.max(4.0F, Math.min(this.getX(), screenWidth - SETTINGS_W - 4.0F));
   }

   @Override
   public float settingsY() {
      float scale = HudManager.getHudScale();
       float screenHeight = mc.getWindow().getHeight() / scale;
      float below = this.getY() + this.getHeight() / scale + 6.0F;
      float sy = below + SETTINGS_H <= screenHeight - 4.0F ? below : this.getY() - SETTINGS_H - 6.0F;
      return Math.max(4.0F, Math.min(sy, screenHeight - SETTINGS_H - 4.0F));
   }

   public float settingsDrawY() {
      return this.settingsY() + (1.0F - (float)this.settingsOpen.getValue()) * 6.0F;
   }

   @Override
   public boolean isSettingsHovered(double mouseX, double mouseY) {
      float scale = HudManager.getHudScale();
      return Watermark.hovered((float)mouseX / scale, (float)mouseY / scale, this.settingsX(), this.settingsDrawY(), SETTINGS_W, SETTINGS_H);
   }

   @Override
   public void renderSettings() {
      this.settingsOpen.update();
      float reveal = Math.clamp((float)this.settingsOpen.getValue(), 0.0F, 1.0F);
      float scale = HudManager.getHudScale();
      float mx = HudManager.getMouseX() / scale;
      float my = HudManager.getMouseY() / scale;
      float sx = this.settingsX();
      float sy = this.settingsDrawY();
      float previousAlpha = Color.getGlobalAlpha();
      Color.globalAlpha(previousAlpha * reveal);
      try {
         UiTextBatch.panelFading(sx, sy, SETTINGS_W, SETTINGS_H, 8.0F, reveal);
         UiTextBatch.text(FontRegistry.sfmedium(13), ClientText.label("Вид"), sx + 10.0F, sy + 10.0F, UiTextBatch.white(255.0));
         boolean closeHovered = Watermark.hovered(mx, my, sx + SETTINGS_W - 28.0F, sy + 4.0F, 24.0F, 24.0F);
         HudIcons.CLOSE.draw(13, sx + SETTINGS_W - 16.0F, sy + 16.0F, AccentUtil.accentIcon(closeHovered ? 255.0 : 160.0));
         Style[] styles = Style.values();
         float rowW = (SETTINGS_W - 12.0F - SETTINGS_GAP * (styles.length - 1)) / styles.length;
         for (int i = 0; i < styles.length; i++) {
            float rowX = sx + 6.0F + i * (rowW + SETTINGS_GAP);
            float rowY = sy + 36.0F;
            boolean selected = this.style == styles[i];
            boolean hovered = Watermark.hovered(mx, my, rowX, rowY, rowW, SETTINGS_ROW_H);
            UiTextBatch.rect(rowX, rowY, rowW, SETTINGS_ROW_H, 6.0F,
               UiTextBatch.accent(selected ? 38.0 : hovered ? 18.0 : 7.0));
            Font labelFont = FontRegistry.sfmedium(12);
            UiTextBatch.textCentered(labelFont, styles[i].label, rowX + rowW * 0.5F,
               UiTextBatch.centerYText(labelFont, styles[i].label, rowY + SETTINGS_ROW_H * 0.5F),
               selected || hovered ? AccentUtil.accentText(255.0) : UiTextBatch.white(210.0));
         }
      } finally {
         Color.globalAlpha(previousAlpha);
      }
   }

   @Override
   public void settingsOpened() {
      this.settingsOpen.animate(1.0);
   }

   @Override
   public void settingsClosing() {
      this.settingsOpen.animate(0.0);
   }

   @Override
   public boolean settingsCloseFinished() {
      return this.settingsOpen.getTarget() == 0.0 && this.settingsOpen.isFinished();
   }

   @Override
   public boolean settingsClick(double mouseX, double mouseY) {
      float scale = HudManager.getHudScale();
      float mx = (float)mouseX / scale;
      float my = (float)mouseY / scale;
      float sx = this.settingsX();
      float sy = this.settingsDrawY();
      if (Watermark.hovered(mx, my, sx + SETTINGS_W - 28.0F, sy + 4.0F, 24.0F, 24.0F)) {
         HudManager.closeSettings(this);
         return true;
      }

      Style[] styles = Style.values();
      float rowW = (SETTINGS_W - 12.0F - SETTINGS_GAP * (styles.length - 1)) / styles.length;
      for (int i = 0; i < styles.length; i++) {
         if (Watermark.hovered(mx, my, sx + 6.0F + i * (rowW + SETTINGS_GAP), sy + 36.0F, rowW, SETTINGS_ROW_H)) {
            if (this.style != styles[i]) {
               this.style = styles[i];
               HudManager.save();
            }
            return true;
         }
      }
      return false;
   }

   @Override
   public void saveCustom(JsonObject object) {
      object.addProperty("style", this.style.id);
   }

   @Override
   public void loadCustom(JsonObject object) {
      this.style = Style.WONDERFULL;
      if (object.has("style") && object.get("style").isJsonPrimitive() && object.getAsJsonPrimitive("style").isString()) {
         String savedStyle = object.get("style").getAsString();
         for (Style candidate : Style.values()) {
            if (candidate.id.equalsIgnoreCase(savedStyle)) {
               this.style = candidate;
               break;
            }
         }
      }
   }

   public int skinTextureId(LivingEntity target) {
      if (target instanceof Player player) {
         try {
            PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(player.getUUID()) : null;
            Identifier texture;
            if (info != null) {
               texture = info.getSkin().body().texturePath();
            } else {
               texture = DefaultPlayerSkin.get(player.getUUID()).body().texturePath();
            }

            AbstractTexture loaded = mc.getTextureManager().getTexture(texture);
            return TextureIdResolver.id(loaded);
         } catch (Throwable throwable) {
            return -1;
         }
      } else {
         return -1;
      }
   }
}
