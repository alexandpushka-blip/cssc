package tech.templar.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.level.block.state.BlockState;

public interface EmissiveBlockRenderAccess {
   void renderSingleBlockWithEmission(BlockState localState, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int value, ClientLevel localLevel, AbstractClientPlayer abstractClientPlayer);
}
