package tech.templar.render;
import tech.templar.util.io.BinaryBuffer;

import java.util.Objects;

public record Image(String name, String mimeType, BinaryBuffer data) {

   public Image {
      name = Objects.requireNonNull(name, "name");
      mimeType = Objects.requireNonNull(mimeType, "mimeType");
      Objects.requireNonNull(data, "data");
   }
}
