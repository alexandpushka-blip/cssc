package tech.templar.util.render;
import tech.templar.util.math.Bounds;
import tech.templar.util.text.Label;

import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;

public record FrameEntry(
   Vec2 pos, Label label, List<ItemStack> items, Bounds nameBounds, Bounds bounds, boolean friend, Identifier skin, ItemStack nameItem, float iconInset
) {

   public static FrameEntry create(
      Vec2 pos, Label label, float textWidth, float nameHeight, List<ItemStack> items, boolean friend, Identifier skin, ItemStack nameItem
   ) {
      float iconInset = skin == null && nameItem.isEmpty() ? 0.0F : 16.0F;
      float height = iconInset > 0.0F ? Math.max(nameHeight, 17.0F) : nameHeight;
      Bounds nameBounds = Bounds.of(pos.x - (textWidth + iconInset) / 2.0F - 4.0F, pos.y - 2.0F, textWidth + iconInset + 8.0F, height);
      if (items.isEmpty()) {
         return new FrameEntry(pos, label, items, nameBounds, nameBounds, friend, skin, nameItem, iconInset);
      }

      float itemWidth = items.size() * 13.0F + (items.size() - 1) * 2.0F + 6.0F;
      float itemHeight = 19.0F;
      Bounds itemBounds = Bounds.of(pos.x - itemWidth / 2.0F, nameBounds.y() - itemHeight - 3.0F, itemWidth, itemHeight);
      return new FrameEntry(pos, label, items, nameBounds, nameBounds.union(itemBounds), friend, skin, nameItem, iconInset);
   }
}
