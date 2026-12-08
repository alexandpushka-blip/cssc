package tech.templar.render.particle;
import tech.templar.base.setting.Glow;
import tech.templar.render.Bloom;
import tech.templar.util.world.Style;
import tech.templar.world.Path;

import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.Identifier;

public final class Particle {
   public static final Identifier[] BASE_STYLES = new Identifier[]{
      tex("star"),
      tex("heart"),
      tex("snowflake"),
      tex("firefly"),
      tex("glow"),
      tex("bloom"),
      tex("cross"),
      tex("rhombus"),
      tex("dollar"),
      tex("genshin"),
      tex("ghost-glow"),
      tex("ghost-triangle")
   };
   public static final String[] BASE_STYLE_NAMES = new String[]{
      "Star", "Heart", "Snowflake", "Firefly", "Glow", "Bloom", "Cross", "Rhombus", "Dollar", "Genshin", "GhostGlow", "GhostTriangle"
   };
   public static Identifier[] STYLES = (Identifier[])BASE_STYLES.clone();
   public static String[] STYLE_NAMES = (String[])BASE_STYLE_NAMES.clone();
   public static final List<Style> CUSTOM = new ArrayList<>();
   public static final Set<Identifier> REGISTERED = new HashSet<>();
   public static final List<Style> PENDING = new ArrayList<>();
   public static WatchService watchService;
   public static long watcherDirtyAt;
   public static final ArrayDeque<Particle> POOL = new ArrayDeque<>(256);
   public static final Long2ByteOpenHashMap COLLISION_CACHE = new Long2ByteOpenHashMap();
   public static final int MAX_COLLISION_CACHE = 4096;
   public static ClientLevel collisionLevel;
   public static long collisionTick = Long.MIN_VALUE;
   public static final MutableBlockPos COLLISION_POS = new MutableBlockPos();
   public double x;
   public double y;
   public double z;
   public double prevX;
   public double prevY;
   public double prevZ;
   public double vx;
   public double vy;
   public double vz;
   public double targetVx;
   public double targetVy;
   public double targetVz;
   public int color;
   public float size;
   public float spin;
   public float spinSpeed;
   public float seedPhase;
   public int age;
   public int maxAge;
   public int cooldown;
   public int style;
   public float baseSize;
   public int baseColor;

   public static Identifier tex(String name) {
      return Identifier.fromNamespaceAndPath("crm", "textures/particle/" + name + ".png");
   }

   public static List<Style> customStyles() {
      return List.copyOf(CUSTOM);
   }

   public static java.nio.file.Path customDir() {
      return FabricLoader.getInstance().getGameDir().resolve("templar").resolve("particles");
   }

   public static void discoverCustomStyles() {
      reloadCustomStyles();
      initWatcher();
   }

   public static void initWatcher() {
      if (watchService == null) {
         try {
            java.nio.file.Path dir = customDir();
            watchService = dir.getFileSystem().newWatchService();
            dir.register(watchService, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_DELETE, StandardWatchEventKinds.ENTRY_MODIFY);
         } catch (Exception e) {
            System.err.println("[Templar] Particle folder watcher failed: " + e);
         }
      }
   }

   public static boolean pollWatcher() {
      if (watchService == null) {
         return false;
      }

      WatchKey key;
      while ((key = watchService.poll()) != null) {
         for (WatchEvent<?> event : key.pollEvents()) {
            Object ctx = event.context();
            if (ctx != null && ctx.toString().toLowerCase().endsWith(".png")) {
               watcherDirtyAt = System.currentTimeMillis();
            }
         }

         key.reset();
      }

      if (watcherDirtyAt != 0L && System.currentTimeMillis() - watcherDirtyAt > 400L) {
         watcherDirtyAt = 0L;
         reloadCustomStyles();
         uploadPendingStyles();
         return true;
      } else {
         return false;
      }
   }

