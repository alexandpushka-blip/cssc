package com.ferra13671.gltextureutils;

import com.ferra13671.gltextureutils.loader.TextureLoader;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL, since = "1.7")
public enum Disposal {
   None((prevImage, imageData) -> {
      BufferedImage bufferedImage = new BufferedImage(prevImage.getWidth(), prevImage.getHeight(), prevImage.getType());
      Graphics2D graphics = bufferedImage.createGraphics();
      graphics.drawImage(prevImage, 0, 0, null);
      graphics.drawImage(imageData.getRight(), imageData.getLeft()[0], imageData.getLeft()[1], null);
      graphics.dispose();
      return bufferedImage;
   }, frames -> {}),
   ToBackground(
      (frames, imageData) -> imageData.getRight(),
      frames -> {
         GLGifFrame frame = frames.get(frames.size() - 1);
         frames.add(
            new GLGifFrame(
               TextureLoader.BUFFERED_IMAGE
                  .createTextureBuilder()
                  .name(frame.texture().getName() + "-extra")
                  .info(new BufferedImage(frame.texture().getWidth(), frame.texture().getHeight(), frame.image().getType()))
                  .filtering(frame.texture().filtering)
                  .wrapping(frame.texture().wrapping)
                  .build(),
               frame.image(),
               0
            )
         );
      }
   ),
   ToPrevious((frames, imageData) -> imageData.getRight(), frames -> {
      GLGifFrame prevFrame = frames.get(frames.size() - 2);
      frames.add(new GLGifFrame(prevFrame.texture(), prevFrame.image(), 0));
   });

   public final BiFunction<BufferedImage, Pair<int[], BufferedImage>, BufferedImage> disposalFunction;
   public final Consumer<List<GLGifFrame>> extraConsumer;

   @Generated
   Disposal(BiFunction<BufferedImage, Pair<int[], BufferedImage>, BufferedImage> disposalFunction, Consumer<List<GLGifFrame>> extraConsumer) {
      this.disposalFunction = disposalFunction;
      this.extraConsumer = extraConsumer;
   }
}
