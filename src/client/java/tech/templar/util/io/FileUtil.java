package tech.templar.util.io;
import tech.templar.util.text.ClientText;
import tech.templar.util.cache.Saved;
import tech.templar.auth.Account;
import tech.templar.auth.AuthException;
import tech.templar.ui.Windows;
import tech.templar.world.Path;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.jna.Platform;
import com.sun.jna.platform.win32.Crypt32Util;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.UUID;

public final class FileUtil {
   public static final java.nio.file.Path ROOT = java.nio.file.Path.of("Templar", "accounts-secure");

   public static java.nio.file.Path file(String identity) {
      return ROOT.resolve(UUID.fromString(identity) + ".bin");
   }

   public static boolean contains(String identity) {
      return Files.isRegularFile(file(identity));
   }

   public static void save(Account account) throws Exception {
      if (!Platform.isWindows()) {
         throw new AuthException(ClientText.label("Безопасное сохранение аккаунтов доступно только в Windows."));
      }

      JsonObject data = new JsonObject();
      data.addProperty("clientId", account.clientId);
      data.addProperty("refreshToken", account.refreshToken);
      data.addProperty("uuid", account.uuid.toString());
      byte[] clear = data.toString().getBytes(StandardCharsets.UTF_8);

      byte[] encrypted;
      try {
         encrypted = Crypt32Util.cryptProtectData(clear);
      } finally {
         Arrays.fill(clear, (byte)0);
      }

      Files.createDirectories(ROOT);
      java.nio.file.Path temp = Files.createTempFile(ROOT, "login-", ".tmp");

      try {
         Files.write(temp, encrypted);

         try {
            Files.move(temp, file(account.uuid.toString()), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (AtomicMoveNotSupportedException atomicMoveNotSupportedException) {
            Files.move(temp, file(account.uuid.toString()), StandardCopyOption.REPLACE_EXISTING);
         }
      } finally {
         Files.deleteIfExists(temp);
         Arrays.fill(encrypted, (byte)0);
      }
   }

   public static Saved load(String identity) throws Exception {
      if (!Platform.isWindows()) {
         throw new AuthException(ClientText.label("Сохранённый вход доступен только владельцу профиля Windows."));
      }

      java.nio.file.Path path = file(identity);
      if (Files.size(path) > 65536L) {
         throw new AuthException(ClientText.label("Файл входа повреждён. Войди заново."));
      }

      byte[] clear = Crypt32Util.cryptUnprotectData(Files.readAllBytes(path));

      try {
         JsonObject data = JsonParser.parseString(new String(clear, StandardCharsets.UTF_8)).getAsJsonObject();
         return new Saved(data.get("clientId").getAsString(), data.get("refreshToken").getAsString(), UUID.fromString(data.get("uuid").getAsString()));
      } finally {
         Arrays.fill(clear, (byte)0);
      }
   }

   public static void forget(String identity) throws Exception {
      Files.deleteIfExists(file(identity));
   }
}
