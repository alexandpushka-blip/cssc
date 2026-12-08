package tech.templar.render;

import com.ferra13671.gltextureutils.GLTexture;
import com.ferra13671.gltextureutils.PathMode;
import com.ferra13671.gltextureutils.TextureFiltering;
import com.ferra13671.gltextureutils.TextureWrapping;
import com.ferra13671.gltextureutils.loader.FileEntry;
import com.ferra13671.gltextureutils.loader.TextureLoader;
import io.netty.util.collection.IntObjectHashMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

public class FontRegistry {
   public static GLTexture texture;
   public static final Map<String, IntObjectHashMap<Font>> fontCache = new HashMap<>();
   public static final IdentityHashMap<Font, String> fontSources = new IdentityHashMap<>();

   public static void init() {
      texture = TextureLoader.FILE_ENTRY
         .createTextureBuilder()
         .name("logo")
         .info(new FileEntry("assets/crm/textures/jvln-logo.png", PathMode.INSIDE_JAR))
         .filtering(TextureFiltering.SMOOTH)
         .wrapping(TextureWrapping.DEFAULT)
         .build();
   }

   public static Font load(String file, int size) {
      IntObjectHashMap<Font> family = fontCache.get(file);
      if (family == null) {
         family = new IntObjectHashMap();
         fontCache.put(file, family);
      }

      Font cached = (Font)family.get(size);
      if (cached != null) {
         return cached;
      }

      try {
         Font loaded = new Font(
            FontInfo.builder()
               .font(java.awt.Font.createFont(0, FontRegistry.class.getClassLoader().getResourceAsStream("assets/crm/fonts/" + file)))
               .fontSize(size)
               .fontType(FontType.Plain)
               .smoothFiltering(false)
               .build()
         );
         family.put(size, loaded);
         fontSources.put(loaded, file);
         return loaded;
      } catch (Exception e) {
         throw new RuntimeException(e);
      }
   }

   public static Font scaled(Font font, float scale) {
      if (font != null && !(Math.abs(scale - 1.0F) < 0.001F)) {
         String file = fontSources.get(font);
         if (file == null) {
            return font;
         }

         int scaledSize = Math.max(1, Math.round(font.getFont().getSize() * scale));
         return load(file, scaledSize);
      } else {
         return font;
      }
   }

   public static Font icons(int size) {
      return load("icons.otf", size);
   }

   public static Font templarLogo(int size) {
      return load("templar-logo.ttf", size);
   }

   public static Font templarSearch(int size) {
      return load("templar-search.ttf", size);
   }

   public static Font hudIcons(int size) {
      return load("hud-icons.ttf", size);
   }

   public static Font wicon(int size) {
      return load("wicon.ttf", size);
   }

   public static Font wicon1(int size) {
      return load("wicon1.ttf", size);
   }

   public static Font wicon2(int size) {
      return load("wicon2.ttf", size);
   }

   public static Font sfbold(int size) {
      return load("sfbold.otf", size);
   }

   public static Font sfmedium(int size) {
      return load("sfmedium.otf", size);
   }

   public static Font sfregular(int size) {
      return load("sfregular.otf", size);
   }

   public static Font sfsemibold(int size) {
      return load("sfsemibold.otf", size);
   }

   public static Font mntsb(int size) {
      return load("mntsb.ttf", size);
   }

   public static Font test(int size) {
      return load("test-font.otf", size);
   }

   public static Font templar_icon(int size) {
      return load("templar-icon.otf", size);
   }

   public static Font akzidenlight(int size) {
      return load("akzidenlight.otf", size);
   }

   public static Font akzidenmd(int size) {
      return load("akzidenmd.otf", size);
   }

   public static Font akzidenxt(int size) {
      return load("akzidenxt.otf", size);
   }
}
