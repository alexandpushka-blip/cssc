package tech.templar.util.render;
import tech.templar.util.ui.Context;
import tech.templar.render.Pose;

import java.util.IdentityHashMap;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public final class Submitting {
   public final ItemStack item;
   public final Context context;
   public List<ByIndex> poses;
   public IdentityHashMap<Object, com.mojang.blaze3d.vertex.PoseStack.Pose[]> posedQuads;

   public Submitting(ItemStack item, Context context) {
      this.item = item;
      this.context = context;
   }
}
