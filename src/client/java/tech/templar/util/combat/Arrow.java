package tech.templar.util.combat;
import tech.templar.base.setting.Setting;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BooleanSupplier;
import lombok.Generated;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public class Arrow extends Setting<ItemStack> {
   public final ConcurrentLinkedQueue<ItemStack> stacks = new ConcurrentLinkedQueue<>();
   public final Map<ItemStack, List<Setting<?>>> clonedSettingsByStack = new IdentityHashMap<>();
   public boolean cloningSettings = true;

   public Arrow(String name) {
      super(name);
      super.exclusion();
   }

   public Arrow withoutCloning() {
      this.cloningSettings = false;
      return this;
   }

   public Arrow exclusion() {
      super.exclusion();
      return this;
   }

   public Arrow setVisible(BooleanSupplier visible) {
      this.visible = visible;
      return this;
   }

   public Arrow copy() {
      Arrow copy = new Arrow(this.getName());
      copy.getStacks().addAll(this.getStacks());
      if (this.getValue() != null) {
         copy.setValue(this.getValue());
      }

      return copy;
   }

   public boolean addStack(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && this.findByItemNameAndAttributes(stack) == null) {
         this.stacks.add(stack.copy());
         return true;
      } else {
         return false;
      }
   }

   public boolean removeStack(ItemStack stack) {
      if (stack != null && this.stacks.remove(stack)) {
         this.removeClonedSettings(stack);
         if (this.getValue() != null && ItemStack.isSameItemSameComponents(this.getValue(), stack)) {
            this.setValue(null);
         }

         return true;
      } else {
         return false;
      }
   }

   public void addClonedSettings(ItemStack stack, List<Setting<?>> settings) {
      if (stack != null && settings != null && !settings.isEmpty() && this.getModule() != null) {
         this.removeClonedSettings(stack);
         List<Setting<?>> ownedSettings = new ArrayList<>(settings);

         for (Setting<?> setting : ownedSettings) {
            setting.setModule(this.getModule());
         }

         this.getModule().getSettings().addAll(ownedSettings);
         this.clonedSettingsByStack.put(stack, ownedSettings);
      }
   }

   public List<Setting<?>> ensureClonedSettings(ItemStack stack) {
      ItemStack stored = this.findByItemNameAndAttributes(stack);
      if (this.cloningSettings && stored != null && this.getModule() != null) {
         List<Setting<?>> existing = this.clonedSettingsByStack.get(stored);
         if (existing != null) {
            return List.copyOf(existing);
         }

         List<Setting<?>> copies = new ArrayList<>();

         for (Setting<?> setting : List.copyOf(this.getModule().getSettings())) {
            if (!setting.isExcludedFromStackCopy() && !setting.isCloned()) {
               Setting<?> copy = setting.copy();
               copy.setVisible(() -> this.getValue() == stored);
               copy.setCloned(true);
               copies.add(copy);
            }
         }

         this.addClonedSettings(stored, copies);
         return List.copyOf(copies);
      } else {
         return List.of();
      }
   }

   public List<Setting<?>> getClonedSettings(ItemStack stack) {
      ItemStack stored = this.findByItemNameAndAttributes(stack);
      if (stored == null) {
         return List.of();
      }

      List<Setting<?>> settings = this.clonedSettingsByStack.get(stored);
      return settings == null ? List.of() : List.copyOf(settings);
   }

   public void clearStacks() {
      if (this.getModule() != null && this.getModule().getSettingsCache() != null) {
         for (List<Setting<?>> settings : this.clonedSettingsByStack.values()) {
            this.getModule().getSettingsCache().removeAll(settings);
         }
      }

      this.clonedSettingsByStack.clear();
      this.stacks.clear();
      this.setValue(null);
   }

   public void removeClonedSettings(ItemStack stack) {
      List<Setting<?>> settings = this.clonedSettingsByStack.remove(stack);
      if (settings != null && this.getModule() != null && this.getModule().getSettingsCache() != null) {
         this.getModule().getSettingsCache().removeAll(settings);
      }
   }

   public ItemStack findByItemNameAndAttributes(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         for (ItemStack stored : this.stacks) {
            if (matchesItemNameAndAttributes(stored, stack)) {
               return stored;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public <S extends Setting<?>> S settingFor(ItemStack stack, S fallback) {
      ItemStack stored = this.findByItemNameAndAttributes(stack);
      if (stored == null) {
         return fallback;
      }

      List<Setting<?>> settings = this.clonedSettingsByStack.get(stored);
      if (settings == null) {
         settings = this.ensureClonedSettings(stored);
      }

      for (Setting<?> setting : settings) {
         if (setting.getClass() == fallback.getClass() && setting.getName().equals(fallback.getName())) {
            return (S)setting;
         }
      }

      return fallback;
   }

   public static boolean matchesItemNameAndAttributes(ItemStack first, ItemStack second) {
      if (first == null || second == null || first.isEmpty() || second.isEmpty()) {
         return false;
      }

      if (!ItemStack.isSameItem(first, second)) {
         return false;
      }

      if (!first.getHoverName().equals(second.getHoverName())) {
         return false;
      }

      ItemAttributeModifiers firstAttributes = (ItemAttributeModifiers)first.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
      ItemAttributeModifiers secondAttributes = (ItemAttributeModifiers)second.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
      return Objects.equals(firstAttributes, secondAttributes);
   }

   public ItemStack findEquivalent(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         for (ItemStack stored : this.stacks) {
            if (ItemStack.isSameItemSameComponents(stored, stack)) {
               return stored;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   @Generated
   public ConcurrentLinkedQueue<ItemStack> getStacks() {
      return this.stacks;
   }

   @Generated
   public boolean isCloningSettings() {
      return this.cloningSettings;
   }
}
