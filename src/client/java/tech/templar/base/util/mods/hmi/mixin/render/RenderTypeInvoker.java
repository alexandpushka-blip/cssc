package tech.templar.base.util.mods.hmi.mixin.render;

import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderType.class)
public interface RenderTypeInvoker {
   @Invoker("create")
   static RenderType hmi$create(String name, RenderSetup setup) {
      throw new AssertionError();
   }
}
