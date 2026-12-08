package tech.templar.ui;

import java.util.List;
import net.minecraft.world.item.ItemStack;

public record FramePanel(List<ItemStack> items, float x, float y, float w, float h) {
}
