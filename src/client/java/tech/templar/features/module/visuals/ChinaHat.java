package tech.templar.features.module.visuals;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.base.event.Event;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Size;
import tech.templar.render.ChinaHatBatch;
import tech.templar.render.RenderGlowingUtil;
import tech.templar.ui.ThemeManager;

@ModuleInfo(name = "China Hat", desc = "Шляпа с аккуратным краем и анимированной заливкой", category = Category.Visuals)
public final class ChinaHat extends Module {
   public final ColorMode style = new ColorMode("Заливка")
      .values("Обычный", "Жидкость", "Сияние", "Галактика", "Магма", "Кристалл", "Перламутр").defaultValue("Обычный");
   public final Glow friends = new Glow("На друзьях").defaultValue(false);
   public final Size radius = new Size("Радиус").mmi(0.35F, 0.9F, 0.025F).defaultValue(0.58F);
   public final Size height = new Size("Высота").mmi(0.1F, 0.5F, 0.025F).defaultValue(0.24F);
   public final Size opacity = new Size("Непрозрачность").mmi(0.2F, 1.0F, 0.05F).defaultValue(0.85F);

   @Override
   public void onEvent(Event event) {
      if (!(event instanceof WorldRenderEvent) || mc.level == null || mc.player == null) return;
      Vec3 camera = mc.gameRenderer.mainCamera().position();
      float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      ChinaHatBatch.begin();
      for (Player player : mc.level.players()) {
         boolean local = player == mc.player;
         if (player.isSpectator() || player.isInvisible() || !player.isAlive()
            || local && mc.options.getCameraType().isFirstPerson()
            || !local && (!this.friends.getValue() || !Templar.getInstance().getFriendManager().isFriend(player.getScoreboardName()))) continue;
         Vec3 position = player.getPosition(partial).subtract(camera);
         float x = (float)position.x, y = (float)position.y + player.getBbHeight() + 0.035F, z = (float)position.z;
         float r = this.radius.getValue(), top = y + this.height.getValue();
         for (int segment = 0; segment < 96; segment++) {
            double a = segment * Math.PI * 2 / 96, b = (segment + 1) * Math.PI * 2 / 96;
            float ax = (float)Math.cos(a), az = (float)Math.sin(a), bx = (float)Math.cos(b), bz = (float)Math.sin(b);
            int color = RenderGlowingUtil.withAlpha(ThemeManager.mix(ThemeManager.primary(), ThemeManager.secondary(), (ax + 1) * 0.5F), this.opacity.getValue());
            // One continuous cone; no wide outline ribbon or duplicated rim geometry.
            ChinaHatBatch.tri(x, top, z, 0.5F, 0.5F,
               x + ax*r, y, z + az*r, ax*0.5F+0.5F, az*0.5F+0.5F,
               x + bx*r, y, z + bz*r, bx*0.5F+0.5F, bz*0.5F+0.5F, color);
         }
      }
      int mode = switch (this.style.getValue()) {
         case "Жидкость" -> 1; case "Сияние" -> 2; case "Галактика" -> 3;
         case "Магма" -> 4; case "Кристалл" -> 5; case "Перламутр" -> 6; default -> 0;
      };
      ChinaHatBatch.flush((System.nanoTime() % 1_000_000_000_000L) / 1.0E9F, mode);
   }
}
