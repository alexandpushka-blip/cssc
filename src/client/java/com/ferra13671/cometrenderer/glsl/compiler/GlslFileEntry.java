package com.ferra13671.cometrenderer.glsl.compiler;

import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import lombok.Generated;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.8.2")
public class GlslFileEntry {
   private final Registry registry;

   public GlslFileEntry(@NonNull String name, GlslContent content, @NonNull String type, @NonNull Registry registry) {
      if (name == null) {
         throw new NullPointerException("name is marked non-null but is null");
      }

      if (type == null) {
         throw new NullPointerException("type is marked non-null but is null");
      }

      if (registry == null) {
         throw new NullPointerException("registry is marked non-null but is null");
      }

      this.registry = registry;
      registry.computeIfAbsent(CometTags.NAME, name, true);
      registry.computeIfAbsent(CometTags.CONTENT, content, false);
      registry.computeIfAbsent(CometTags.TYPE, type, true);
   }

   public GlslFileEntry(GlslFileEntry instance) {
      this.registry = new Registry(instance.getRegistry());
      this.registry.set(CometTags.CONTENT, new GlslContent(instance.getContent()));
   }

   public String getName() {
      return this.registry.get(CometTags.NAME).orElseThrow();
   }

   public GlslContent getContent() {
      return this.registry.get(CometTags.CONTENT).orElseThrow();
   }

   public String getType() {
      return this.registry.get(CometTags.TYPE).orElseThrow();
   }

   @Generated
   public Registry getRegistry() {
      return this.registry;
   }
}
