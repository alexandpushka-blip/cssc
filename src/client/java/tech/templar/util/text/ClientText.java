package tech.templar.util.text;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Localizes only client-owned labels; never pass chat, nicknames or editable values here. */
public final class ClientText {
   private static final Map<String, String> KEYS = new ConcurrentHashMap<>();

   private ClientText() {
   }

   private static String key(String source) {
      return KEYS.computeIfAbsent(source, text -> {
         try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return "templar.label." + HexFormat.of().formatHex(digest, 0, 8);
         } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
         }
      });
   }

   public static MutableComponent component(String russian) {
      return Component.translatableWithFallback(key(russian), russian);
   }

   public static String label(String russian) {
      String language = Minecraft.getInstance().getLanguageManager().getSelected();
      if (russian == null || language == null || !(language.equals("en") || language.startsWith("en_"))) {
         return russian;
      }
      String key = key(russian);
      String translated = I18n.get(key);
      return key.equals(translated) ? russian : translated;
   }
}
