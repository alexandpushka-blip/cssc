package com.ferra13671.gltextureutils;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.function.Function;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.0")
public enum PathMode {
   INSIDE_JAR(path -> PathMode.class.getClassLoader().getResourceAsStream(path)),
   OUTSIDE_JAR(path -> {
      try {
         return Files.newInputStream(Paths.get(path));
      } catch (Exception e) {
         throw new RuntimeException(e);
      }
   });

   public final Function<String, InputStream> streamCreateFunction;

   @Generated
   PathMode(Function<String, InputStream> streamCreateFunction) {
      this.streamCreateFunction = streamCreateFunction;
   }
}
