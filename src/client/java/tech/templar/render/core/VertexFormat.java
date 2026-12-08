package tech.templar.render.core;
import tech.templar.render.FontGenerationUtil;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class VertexFormat {
   public final List<String[]> attributes;
   public final IdentityHashMap<Object, com.mojang.blaze3d.vertex.VertexFormat> byIdentity = new IdentityHashMap<>();
   public final Map<String, com.mojang.blaze3d.vertex.VertexFormat> byLayout = new HashMap<>();

   public VertexFormat(List<String[]> attributes) {
      this.attributes = attributes;
   }

   public void remember(Object source, com.mojang.blaze3d.vertex.VertexFormat result) {
      if (FontGenerationUtil.ENABLED) {
         if (this.byIdentity.size() >= 64) {
            this.byIdentity.clear();
         }

         this.byIdentity.put(source, result);
      }
   }
}
