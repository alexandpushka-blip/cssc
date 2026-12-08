package tech.templar.util.script;
import tech.templar.util.cache.BoundedCache;

import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class JsItemsInstance {
   public static final Map<String, Item> CACHE = new BoundedCache<>();

   @LuaSafe
   public Item get(String name) {
      return CACHE.computeIfAbsent(name, id -> (Item)BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
   }

   @LuaSafe
   public String checkItemName(ItemStack item) {
      return item.getCustomName().toString();
   }
}
