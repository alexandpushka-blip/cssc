package tech.templar.util.world;
import tech.templar.world.Path;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public enum PreviousStyle {
   LIQUID("Жидкость"),
   AURORA("Аврора"),
   CONTOURS("Линии рельефа"),
   WAVES("Неоновые волны"),
   PEARL("Перламутр");

   public final String title;

   PreviousStyle(String title) {
      this.title = title;
   }

   public String title() {
      return this.title;
   }

   public PreviousStyle next() {
      PreviousStyle[] styles = values();
      return styles[(this.ordinal() + 1) % styles.length];
   }

   public static PreviousStyle loadSelection(java.nio.file.Path file) {
      if (!Files.exists(file)) {
         return LIQUID;
      }

      try {
         return valueOf(Files.readString(file).strip());
      } catch (IOException | IllegalArgumentException failure) {
         System.err.println("[MainMenu] Cannot read background selection: " + failure.getMessage());
         return LIQUID;
      }
   }

   public void saveSelection(java.nio.file.Path file) throws IOException {
      java.nio.file.Path target = file.toAbsolutePath();
      Files.createDirectories(target.getParent());
      java.nio.file.Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
      Files.writeString(temporary, this.name());

      try {
         Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException atomicMoveNotSupportedException) {
         Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
      }
   }
}
