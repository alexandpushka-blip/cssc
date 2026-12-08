package tech.templar.render;

public final class FontGenerationUtil {
   public static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("templar.renderCaches", "true"));
   public static volatile long fontGeneration;

   public static long fontGeneration() {
      return fontGeneration;
   }

   public static void invalidateFonts() {
      fontGeneration++;
   }
}
