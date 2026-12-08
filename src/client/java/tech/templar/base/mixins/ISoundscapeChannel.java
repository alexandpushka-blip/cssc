package tech.templar.base.mixins;

import com.mojang.blaze3d.audio.Channel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Channel.class)
public interface ISoundscapeChannel {
   @Accessor("source")
   int templar$getSource();
}
