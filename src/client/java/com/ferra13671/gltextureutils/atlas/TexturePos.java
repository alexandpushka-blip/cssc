package com.ferra13671.gltextureutils.atlas;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.7.4")
public record TexturePos(int x1, int y1, int x2, int y2) {
   public TextureBorder normalize(int width, int height) {
      return new TextureBorder((float)this.x1 / width, (float)this.y1 / height, (float)this.x2 / width, (float)this.y2 / height);
   }
}
