package com.ferra13671.gltextureutils;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.3")
public interface GlTex {
   void delete();

   void bind();

   void unbind();

   TextureFiltering getFiltering();

   void setFiltering(TextureFiltering var1);

   TextureWrapping getWrapping();

   ColorMode getColorMode();

   void setWrapping(TextureWrapping var1);

   int getWidth();

   int getHeight();

   int getTexId();
}
