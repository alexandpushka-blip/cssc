package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.util.render.Painter;

import com.ferra13671.gltextureutils.atlas.TextureBorder;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.slf4j.LoggerFactory;

public final class BlockTextureCache {
   public static final TextureBorder FULL = new TextureBorder(0.0F, 0.0F, 1.0F, 1.0F);
   public static final Identifier SIDE = Identifier.withDefaultNamespace("textures/block/grass_block_side.png");
   public static final Identifier TOP = Identifier.withDefaultNamespace("textures/block/grass_block_top.png");
   public static final Set<String> attempted = new HashSet<>();
   public static final Map<String, Identifier> textures = new HashMap<>();

   public static void prepare(String configId) {
      String id = configId.replace('_', '-');
      if (attempted.add(id)) {
         if (id.equals("minecraft")) {
            Minecraft.getInstance().getTextureManager().getTexture(SIDE);
            Minecraft.getInstance().getTextureManager().getTexture(TOP);
         } else {
            FabricLoader.getInstance()
               .getModContainer(id)
               .ifPresent(mod -> mod.getMetadata().getIconPath(64).ifPresent(path -> mod.findPath(path).ifPresent(file -> {
                  try (InputStream input = Files.newInputStream(file)) {
                     NativeImage image = NativeImage.read(input);
                     Identifier texture = Identifier.fromNamespaceAndPath("templar", "settings/mod_icons/" + id);
                     DynamicTexture dynamic = null;

                     try {
                        dynamic = new DynamicTexture(texture::toString, image);
                        Minecraft.getInstance().getTextureManager().register(texture, dynamic);
                     } catch (RuntimeException | Error error) {
                        if (dynamic != null) {
                           dynamic.close();
                        } else {
                           image.close();
                        }

                        throw error;
                     }

                     int handle = TextureIdResolver.id(dynamic);
                     if (handle >= 0) {
                        TextureIdResolver.filtering(handle, 9729);
                     }

                     textures.put(id, texture);
                  } catch (Exception error) {
                     LoggerFactory.getLogger("TemplarSettings").warn("Cannot load settings tab icon for {}", id, error);
                  }
               })));
         }
      }
   }

   public static void draw(Painter painter, String id, float x, float y, float size) {
      if (id.equals("minecraft")) {
         minecraft(painter, x, y, size);
      } else {
         Identifier texture = textures.get(id.replace('_', '-'));
         if (texture == null) {
            IconRenderer.draw(painter, "\ue429", x + 1.5F, y + 1.5F, size - 3.0F, -6052940);
         } else {
            int handle = TextureIdResolver.id(Minecraft.getInstance().getTextureManager().getTexture(texture));
            if (handle >= 0) {
               painter.flush();

               try (Batch batch = new Batch()) {
                  batch.setTexture(handle)
                     .rectSizedColor(x * painter.scale(), y * painter.scale(), size * painter.scale(), size * painter.scale(), Color.ofRGBA(-1), FULL)
                     .build()
                     .tryDraw();
               }
            }
         }
      }
   }

   public static void minecraft(Painter painter, float x, float y, float size) {
      TextureManager manager = Minecraft.getInstance().getTextureManager();
      int side = TextureIdResolver.id(manager.getTexture(SIDE));
      int top = TextureIdResolver.id(manager.getTexture(TOP));
      if (side >= 0 && top >= 0) {
         painter.flush();
         float scale = painter.scale();
         float half = size / 2.0F;
         Matrix4f left = new Matrix4f().translation(x * scale, (y + size / 4.0F) * scale, 0.0F).m01(0.5F);
         Matrix4f right = new Matrix4f().translation((x + half) * scale, (y + size / 2.0F) * scale, 0.0F).m01(-0.5F);

         try (Batch batch = new Batch()) {
            batch.setTexture(side)
               .rectSizedColor(0.0F, 0.0F, half * scale, size / 2.0F * scale, Color.ofRGBA(-5723992), FULL, left)
               .rectSizedColor(0.0F, 0.0F, half * scale, size / 2.0F * scale, Color.ofRGBA(-2171170), FULL, right)
               .build()
               .tryDraw();
         }

         Matrix4f matrix = new Matrix4f().translation((x + half) * scale, y * scale, 0.0F).m00(0.5F).m01(0.25F).m10(-0.5F).m11(0.25F);

         try (Batch batch = new Batch()) {
            batch.setTexture(top).rectSizedColor(0.0F, 0.0F, size * scale, size * scale, Color.ofRGBA(-7684776), FULL, matrix).build().tryDraw();
         }
      }
   }
}
