package tech.templar.render;
import tech.templar.util.script.LuaSafe;

import net.minecraft.resources.Identifier;

public class TextureInstance {
   @LuaSafe
   public Identifier of(String namespace, String path) {
      return Identifier.fromNamespaceAndPath(namespace, path);
   }
}
