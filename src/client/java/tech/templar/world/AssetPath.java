package tech.templar.world;
import tech.templar.render.Model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.Objects;

public record AssetPath(String value) implements Comparable<AssetPath> {

   public AssetPath {
      value = Objects.requireNonNull(value, "value").toLowerCase(Locale.ROOT);
      if (!value.matches("[0-9a-f]{64}")) {
         throw new IllegalArgumentException("Model ID must be a SHA-256 hex digest");
      }
   }

   public static AssetPath fromContent(byte[] content) {
      Objects.requireNonNull(content, "content");

      try {
         byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
         StringBuilder hex = new StringBuilder(digest.length * 2);

         for (byte value : digest) {
            hex.append(String.format(Locale.ROOT, "%02x", value & 255));
         }

         return new AssetPath(hex.toString());
      } catch (NoSuchAlgorithmException impossible) {
         throw new IllegalStateException("SHA-256 is unavailable", impossible);
      }
   }

   public static AssetPath fromFile(java.nio.file.Path path) throws IOException {
      try (InputStream input = Files.newInputStream(path)) {
         MessageDigest digest = MessageDigest.getInstance("SHA-256");
         byte[] buffer = new byte[65536];

         int read;
         while ((read = input.read(buffer)) >= 0) {
            if (read > 0) {
               digest.update(buffer, 0, read);
            }
         }

         StringBuilder hex = new StringBuilder(64);

         for (byte value : digest.digest()) {
            hex.append(String.format(Locale.ROOT, "%02x", value & 255));
         }

         return new AssetPath(hex.toString());
      } catch (NoSuchAlgorithmException impossible) {
         throw new IllegalStateException("SHA-256 is unavailable", impossible);
      }
   }

   public int compareTo(AssetPath other) {
      return this.value.compareTo(other.value);
   }
}
