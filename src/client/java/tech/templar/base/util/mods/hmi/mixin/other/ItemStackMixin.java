package tech.templar.base.util.mods.hmi.mixin.other;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import tech.templar.render.HmiTransformAccess;
import tech.templar.util.script.HmiPackManager;

@Mixin(ItemStack.class)
public class ItemStackMixin implements HmiTransformAccess {
   @Unique
   private int transform = -1;
   @Unique
   private int swingSpeed = 10;
   @Unique
   private int shouldRenderAsBlock = -1;

   @Override
   public void hmi$setTransform(boolean value) {
      this.transform = value ? 1 : 0;
   }

   @Override
   public void hmi$setTransform(int value) {
      this.transform = value;
   }

   @Override
   public int hmi$getTransform() {
      return HmiPackManager.active() ? this.transform : -1;
   }

   @Override
   public void hmi$setSwingSpeed(int value) {
      this.swingSpeed = value;
   }

   @Override
   public int hmi$getSwingSpeed() {
      return this.swingSpeed;
   }

   @Override
   public void hmi$setRenderAsBlock(boolean value) {
      this.shouldRenderAsBlock = value ? 1 : 0;
   }

   @Override
   public int hmi$getRenderAsBlock() {
      return 0;
   }
}
