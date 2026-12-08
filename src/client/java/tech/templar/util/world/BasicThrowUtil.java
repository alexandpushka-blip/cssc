package tech.templar.util.world;
import tech.templar.util.player.SlotStacks;
import tech.templar.util.system.TaskScheduler;
import tech.templar.util.system.TimeTask;
import tech.templar.util.ui.Entry;
import tech.templar.util.ui.SharedState;
import tech.templar.network.SendPacketUtil;
import tech.templar.render.BlurAware;
import tech.templar.world.Rotation;
import tech.templar.world.RotationHandler;

import java.util.List;
import java.util.function.Predicate;
import lombok.Generated;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.PlayerHeadItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;

public final class BasicThrowUtil implements BlurAware {
   public static NonNullList<ItemStack> items = NonNullList.withSize(36, ItemStack.EMPTY);

   public static void basicThrow(Item item) {
      boolean itemInHand = false;

      for (InteractionHand hand : InteractionHand.values()) {
         if (mc.player.getItemInHand(hand).getItem() == item) {
            mc.gameMode.useItem(mc.player, hand);
            itemInHand = true;
            break;
         }
      }

      if (!itemInHand) {
         int hbSlot = find(item, 0, 9);
         int invSlot = find(item, 9, 36);
         if (hbSlot != -1) {
            int prevSlot = mc.player.getInventory().getSelectedSlot();
            SendPacketUtil.sendSilentPacket(new ServerboundSetCarriedItemPacket(hbSlot));
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            SendPacketUtil.sendSilentPacket(new ServerboundSetCarriedItemPacket(prevSlot));
         } else {
            if (invSlot != -1) {
               int prevSlot = mc.player.getInventory().getSelectedSlot();
               int[] swappedTo = new int[]{
                  mc.player.getInventory().getSelectedSlot() == 8
                     ? mc.player.getInventory().getSelectedSlot() - 1
                     : mc.player.getInventory().getSelectedSlot() + 1
               };
               SendPacketUtil.sendSilentPacket(new ServerboundSetCarriedItemPacket(swappedTo[0]));
               swapManager.grimSwap(0, invSlot, swappedTo[0], ContainerInput.SWAP);
               mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
               SendPacketUtil.sendSilentPacket(new ServerboundSetCarriedItemPacket(prevSlot));
               TaskScheduler.addTimeTask(new TimeTask(() -> 1, () -> {
                  swapManager.grimSwap(0, invSlot, swappedTo[0], ContainerInput.SWAP);
                  swappedTo[0] = -1;
               }, () -> true));
            }
         }
      }
   }

   public static int find(Item item) {
      for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
         SlotAccess stack = mc.player.getInventory().getSlot(i);
         if (stack != null && stack.get().getItem().equals(item)) {
            return i;
         }
      }

