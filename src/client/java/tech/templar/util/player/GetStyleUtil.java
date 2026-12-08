package tech.templar.util.player;
import tech.templar.world.Path;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GetStyleUtil {
   public static final Logger LOG = LoggerFactory.getLogger("TemplarCosmetics");
   public static Selected selected;

   public static Selected getStyle() {
      if (selected == null) {
         selected = Selected.WHITE;
         java.nio.file.Path file = file();
         if (Files.isRegularFile(file)) {
            try {
               String value = JsonParser.parseString(Files.readString(file)).getAsJsonObject().get("cape").getAsString();

               for (Selected style : Selected.values()) {
                  if (style.id.equals(value)) {
                     selected = style;
                  }
               }
            } catch (IOException | RuntimeException exception) {
               LOG.warn("Cannot read cape selection; using White", exception);
            }
         }
      }

      return selected;
   }

   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static void setStyle(Selected style) {
      if (getStyle() != style) {
         selected = Objects.requireNonNull(style);
         java.nio.file.Path file = file();
         java.nio.file.Path staged = file.resolveSibling(file.getFileName() + ".new");
         boolean flag = false /* VF: Semaphore variable */;

         label79: {
            try {
               flag = true;
               Files.createDirectories(file.getParent());
               JsonObject exception = new JsonObject();
               exception.addProperty("cape", style.id);
               Files.writeString(staged, exception.toString(), StandardCharsets.UTF_8);

               try {
                  Files.move(staged, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                  flag = false;
               } catch (AtomicMoveNotSupportedException atomicMoveNotSupportedException) {
                  Files.move(staged, file, StandardCopyOption.REPLACE_EXISTING);
                  flag = false;
               }
               break label79;
            } catch (IOException exception) {
               LOG.error("Cannot persist cape selection", exception);
               flag = false;
            } finally {
               if (flag) {
                  try {
                     Files.deleteIfExists(staged);
                  } catch (IOException iOException) {
                  }
               }
            }

            try {
               Files.deleteIfExists(staged);
            } catch (IOException localIOException) {
            }

            return;
         }

         try {
            Files.deleteIfExists(staged);
         } catch (IOException iOException2) {
         }
      }
   }

   public static java.nio.file.Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("templar/cosmetics.json");
   }
}
