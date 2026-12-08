package com.ferra13671.gltextureutils;

import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "1.5")
public enum TextureWrapping {
   DEFAULT(33071),
   REPEAT(10497),
   MIRROR_REPEAT(33648);

   public final int id;

   @Generated
   TextureWrapping(int id) {
      this.id = id;
   }
}