   public static synchronized void reloadCustomStyles() {
      CUSTOM.clear();
      PENDING.clear();

      try {
         java.nio.file.Path dir = customDir();
         Files.createDirectories(dir);
         Set<String> usedSafe = new HashSet<>();

         try (Stream<java.nio.file.Path> files = Files.list(dir)) {
            for (java.nio.file.Path file : files.sorted().toList()) {
               String raw = file.getFileName().toString();
               if (raw.toLowerCase().endsWith(".png")) {
                  String name = raw.substring(0, raw.length() - 4);
                  String safe = name.toLowerCase().replaceAll("[^a-z0-9_\\-]", "_");

                  while (!usedSafe.add(safe)) {
                     safe = safe + "_";
                  }

                  Identifier id = Identifier.fromNamespaceAndPath("templar", "particles/custom/" + safe);
                  Style style = new Style(name, id, file);
                  CUSTOM.add(style);
                  if (!REGISTERED.contains(id)) {
                     PENDING.add(style);
                  }
               }
            }
         }
      } catch (Exception e) {
         System.err.println("[Templar] Custom particle scan failed: " + e);
      }

      Identifier[] ids = new Identifier[BASE_STYLES.length + CUSTOM.size()];
      String[] names = new String[BASE_STYLE_NAMES.length + CUSTOM.size()];
      System.arraycopy(BASE_STYLES, 0, ids, 0, BASE_STYLES.length);
      System.arraycopy(BASE_STYLE_NAMES, 0, names, 0, BASE_STYLE_NAMES.length);

      for (int i = 0; i < CUSTOM.size(); i++) {
         ids[BASE_STYLES.length + i] = CUSTOM.get(i).id();
         names[BASE_STYLE_NAMES.length + i] = CUSTOM.get(i).name();
      }

      STYLES = ids;
      STYLE_NAMES = names;
      System.out.println("[Templar] Custom particle styles: " + CUSTOM.size());
   }

   public static void uploadPendingStyles() {
      if (!PENDING.isEmpty()) {
         for (Style style : List.copyOf(PENDING)) {
            try (InputStream in = Files.newInputStream(style.file())) {
               NativeImage image = NativeImage.read(in);
               Minecraft.getInstance()
                  .getTextureManager()
                  .register(style.id(), new DynamicTexture(() -> "templar custom particle " + style.id().getPath(), image));
               REGISTERED.add(style.id());
            } catch (Exception e) {
               System.err.println("[Templar] Failed to load custom particle " + style.file().getFileName() + ": " + e);
            }
         }

         PENDING.clear();
      }
   }

   public static int importCustomFiles(List<java.nio.file.Path> paths) {
      int imported = 0;

      try {
         java.nio.file.Path dir = customDir();
         Files.createDirectories(dir);

         for (java.nio.file.Path src : paths) {
            if (src != null && Files.isRegularFile(src)) {
               String raw = src.getFileName().toString();
               if (raw.toLowerCase().endsWith(".png")) {
                  String base = raw.substring(0, raw.length() - 4);
                  java.nio.file.Path dest = dir.resolve(base + ".png");
                  int n = 2;

                  while (Files.exists(dest)) {
                     dest = dir.resolve(base + "_" + n++ + ".png");
                  }

                  Files.copy(src, dest);
                  imported++;
               }
            }
         }
      } catch (Exception e) {
         System.err.println("[Templar] Custom particle import failed: " + e);
      }

      if (imported > 0) {
         reloadCustomStyles();
      }

      return imported;
   }

   public static void deleteCustomStyle(Style style) {
      try {
         Files.deleteIfExists(style.file());
      } catch (Exception e) {
         System.err.println("[Templar] Custom particle delete failed: " + e);
      }

      try {
         Minecraft.getInstance().getTextureManager().release(style.id());
      } catch (Throwable throwable) {
      }

      REGISTERED.remove(style.id());
      reloadCustomStyles();
   }

