package tech.templar.base.mixins;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderPipelines.class)
public interface IRenderPipelines {
   @Invoker("register")
   static RenderPipeline templar$register(RenderPipeline pipeline) {
      throw new AssertionError();
   }

   @Accessor("ENTITY_EMISSIVE_SNIPPET")
   static Snippet templar$entityEmissiveSnippet() {
      throw new AssertionError();
   }

   @Accessor("TERRAIN_SNIPPET")
   static Snippet templar$terrainSnippet() {
      throw new AssertionError();
   }
}
