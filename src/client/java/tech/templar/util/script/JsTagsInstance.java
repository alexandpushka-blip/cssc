package tech.templar.util.script;
import tech.templar.util.cache.BoundedCache;

import java.util.Map;
import net.fabricmc.fabric.impl.tag.convention.v2.TagRegistration;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class JsTagsInstance {
   public static final Map<String, TagKey<Item>> VANILLA = new BoundedCache<>();
   public static final Map<String, TagKey<Item>> FABRIC = new BoundedCache<>();

   @LuaSafe
   public TagKey<Item> getVanillaTag(String id) {
      return VANILLA.computeIfAbsent(id, name -> TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace(name)));
   }

   @LuaSafe
   public TagKey<Item> getFabricTag(String id) {
      return FABRIC.computeIfAbsent(id, name -> TagRegistration.ITEM_TAG.registerC(name));
   }
}