   public static int styleIndexOf(String name) {
      for (int i = 0; i < STYLE_NAMES.length; i++) {
         if (STYLE_NAMES[i].equalsIgnoreCase(name)) {
            return i;
         }
      }

      return 0;
   }

   public static Particle obtain() {
      Particle particle = POOL.poll();
      return particle != null ? particle : new Particle();
   }

   public static void recycle(Particle particle) {
      if (POOL.size() < 512) {
         POOL.offer(particle);
      }
   }

   public static void trimPool(int capacity) {
      while (POOL.size() > capacity) {
         POOL.poll();
      }
   }

   public static void clearCollisionCache() {
      COLLISION_CACHE.clear();
      collisionLevel = null;
      collisionTick = Long.MIN_VALUE;
   }

   public Particle init(double x, double y, double z, double vx, double vy, double vz, int color, float size, float lifeSeconds, int style) {
      this.x = this.prevX = x;
      this.y = this.prevY = y;
      this.z = this.prevZ = z;
      this.vx = this.targetVx = vx;
      this.vy = this.targetVy = vy;
      this.vz = this.targetVz = vz;
      this.color = color | 0xFF000000;
      this.size = size;
      this.baseSize = size;
      this.baseColor = this.color;
      this.maxAge = Math.max(4, Math.round(lifeSeconds * 20.0F));
      this.age = 0;
      this.style = style;
      ThreadLocalRandom random = ThreadLocalRandom.current();
      this.spin = random.nextFloat() * 360.0F;
      this.spinSpeed = (random.nextFloat() - 0.5F) * 5.0F;
      this.seedPhase = random.nextFloat() * (float) (Math.PI * 2);
      this.cooldown = random.nextInt(34, 86);
      return this;
   }

   public double lerpX(float partialTicks) {
      return this.prevX + (this.x - this.prevX) * partialTicks;
   }

   public double lerpY(float partialTicks) {
      return this.prevY + (this.y - this.prevY) * partialTicks;
   }

   public double lerpZ(float partialTicks) {
      return this.prevZ + (this.z - this.prevZ) * partialTicks;
   }

   public boolean dead() {
      return this.age >= this.maxAge;
   }

   public void tickEvent(float gravity, float drag) {
      this.prevX = this.x;
      this.prevY = this.y;
      this.prevZ = this.z;
      double nx = this.x + this.vx;
      double ny = this.y + this.vy;
      double nz = this.z + this.vz;
      boolean moving = this.vx * this.vx + this.vy * this.vy + this.vz * this.vz > 1.0E-6;
      if (moving && Minecraft.getInstance().level != null) {
         if (isBlocked(nx, this.y, this.z)) {
            this.vx *= -0.4;
         } else {
            this.x = nx;
         }

         if (isBlocked(this.x, ny, this.z)) {
            this.vy *= -0.36;
         } else {
            this.y = ny;
         }

         if (isBlocked(this.x, this.y, nz)) {
            this.vz *= -0.4;
         } else {
            this.z = nz;
         }
      } else {
         this.x = nx;
         this.y = ny;
         this.z = nz;
      }

      this.vx *= drag;
      this.vy = (this.vy - gravity) * drag;
      this.vz *= drag;
      this.spin = this.spin + this.spinSpeed;
      this.age++;
   }

