package tech.templar.render.hands;

import lombok.Generated;
import net.minecraft.resources.Identifier;

public final class IdentifierFactory {
   private static final String SHADER_NAMESPACE = "templar";
   private static final String FONT_NAMESPACE = "templar";
   private static final String IMAGE_NAMESPACE = "templar";
   private static final String NO_INSTANTIATION_MESSAGE = "This is a utility class and cannot be instantiated";

   public static Identifier createFontId(String var0) {
      String path = var0.startsWith("fonts/") ? var0 : "fonts/" + var0;
      return Identifier.fromNamespaceAndPath(FONT_NAMESPACE, path);
   }

   @Generated
   private IdentifierFactory() {
      throw new UnsupportedOperationException(NO_INSTANTIATION_MESSAGE);
   }

   public static Identifier createImageId(String var0) {
      String path = var0.startsWith("images/") ? var0 : "images/" + var0;
      if (!path.endsWith(".png")) {
         path = path + ".png";
      }
      return Identifier.fromNamespaceAndPath(IMAGE_NAMESPACE, path);
   }

   public static Identifier createShaderId(String var0) {
      String path = var0.startsWith("core/imported_hands/") ? var0 : "core/imported_hands/" + var0;
      return Identifier.fromNamespaceAndPath(SHADER_NAMESPACE, path);
   }
}
