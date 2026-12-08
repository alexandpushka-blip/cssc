package com.ferra13671.cometrenderer.plugins.bettercompiler;

import java.util.HashMap;
import java.util.Optional;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "2.5")
public class BetterCompilerProgramInfo {
   private final HashMap<String, String> definedConstants = new HashMap<>();
   private final HashMap<String, String> definedMethods = new HashMap<>();

   public void defineConstant(@NonNull String name, @NonNull String value) {
      if (name == null) {
         throw new NullPointerException("name is marked non-null but is null");
      }

      if (value == null) {
         throw new NullPointerException("value is marked non-null but is null");
      }

      this.definedConstants.put(name, value);
   }

   public Optional<String> getConstant(@NonNull String name) {
      if (name == null) {
         throw new NullPointerException("name is marked non-null but is null");
      } else {
         return Optional.ofNullable(this.definedConstants.get(name));
      }
   }

   public String getConstantOrDefault(@NonNull String name, @NonNull String defaultValue) {
      if (name == null) {
         throw new NullPointerException("name is marked non-null but is null");
      } else if (defaultValue == null) {
         throw new NullPointerException("defaultValue is marked non-null but is null");
      } else {
         return this.getConstant(name).orElse(defaultValue);
      }
   }

   public void defineMethod(@NonNull String name, @NonNull String content) {
      if (name == null) {
         throw new NullPointerException("name is marked non-null but is null");
      }

      if (content == null) {
         throw new NullPointerException("content is marked non-null but is null");
      }

      this.definedMethods.put(name, content);
   }

   public Optional<String> getMethodContent(@NonNull String name) {
      if (name == null) {
         throw new NullPointerException("name is marked non-null but is null");
      } else {
         return Optional.ofNullable(this.definedMethods.get(name));
      }
   }

   public String getMethodContentOrDefault(@NonNull String name, @NonNull String defaultContent) {
      if (name == null) {
         throw new NullPointerException("name is marked non-null but is null");
      } else if (defaultContent == null) {
         throw new NullPointerException("defaultContent is marked non-null but is null");
      } else {
         return this.getConstant(name).orElse(defaultContent);
      }
   }
}
