package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSection;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildContext;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderTask;
import net.caffeinemc.mods.sodium.client.render.chunk.occlusion.DirectionalVisGraph;
import net.caffeinemc.mods.sodium.client.util.task.CancellationToken;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.util.render.Build;
import tech.templar.world.BlockSelection;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask", remap = false)
public abstract class SodiumCameraClipTaskMixin {
   @WrapMethod(
      method = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;"
   )
   private ChunkBuildOutput templar$clipSnapshot(ChunkBuildContext context, CancellationToken token, Operation<ChunkBuildOutput> original) {
      Build previous = BlockSelection.beginBuild(true);

      try {
         return (ChunkBuildOutput)original.call(new Object[]{context, token});
      } finally {
         BlockSelection.endBuild(previous);
      }
   }

   @WrapOperation(
      method = "execute",
      at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/occlusion/DirectionalVisGraph;setOpaque(III)V"),
      require = 0
   )
   private void templar$transparentOcclusion(DirectionalVisGraph graph, int x, int y, int z, Operation<Void> original) {
      RenderSection section = ((ChunkBuilderTask)(Object)this).getRenderSection();
      if (!BlockSelection.contains(section.getOriginX() + x, section.getOriginY() + y, section.getOriginZ() + z)) {
         original.call(new Object[]{graph, x, y, z});
      }
   }
}
