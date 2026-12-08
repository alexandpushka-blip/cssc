package tech.templar.util.ui;
import tech.templar.util.render.Surface;

import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;

public record Armor(EquipmentSlot slot, List<Surface> surfaces, boolean foil) {
}