   public void tickAmbient(double centerX, double centerY, double centerZ) {
      this.prevX = this.x;
      this.prevY = this.y;
      this.prevZ = this.z;
      ThreadLocalRandom random = ThreadLocalRandom.current();
      if (--this.cooldown <= 0) {
         this.cooldown = random.nextInt(38, 92);
         double angle = random.nextDouble() * Math.PI * 2.0;
         double pitch = random.nextDouble(-0.3, 0.2);
         double speed = random.nextDouble(0.009, 0.022);
         this.targetVx = -Math.sin(angle) * Math.cos(pitch) * speed;
         this.targetVy = Math.sin(pitch) * speed * 0.52;
         this.targetVz = Math.cos(angle) * Math.cos(pitch) * speed;
      }

      double dx = centerX - this.x;
      double dy = centerY + 7.5 - this.y;
      double dz = centerZ - this.z;
      double distSq = dx * dx + dy * dy + dz * dz;
      if (distSq > 64.0) {
         double dist = Math.sqrt(distSq);
         this.targetVx += dx / dist * 0.0055;
         this.targetVy += dy / dist * 0.0055;
         this.targetVz += dz / dist * 0.0055;
      }

      double minY = centerY + 2.0;
      double maxY = centerY + 15.0;
      if (this.y < minY) {
         this.targetVy += 0.01;
      } else if (this.y > maxY) {
         this.targetVy -= 0.008;
      }

      this.vx = this.vx + (this.targetVx - this.vx) * 0.032;
      this.vy = this.vy + (this.targetVy - this.vy) * 0.032;
      this.vz = this.vz + (this.targetVz - this.vz) * 0.032;
      this.vx = this.vx + (random.nextDouble() - 0.5) * 0.00155;
      this.vy = this.vy + (-3.5E-4 + (random.nextDouble() - 0.5) * 2.8E-4);
      this.vz = this.vz + (random.nextDouble() - 0.5) * 0.00155;
      this.vx = Math.clamp(this.vx, -0.062, 0.062);
      this.vy = Math.clamp(this.vy, -0.02, 0.03);
      this.vz = Math.clamp(this.vz, -0.062, 0.062);
      this.x = this.x + this.vx;
      this.y = this.y + this.vy;
      this.z = this.z + this.vz;
      this.vx *= 0.992;
      this.vy *= 0.992;
      this.vz *= 0.992;
      if (this.y < minY) {
         this.vy = Math.max(this.vy, 0.006);
      }

      this.spin = this.spin + this.spinSpeed * 0.5F;
      this.age++;
   }

   public static boolean isBlocked(double x, double y, double z) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         return false;
      }

      COLLISION_POS.set(x, y, z);
      long tick = level.getGameTime();
      if (level != collisionLevel || tick != collisionTick) {
         COLLISION_CACHE.clear();
         collisionLevel = level;
         collisionTick = tick;
      }

      long key = COLLISION_POS.asLong();
      byte cached = COLLISION_CACHE.get(key);
      if (cached != -1) {
         return cached != 0;
      }

      boolean blocked = level.getBlockState(COLLISION_POS).isCollisionShapeFullBlock(level, COLLISION_POS);
      if (COLLISION_CACHE.size() < 4096) {
         COLLISION_CACHE.put(key, (byte)(blocked ? 1 : 0));
      }

      return blocked;
   }

   public float renderAlpha(float partialTicks) {
      float ageF = this.age + partialTicks;
      float fadeIn = Math.clamp(ageF / 5.0F, 0.0F, 1.0F);
      float fadeOut = Math.clamp((this.maxAge - ageF) / 8.0F, 0.0F, 1.0F);
      return fadeIn * fadeOut;
   }

   public int mixedColor(float partialTicks, float alpha) {
      float ageF = this.age + partialTicks;
      int a = (int)(255.0F * alpha);
      int r = this.color >>> 16 & 0xFF;
      int g = this.color >>> 8 & 0xFF;
      int b = this.color & 0xFF;
      float whiteMix = Math.max(0.0F, 1.0F - Math.min(1.0F, ageF / 20.0F));
      if (whiteMix > 0.01F) {
         r = (int)(r + (255 - r) * whiteMix);
         g = (int)(g + (255 - g) * whiteMix);
         b = (int)(b + (255 - b) * whiteMix);
      }

      return a << 24 | r << 16 | g << 8 | b;
   }

   static {
      COLLISION_CACHE.defaultReturnValue((byte)-1);
   }
}
