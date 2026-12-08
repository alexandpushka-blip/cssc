package tech.templar.util.cache;
import tech.templar.world.AssetPath;
import tech.templar.world.Path;

public record Duplicate(AssetPath id, String name, java.nio.file.Path path, long sizeBytes) {

   public Duplicate {
      path = path.toAbsolutePath().normalize();
   }
}
