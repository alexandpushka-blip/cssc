package tech.templar.util.render;

import net.minecraft.resources.Identifier;

public final class DynamicIdentifier {
   private DynamicIdentifier() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static Identifier handsShader(String text) {
      return Identifier.fromNamespaceAndPath("templar", "core/dimas_hands/" + text);
   }
}
