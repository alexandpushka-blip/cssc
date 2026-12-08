package tech.templar.features.module.visuals;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import tech.templar.base.event.Event;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Size;

/**
 * Plays a short interface sound whenever any module is enabled or disabled.
 * The sound is non-positional, so it is heard at full volume regardless of
 * where the player is. A newly started sound stops the previous one.
 */
@ModuleInfo(
   name = "Client Sounds",
   desc = "Создает звук при включении/выключении функции",
   category = Category.Visuals
)
public class ClientSounds extends Module {
   private static ClientSounds instance;
   public final ColorMode mode = new ColorMode("Мод звука").values("Первый", "Второй", "Третий").defaultValue("Первый");
   public final Size volume = new Size("Громкость").mmi(0.0F, 300.0F, 5.0F).defaultValue(150.0F);
   private SoundInstance current;

   public ClientSounds() {
      instance = this;
   }

   public static void playToggle(boolean enabled) {
      ClientSounds module = instance;
      if (module != null && module.isEnabled()) {
         module.play(enabled);
      }
   }

   public static boolean isActive() {
      return instance != null && instance.isEnabled();
   }

   private void play(boolean enabled) {
      if (mc.getSoundManager() == null) {
         return;
      }

      if (this.current != null) {
         mc.getSoundManager().stop(this.current);
         this.current = null;
      }

      float gain = this.volume.getValue() / 100.0F * 2.0F;
      if (gain <= 0.0F) {
         return;
      }

      // forUI() plays on the MASTER category, so Minecraft multiplies it by the
      // master slider. Divide that slider back out: the module then keeps its own
      // loudness when the player raises or lowers the master volume. A muted
      // master still mutes the cue, which is the expected behaviour of a mute.
      float master = mc.options.getSoundSourceVolume(SoundSource.MASTER);
      if (master <= 0.01F) {
         return;
      }
      gain /= master;

      String suffix = this.mode.is("Второй") ? "1" : this.mode.is("Третий") ? "2" : "";
      String name = (enabled ? "module_enable" : "module_disable") + suffix;
      SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("templar", name));
      // The bundled cues are intentionally quiet; the module has its own gain
      // so the user does not have to max out the Minecraft master slider.
      this.current = SimpleSoundInstance.forUI(event, 1.0F, gain);
      mc.getSoundManager().play(this.current);
   }

   @Override
   public void onDisable() {
      if (this.current != null && mc.getSoundManager() != null) {
         mc.getSoundManager().stop(this.current);
      }

      this.current = null;
      super.onDisable();
   }

   @Override
   public void onEvent(Event event) {
   }
}
