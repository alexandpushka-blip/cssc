package tech.templar.util.world;

import net.minecraft.world.level.block.state.BlockState;

public record ChestLightSample(BlockState state, long position, int source, int light) {
}
