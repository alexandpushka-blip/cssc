package tech.templar.render;
import tech.templar.auth.Profile;
import tech.templar.util.io.Asset;
import tech.templar.util.cache.Cache;
import tech.templar.util.system.Diagnostic;
import tech.templar.util.cache.Duplicate;
import tech.templar.util.ui.Entry;
import tech.templar.util.io.GlbReader;
import tech.templar.util.io.ImportResult;
import tech.templar.util.render.Iterator;
import tech.templar.util.render.Severity;
import tech.templar.world.AssetPath;
import tech.templar.world.Path;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

public final class ModelAssetCache implements AutoCloseable {
   public static final long MAX_FILE_BYTES = 536870912L;
   public final java.nio.file.Path root;
   public final java.nio.file.Path assets;
   public final java.nio.file.Path profiles;
   public final long cacheLimitBytes;
   public final ExecutorService workers;
   public final Gson gson = new Gson();
   public final LinkedHashMap<AssetPath, Asset> cache = new LinkedHashMap<>(16, 0.75F, true);
   public long cachedBytes;

   public ModelAssetCache(java.nio.file.Path root, long cacheLimitBytes) {
      if (cacheLimitBytes < 0L) {
         throw new IllegalArgumentException("Cache limit cannot be negative");
      }

      this.root = root.toAbsolutePath().normalize();
      this.assets = this.root.resolve("assets");
      this.profiles = this.root.resolve("profiles");
      this.cacheLimitBytes = cacheLimitBytes;
      this.workers = Executors.newFixedThreadPool(2, task -> {
         Thread thread = new Thread(task, "Templar-CustomModel-IO");
         thread.setDaemon(true);
         return thread;
      });
   }

   public java.nio.file.Path directory() {
      return this.root;
   }

   public List<Duplicate> scan() throws IOException {
      if (!Files.isDirectory(this.root)) {
         return List.of();
      }

      Map<AssetPath, Duplicate> unique = new LinkedHashMap<>();

      try (Stream<java.nio.file.Path> paths = Files.walk(this.root, 2)) {
         for (java.nio.file.Path path : paths.filter(x$0 -> Files.isRegularFile(x$0))
            .filter(ModelAssetCache::isGlb)
            .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
            .toList()) {
            long size = Files.size(path);
            if (size > 0L && size <= 536870912L) {
               AssetPath id = hash(path);
               unique.putIfAbsent(id, new Duplicate(id, displayName(path), path, size));
            }
         }
      }

      return List.copyOf(unique.values());
   }

   public CompletableFuture<List<Duplicate>> scanAsync() {
      return CompletableFuture.supplyAsync(() -> {
         try {
            return this.scan();
         } catch (IOException failure) {
            throw new CompletionException(failure);
         }
      }, this.workers);
   }

   public CompletableFuture<Asset> load(AssetPath id) {
      synchronized (this.cache) {
         Asset present = this.cache.get(id);
         if (present != null) {
            return CompletableFuture.completedFuture(present);
         }
      }

      return CompletableFuture.supplyAsync(() -> {
         try {
            Duplicate entry = this.find(id);
            if (entry == null) {
               throw new IOException("Model is no longer present: " + id.value());
            }

            Asset asset = GlbReader.read(entry.path());
            if (!asset.id().equals(id)) {
               throw new IOException("Model file changed after catalogue scan");
            }

            this.remember(asset);
            return asset;
         } catch (IOException failure) {
            throw new CompletionException(failure);
         }
      }, this.workers);
   }

   public ImportResult importBatch(List<java.nio.file.Path> sources) throws IOException {
      Files.createDirectories(this.assets);
      List<Duplicate> imported = new ArrayList<>();
      List<Diagnostic> diagnostics = new ArrayList<>();

      for (java.nio.file.Path source : List.copyOf(sources)) {
         try {
            if (Files.isRegularFile(source) && isGlb(source)) {
               long size = Files.size(source);
               if (size > 0L && size <= 536870912L) {
                  AssetPath id = hash(source);
                  Duplicate duplicate = this.find(id);
                  if (duplicate != null) {
                     imported.add(duplicate);
                     diagnostics.add(new Diagnostic(Severity.INFO, "duplicate", "Already in the library: " + duplicate.name(), source));
                     continue;
                  }

                  java.nio.file.Path destination = this.assets.resolve(id.value() + ".glb");
                  java.nio.file.Path temporary = Files.createTempFile(this.assets, ".import-", ".tmp");

                  try {
                     Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING);
                     if (Files.size(temporary) != size || !hash(temporary).equals(id)) {
                        throw new IOException("File changed during import");
                     }

                     GlbReader.read(temporary);
                     moveAtomic(temporary, destination);
                  } finally {
                     Files.deleteIfExists(temporary);
                  }

                  Duplicate entry = new Duplicate(id, displayName(source), destination, size);
                  imported.add(entry);
                  this.saveProfile(id, Profile.defaults(entry.name()));
                  continue;
               }

               throw new IOException("File must be between 1 byte and 512 MiB");
            }

            throw new IOException("Choose a .glb file");
         } catch (IOException | RuntimeException failure) {
            diagnostics.add(
               new Diagnostic(Severity.ERROR, "import_failed", failure.getMessage() == null ? failure.getClass().getSimpleName() : failure.getMessage(), source)
            );
         }
      }

