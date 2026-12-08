package tech.templar.ui;
import tech.templar.util.text.ClientText;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;
import tech.templar.render.HudIcons;

import net.minecraft.world.item.ItemStack;

public class Notification {
   public static final long FADE_OUT_MS = 160L;
   public final NotificationType kind;
   public final HudIcons.Glyph iconGlyph;
   public final String title;
   public final String detail;
   public final boolean enabled;
   public final long createdAt;
   public long expireAt;
   public final ItemStack stack;
   public int detailColor;
   public final Animation animation = new Animation(120L, Easing.LINEAR);
   public float posY = Float.NaN;

   public Notification(NotificationType kind, HudIcons.Glyph iconGlyph, String title, String detail, boolean enabled, long lifetime, ItemStack stack) {
      this.kind = kind;
      this.iconGlyph = iconGlyph;
      this.title = title;
      this.detail = detail;
      this.enabled = enabled;
      this.stack = stack;
      this.createdAt = System.currentTimeMillis();
      long until = this.createdAt + lifetime;
      this.expireAt = until < this.createdAt ? Long.MAX_VALUE : until;
      this.animation.animate(1.0);
   }

   public Notification(HudIcons.Glyph iconGlyph, String title, String detail, long lifetime) {
      this(NotificationType.INFO, iconGlyph, title, detail, false, lifetime, null);
   }

   public static Notification toggle(HudIcons.Glyph iconGlyph, String name, boolean enabled, long lifetime) {
      return new Notification(NotificationType.TOGGLE, iconGlyph, name, null, enabled, lifetime, null);
   }

   public static Notification playerGps(String name, long lifetime) {
      return new Notification(NotificationType.PLAYER_GPS, HudIcons.GPS, ClientText.label("Поставил метку на игрока '") + name + "'", null, false, lifetime, null);
   }

   public static Notification item(ItemStack stack, String title, String detail, long lifetime) {
      return new Notification(NotificationType.INFO, null, title, detail, false, lifetime, stack);
   }

   public Notification withDetailColor(int argb) {
      this.detailColor = argb;
      return this;
   }

   public void forceOut(long fadeMs) {
      long now = System.currentTimeMillis();
      long target = now + Math.max(80L, fadeMs);
      if (target < this.expireAt) {
         this.expireAt = target;
      }
   }

   public boolean update() {
      long now = System.currentTimeMillis();
      if (now >= this.expireAt - 160L) {
         this.animation.animate(0.0);
      }

      this.animation.update();
      return now >= this.expireAt && this.animation.getValue() <= 0.01;
   }

   public float progress() {
      return (float)this.animation.getValue();
   }

   public boolean isDead() {
      return System.currentTimeMillis() >= this.expireAt && this.animation.getValue() <= 0.01;
   }

   public NotificationType getKind() {
      return this.kind;
   }

   public HudIcons.Glyph getIconGlyph() {
      return this.iconGlyph;
   }

   public String getTitle() {
      return this.title;
   }

   public String getDetail() {
      return this.detail;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public ItemStack getStack() {
      return this.stack;
   }

   public int getDetailColor() {
      return this.detailColor;
   }
}
