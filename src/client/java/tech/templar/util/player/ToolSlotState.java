package tech.templar.util.player;

import net.minecraft.world.level.block.state.BlockState;

public record ToolSlotState(int oldSlot, int slotToSpeed, BlockState blockState) {
}