      return -1;
   }

   public static boolean isRightClickItem(ItemStack stack) {
      Item item = stack.getItem();
      return item instanceof BlockItem
         || item instanceof PotionItem
         || item instanceof ThrowablePotionItem
         || item instanceof SplashPotionItem
         || item instanceof BucketItem
         || item instanceof SpawnEggItem
         || item instanceof EnderpearlItem
         || item instanceof SnowballItem
         || item instanceof EggItem
         || item instanceof FireworkRocketItem
         || item instanceof BoatItem
         || item instanceof MinecartItem
         || item instanceof EndCrystalItem
         || stack.getItem().use(mc.level, mc.player, InteractionHand.MAIN_HAND).consumesAction();
   }

   public static int find(Item item, int start, int end) {
      for (int i = start; i < end; i++) {
         SlotAccess stack = mc.player.getInventory().getSlot(i);
         if (stack != null && stack.get().getItem().equals(item)) {
            return i;
         }
      }

      return -1;
   }

   public static int find(List<Item> items) {
      for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
         for (Item item : items) {
            SlotAccess stack = mc.player.getInventory().getSlot(i);
            if (stack != null && stack.get().getItem().equals(item)) {
               return i;
            }
         }
      }

      return -1;
   }

   public static int find(List<Item> items, int start, int end) {
      for (int i = start; i < end; i++) {
         for (Item item : items) {
            SlotAccess stack = mc.player.getInventory().getSlot(i);
            if (stack != null && stack.get().getItem().equals(item)) {
               return i;
            }
         }
      }

      return -1;
   }

   public static int find(ItemStack target) {
      return find(stack -> ItemStack.isSameItem(stack, target));
   }

   public static int find(ItemStack target, int start, int end) {
      return find(stack -> ItemStack.isSameItem(stack, target), start, end);
   }

   public static int findExact(ItemStack target) {
      return find(stack -> ItemStack.isSameItemSameComponents(stack, target));
   }

   public static int findExact(ItemStack target, int start, int end) {
      return find(stack -> ItemStack.isSameItemSameComponents(stack, target), start, end);
   }

   public static int find(Predicate<ItemStack> predicate) {
      return find(predicate, 0, 36);
   }

   public static int find(Predicate<ItemStack> predicate, int start, int end) {
      for (int i = start; i < end; i++) {
         SlotAccess stack = mc.player.getInventory().getSlot(i);
         if (stack != null && !stack.get().isEmpty() && predicate.test(stack.get())) {
            return i;
         }
      }

      return -1;
   }

   public static int findExclude(Predicate<ItemStack> predicate, int start, int end, int exclude) {
      for (int i = start; i < end; i++) {
         if (i != exclude) {
            SlotAccess stack = mc.player.getInventory().getSlot(i);
            if (stack != null && !stack.get().isEmpty() && predicate.test(stack.get())) {
               return i;
            }
         }
      }

      return -1;
   }

   public static double getMiningEfficiency(ItemStack stack) {
      double[] value = new double[]{0.0};
      EnchantmentHelper.forEachModifier(stack, EquipmentSlot.MAINHAND, (attribute, modifier) -> {
         if (attribute.is(Attributes.MINING_EFFICIENCY)) {
            value[0] += modifier.amount();
         }
      });
      return value[0];
   }

   public static float getDestroySpeed(ItemStack stack, BlockState state) {
      float speed = stack.getDestroySpeed(state);
      if (speed > 1.0F) {
         speed += (float)getMiningEfficiency(stack);
      }

      if (MobEffectUtil.hasDigSpeed(mc.player)) {
         speed *= 1.0F + (MobEffectUtil.getDigSpeedAmplification(mc.player) + 1) * 0.2F;
      }

      if (mc.player.hasEffect(MobEffects.MINING_FATIGUE)) {
         float scale = switch (mc.player.getEffect(MobEffects.MINING_FATIGUE).getAmplifier()) {
            case 0 -> 0.3F;
            case 1 -> 0.09F;
            case 2 -> 0.0027F;
            default -> 8.1E-4F;
         };
         speed *= scale;
      }

      speed *= (float)mc.player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
      if (mc.player.isEyeInFluid(FluidTags.WATER)) {
         speed *= (float)mc.player.getAttribute(Attributes.SUBMERGED_MINING_SPEED).getValue();
      }

      if (!mc.player.onGround()) {
         speed /= 3.0F;
      }

      return speed;
   }

   public static SlotStacks simulateClick(int slot, int button, ContainerInput containerInput) {
      if (mc.player == null) {
         return null;
      }

      SlotStacks data = null;
      AbstractContainerMenu menu = mc.player.containerMenu;
      if (menu != null && slot >= 0 && slot < menu.slots.size()) {
         int size = menu.slots.size();
         ItemStack[] saved = new ItemStack[size];

         for (int i = 0; i < size; i++) {
            saved[i] = menu.getSlot(i).getItem().copy();
         }

         ItemStack savedCarried = menu.getCarried().copy();
         menu.suppressRemoteUpdates();

         try {
            menu.clicked(slot, button, containerInput, mc.player);
            data = new SlotStacks(menu.getSlot(slot).getItem().copy(), menu.getCarried().copy());
         } catch (Exception exception) {
         } finally {
            for (int i = 0; i < size; i++) {
               menu.getSlot(i).set(saved[i]);
            }

            menu.setCarried(savedCarried);
            menu.resumeRemoteUpdates();
         }

         return data;
      } else {
         return null;
      }
   }

   public static int findBestToolForBlock(BlockState blockState) {
      if (mc.player == null) {
         return -1;
      }

      int bestSlot = -1;
      float bestSpeed = 1.0F;

      for (int i = 0; i < 9; i++) {
         ItemStack stack = mc.player.getInventory().getItem(i);
         if (!stack.isEmpty()) {
            float speed = getDestroySpeed(stack, blockState);
            if (speed > bestSpeed) {
               bestSpeed = speed;
               bestSlot = i;
            }
         }
      }

      return bestSlot;
   }

   public static int findBestElytraSlot() {
      int bestSlot = -1;
      double bestScore = -1.0;
      Registry<Enchantment> enchantmentRegistry = mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
      Holder<Enchantment> protection = enchantmentRegistry.getOrThrow(Enchantments.PROTECTION);
      Holder<Enchantment> unbreaking = enchantmentRegistry.getOrThrow(Enchantments.UNBREAKING);
      Holder<Enchantment> mending = enchantmentRegistry.getOrThrow(Enchantments.MENDING);

      for (int slot = 0; slot < 45; slot++) {
         ItemStack stack = mc.player.inventoryMenu.getSlot(slot).getItem();
         if (stack.is(Items.ELYTRA)) {
            int protLevel = EnchantmentHelper.getItemEnchantmentLevel(protection, stack);
            int unbLevel = EnchantmentHelper.getItemEnchantmentLevel(unbreaking, stack);
            int mendLevel = EnchantmentHelper.getItemEnchantmentLevel(mending, stack);
            int maxDurability = stack.getMaxDamage();
            int remaining = maxDurability - stack.getDamageValue();
            double effectiveDurability = remaining * (1.0 + unbLevel);
            double score = (effectiveDurability + (mendLevel > 0 ? 500.0 : 0.0)) * 10000.0 + protLevel * 100000.0;
            if (score > bestScore) {
               bestScore = score;
               bestSlot = slot;
            }
         }
      }

      return bestSlot;
   }

   public static int findBestChestplateSlot() {
      int bestSlot = -1;
      double bestScore = -1.0;
      Registry<Enchantment> enchantmentRegistry = mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
      Holder<Enchantment> protection = enchantmentRegistry.getOrThrow(Enchantments.PROTECTION);
      Holder<Enchantment> unbreaking = enchantmentRegistry.getOrThrow(Enchantments.UNBREAKING);
      Holder<Enchantment> mending = enchantmentRegistry.getOrThrow(Enchantments.MENDING);

      for (int slot = 0; slot < 45; slot++) {
         ItemStack stack = mc.player.inventoryMenu.getSlot(slot).getItem();
         if (stack.is(Items.NETHERITE_CHESTPLATE)
            || stack.is(Items.DIAMOND_CHESTPLATE)
            || stack.is(Items.IRON_CHESTPLATE)
            || stack.is(Items.GOLDEN_CHESTPLATE)
            || stack.is(Items.CHAINMAIL_CHESTPLATE)
            || stack.is(Items.LEATHER_CHESTPLATE)) {
            int protLevel = EnchantmentHelper.getItemEnchantmentLevel(protection, stack);
            int unbLevel = EnchantmentHelper.getItemEnchantmentLevel(unbreaking, stack);
            int mendLevel = EnchantmentHelper.getItemEnchantmentLevel(mending, stack);
            int armorTypePriority = getChestplatePriority(stack.getItem());
            int maxDurability = stack.getMaxDamage();
            int remaining = maxDurability - stack.getDamageValue();
            double effectiveDurability = remaining * (1.0 + unbLevel);
            double score = armorTypePriority * 1.0E8 + (effectiveDurability + (mendLevel > 0 ? 500.0 : 0.0)) * 10000.0 + protLevel * 100000.0;
            if (score > bestScore) {
               bestScore = score;
               bestSlot = slot;
            }
         }
      }

      return bestSlot;
   }

   public static int getChestplatePriority(Item item) {
      if (item == Items.NETHERITE_CHESTPLATE) {
         return 6;
      } else if (item == Items.DIAMOND_CHESTPLATE) {
         return 5;
      } else if (item == Items.IRON_CHESTPLATE) {
         return 4;
      } else if (item == Items.CHAINMAIL_CHESTPLATE) {
         return 3;
      } else if (item == Items.GOLDEN_CHESTPLATE) {
         return 2;
      } else {
         return item == Items.LEATHER_CHESTPLATE ? 1 : 0;
      }
   }

   public static int findBestSlotByAttribute(Holder<Attribute> attribute) {
      return findBestSlotByAttribute(attribute, null);
   }

   public static int findBestSlotByAttribute(Holder<Attribute> attribute, EquipmentSlot slot) {
      int bestSlot = -1;
      double bestValue = 0.0;

      for (int s = 0; s < 45; s++) {
         ItemStack stack = mc.player.inventoryMenu.getSlot(s).getItem();
         if (!stack.isEmpty() && stack.getItem() instanceof PlayerHeadItem) {
            ItemAttributeModifiers mods = (ItemAttributeModifiers)stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
            if (mods != null) {
               double value = 0.0;
               if (slot == null) {
                  for (net.minecraft.world.item.component.ItemAttributeModifiers.Entry entry : mods.modifiers()) {
                     if (entry.attribute().is(attribute) && entry.modifier().operation() == Operation.ADD_VALUE) {
                        value += entry.modifier().amount();
                     }
                  }
               } else {
                  double[] acc = new double[]{0.0};
                  mods.forEach(slot, (attrHolder, mod) -> {
                     if (attrHolder.is(attribute) && mod.operation() == Operation.ADD_VALUE) {
                        acc[0] += mod.amount();
                     }
                  });
                  value = acc[0];
               }

               if (value > bestValue) {
                  bestValue = value;
                  bestSlot = s;
               }
            }
         }
      }

      return bestSlot;
   }

   public static void legitThrow(Item item) {
      int slot = find(item, 9, 45);
      int slotHotbar = find(item, 0, 9);
      if (mc.player.getMainHandItem().getItem() == item) {
         if (!mc.player.getMainHandItem().isEmpty() && mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND) instanceof Success success) {
            if (success.swingSource() == SwingSource.CLIENT) {
               mc.player.swing(InteractionHand.MAIN_HAND);
            }

            mc.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
         }
      } else if (mc.player.getOffhandItem().getItem() == item) {
         if (!mc.player.getMainHandItem().isEmpty() && mc.gameMode.useItem(mc.player, InteractionHand.OFF_HAND) instanceof Success success) {
            if (success.swingSource() == SwingSource.CLIENT) {
               mc.player.swing(InteractionHand.OFF_HAND);
            }

            mc.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.OFF_HAND);
         }
      } else if (slotHotbar != -1) {
         swapManager.swap(0, 45, slotHotbar, ContainerInput.SWAP, () -> {
            items = mc.player.getInventory().getNonEquipmentItems();
            SlotAccess slotIn = mc.player.getInventory().getSlot(40);
            if (slotIn != null && slotIn.get().getItem() == Items.FIREWORK_ROCKET) {
               slotIn.get().setCount(slotIn.get().getCount() - 1);
            }

            SharedState.elytraSwapCounter = 0.0F;
            RotationHandler.update(new Rotation(mc.player.getYRot() + 1.0E-4F, mc.player.getXRot()), 360.0F, 360.0F, 360.0F, 360.0F, 0, 9999, false);
            mc.gameMode.useItem(mc.player, InteractionHand.OFF_HAND);
            swapManager.swap(0, 45, slotHotbar, ContainerInput.SWAP);
         });
      } else {
         if (slot != -1) {
            swapManager.swap(0, slot, 8, ContainerInput.SWAP, () -> swapManager.swap(0, 45, 8, ContainerInput.SWAP, () -> {
               items = mc.player.getInventory().getNonEquipmentItems();
               SlotAccess slotIn = mc.player.getInventory().getSlot(40);
               if (slotIn != null && slotIn.get().getItem() == Items.FIREWORK_ROCKET) {
                  slotIn.get().setCount(slotIn.get().getCount() - 1);
               }

               SharedState.elytraSwapCounter = 0.0F;
               RotationHandler.update(new Rotation(mc.player.getYRot() + 1.0E-4F, mc.player.getXRot()), 360.0F, 360.0F, 360.0F, 360.0F, 0, 9999, false);
               mc.gameMode.useItem(mc.player, InteractionHand.OFF_HAND);
               swapManager.swap(0, 45, 8, ContainerInput.SWAP, () -> swapManager.swap(0, slot, 8, ContainerInput.SWAP));
            }));
         }
      }
   }

   public static void superLegitThrow(Item item) {
      int slot = find(item, 9, 45);
      int slotHotbar = find(item, 0, 9);
      int previousSlot = mc.player.getInventory().getSelectedSlot();
      if (mc.player.getMainHandItem().getItem() == item) {
         useItemSwing(InteractionHand.MAIN_HAND);
      } else if (mc.player.getOffhandItem().getItem() == item) {
         useItemSwing(InteractionHand.OFF_HAND);
      } else if (slotHotbar != -1) {
         mc.player.getInventory().setSelectedSlot(slotHotbar);
         RotationHandler.update(new Rotation(mc.player.getYRot() + 1.0E-4F, mc.player.getXRot()), 360.0F, 360.0F, 360.0F, 360.0F, 0, 9999, false);
         useItemSwing(InteractionHand.MAIN_HAND);
         if (slot != previousSlot) {
            swapManager.silentBack(previousSlot);
         }
      } else {
         if (slot != -1) {
            swapManager.swap(0, slot, 8, ContainerInput.SWAP, () -> {
               mc.player.getInventory().setSelectedSlot(8);
               RotationHandler.update(new Rotation(mc.player.getYRot() + 1.0E-4F, mc.player.getXRot()), 360.0F, 360.0F, 360.0F, 360.0F, 0, 9999, false);
               useItemSwing(InteractionHand.MAIN_HAND);
               if (slot != previousSlot) {
                  swapManager.silentBack(previousSlot);
               }

               TaskScheduler.addTimeTask(new TimeTask(() -> 8, () -> swapManager.swap(0, slot, 8, ContainerInput.SWAP), () -> true));
            });
         }
      }
   }

   public static void useItemSwing(InteractionHand hand) {
      if (mc.gameMode.useItem(mc.player, hand) instanceof Success success) {
         if (success.swingSource() == SwingSource.CLIENT) {
            mc.player.swing(hand);
         }

         mc.gameRenderer.itemInHandRenderer.itemUsed(hand);
      }
   }

   @Generated
   public BasicThrowUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
