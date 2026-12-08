package tech.templar.util.system;
import tech.templar.util.script.LuaSafe;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public class SInstance {
   @LuaSafe
   public void playSound(String id, double volume) {
      Minecraft.getInstance().player.playSound(SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id)), (float)volume, 1.0F);
   }
}
