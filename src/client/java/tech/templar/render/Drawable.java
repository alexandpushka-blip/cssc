package tech.templar.render;

import java.io.Closeable;

public interface Drawable extends Closeable {
   Drawable tryDraw();

   boolean isBuilt();

   Drawable build();

   @Override
   void close();
}