      return new ImportResult(imported, diagnostics);
   }

   public Profile profile(Duplicate entry) throws IOException {
      java.nio.file.Path file = this.profilePath(entry.id());
      if (!Files.isRegularFile(file)) {
         return Profile.defaults(entry.name());
      }

      try {
         Profile profile = (Profile)this.gson.fromJson(Files.readString(file), Profile.class);
         if (profile == null) {
            throw new IOException("Empty model profile");
         }

         this.validateProfile(profile, entry);
         return profile;
      } catch (JsonParseException | IllegalArgumentException failure) {
         throw new IOException("Invalid profile for " + entry.name() + ": " + failure.getMessage(), failure);
      }
   }

   public void saveProfile(AssetPath id, Profile profile) throws IOException {
      Duplicate entry = this.find(id);
      if (entry == null) {
         throw new IOException("Model is not in this library: " + id.value());
      }

      this.validateProfile(profile, entry);
      Files.createDirectories(this.profiles);
      java.nio.file.Path destination = this.profilePath(id);
      java.nio.file.Path temporary = Files.createTempFile(this.profiles, ".profile-", ".tmp");

      try {
         Files.writeString(temporary, this.gson.toJson(profile));
         moveAtomic(temporary, destination);
      } finally {
         Files.deleteIfExists(temporary);
      }
   }

   public synchronized void clearCache() {
      synchronized (this.cache) {
         this.cache.clear();
         this.cachedBytes = 0L;
      }
   }

   public void remember(Asset asset) {
      synchronized (this.cache) {
         Asset prior = this.cache.put(asset.id(), asset);
         if (prior != null) {
            this.cachedBytes = this.cachedBytes - prior.memoryBytes();
         }

         this.cachedBytes = this.cachedBytes + asset.memoryBytes();
         java.util.Iterator<java.util.Map.Entry<AssetPath, Asset>> iterator = this.cache.entrySet().iterator();

         while (this.cachedBytes > this.cacheLimitBytes && iterator.hasNext()) {
            Asset evicted = iterator.next().getValue();
            iterator.remove();
            this.cachedBytes = this.cachedBytes - evicted.memoryBytes();
         }
      }
   }

   public Duplicate find(AssetPath id) throws IOException {
      for (Duplicate entry : this.scan()) {
         if (entry.id().equals(id)) {
            return entry;
         }
      }

      return null;
   }

   public void validateProfile(Profile profile, Duplicate entry) throws IOException {
      Asset asset = GlbReader.read(entry.path());

      for (int node : profile.bones().values()) {
         if (node >= asset.nodes().size()) {
            throw new IOException("Profile bone mapping is outside the model node list");
         }
      }

      for (int node : profile.sockets().values()) {
         if (node >= asset.nodes().size()) {
            throw new IOException("Profile socket mapping is outside the model node list");
         }
      }

      for (String clip : profile.clips().values()) {
         if (asset.animations().stream().noneMatch(a -> a.name().equals(clip))) {
            throw new IOException("Profile references missing animation clip: " + clip);
         }
      }
   }

   public java.nio.file.Path profilePath(AssetPath id) {
      return this.profiles.resolve(id.value() + ".json");
   }

   public static AssetPath hash(java.nio.file.Path path) throws IOException {
      try {
         MessageDigest digest = MessageDigest.getInstance("SHA-256");

         try (InputStream input = Files.newInputStream(path)) {
            byte[] buffer = new byte[65536];

            int read;
            while ((read = input.read(buffer)) >= 0) {
               if (read > 0) {
                  digest.update(buffer, 0, read);
               }
            }
         }

         StringBuilder hex = new StringBuilder(64);

         for (byte value : digest.digest()) {
            hex.append(String.format(Locale.ROOT, "%02x", value & 255));
         }

         return new AssetPath(hex.toString());
      } catch (NoSuchAlgorithmException impossible) {
         throw new IllegalStateException("SHA-256 is unavailable", impossible);
      }
   }

   public static void moveAtomic(java.nio.file.Path source, java.nio.file.Path target) throws IOException {
      try {
         Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException atomicMoveNotSupportedException) {
         Files.move(source, target);
      }
   }

   public static boolean isGlb(java.nio.file.Path path) {
      String name = path.getFileName().toString();
      return name.toLowerCase(Locale.ROOT).endsWith(".glb");
   }

   public static String displayName(java.nio.file.Path path) {
      String name = path.getFileName().toString();
      return name.toLowerCase(Locale.ROOT).endsWith(".glb") ? name.substring(0, name.length() - 4) : name;
   }

   @Override
   public void close() {
      this.workers.shutdownNow();
      this.clearCache();
   }
}
