package tech.templar.render;
import tech.templar.util.render.Submitting;
import tech.templar.util.ui.Context;

import java.util.IdentityHashMap;
import net.minecraft.world.item.ItemStack;

public final class HeldItemBatch {
   public static final IdentityHashMap<com.mojang.blaze3d.vertex.PoseStack.Pose, Submitting> bindings = new IdentityHashMap<>();
   public static Submitting submitting;

   public static void begin(ItemStack item, Context context) {
      if (submitting != null) {
         throw new IllegalStateException("Nested HMI item submission");
      }

      submitting = new Submitting(item, context);
   }

   public static void end() {
      submitting = null;
   }

   public static void mark(com.mojang.blaze3d.vertex.PoseStack.Pose pose) {
      if (submitting != null) {
         bindings.put(pose, submitting);
      }
   }

   public static Submitting get(com.mojang.blaze3d.vertex.PoseStack.Pose pose) {
      return bindings.get(pose);
   }

   public static void clear() {
      bindings.clear();
      submitting = null;
   }
}
