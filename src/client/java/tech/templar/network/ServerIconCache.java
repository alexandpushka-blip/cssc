package tech.templar.network;
import tech.templar.render.TextureIdResolver;
import tech.templar.util.ui.Entry;
import tech.templar.util.render.Iterator;
import tech.templar.util.net.Loading;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.ByteBuffer;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.EventLoopGroupHolder;

public final class ServerIconCache {
   public static final int MAX_ENTRIES = 16;
   public static final Map<String, Loading> CACHE = new LinkedHashMap<>(16, 0.75F, true);
   public static final ServerStatusPinger PINGER = new ServerStatusPinger();
   public static final EventLoopGroupHolder LOOPS = EventLoopGroupHolder.remote(false);

   public static int get(String address) {
      if (address != null && !address.isBlank() && address.length() <= 255) {
         String key = address.toLowerCase(Locale.ROOT);

         String bundled = switch (key) {
            case "mc.lonygrief.me" -> "lonygrief";
            case "mc.reallyworld.me", "mc.reallyworld.ru" -> "reallyworld";
            default -> null;
         };
         if (bundled != null) {
            Identifier id = Identifier.fromNamespaceAndPath("templar", "textures/server-icons/" + bundled + ".png");
            return TextureIdResolver.id(Minecraft.getInstance().getTextureManager().getTexture(id));
         }

         Loading entry = CACHE.get(key);
         if (entry == null) {
            if (CACHE.size() >= 16) {
               java.util.Iterator<java.util.Map.Entry<String, Loading>> oldest = CACHE.entrySet().iterator();
               Loading removed = oldest.next().getValue();
               oldest.remove();
               removed.release();
            }

            entry = new Loading(address);
            CACHE.put(key, entry);
            Loading loading = entry;
            CompletableFuture.runAsync(() -> {
               try {
                  PINGER.pingServer(loading.server, () -> receive(key, loading), () -> {}, LOOPS);
               } catch (Exception exception) {
               }
            });
         }

         return entry.texture == null ? -1 : TextureIdResolver.id(entry.texture);
      } else {
         return -1;
      }
   }

   public static void receive(String key, Loading entry) {
      byte[] bytes = entry.server.getIconBytes();
      if (bytes != null && bytes.length <= 65536) {
         CompletableFuture.<NativeImage>supplyAsync(
               () -> {
                  try {
                     return bytes.length >= 24
                           && bytes[0] == -119
                           && bytes[1] == 80
                           && bytes[2] == 78
                           && bytes[3] == 71
                           && ByteBuffer.wrap(bytes, 16, 8).getInt() == 64
                           && ByteBuffer.wrap(bytes, 20, 4).getInt() == 64
                        ? NativeImage.read(bytes)
                        : null;
                  } catch (Exception exception) {
                     return null;
                  }
               }
            )
            .thenAccept(image -> {
               if (image != null) {
                  Minecraft.getInstance().execute(() -> {
                     if (CACHE.get(key) != entry) {
                        image.close();
                     } else {
                        entry.release();
                        entry.texture = new DynamicTexture(() -> "Templar server icon", image);
                        entry.id = Identifier.fromNamespaceAndPath("templar", "server-icons/" + Integer.toUnsignedString(key.hashCode(), 16));
                        Minecraft.getInstance().getTextureManager().register(entry.id, entry.texture);
                     }
                  });
               }
            });
      }
   }

   public static void tick() {
      PINGER.tick();
   }

   public static void close() {
      PINGER.removeAll();
      CACHE.values().forEach(Loading::release);
      CACHE.clear();
   }
}
