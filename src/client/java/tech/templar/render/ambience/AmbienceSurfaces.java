package tech.templar.render.ambience;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import tech.templar.render.ambience.SnowGeometry.Point;
import tech.templar.render.ambience.SnowGeometry.Rect;
import tech.templar.render.ambience.SnowGeometry.Step;

/** Client-only snow mesh. The owner calls tick/render only in snow mode and reset on disable. */
public final class AmbienceSurfaces {
   private static final int BLOCK_READ_BUDGET = 8192;
   private static final int SCAN_SLICE = 96;
   private static final double SURFACE_OFFSET = 0.0025;
   private static final Rect UNIT = new Rect(0.0, 0.0, 1.0, 1.0);
   private static AmbienceSurfaces active;
   private final Map<Long, Column> columns = new HashMap<>();
   private final Map<Long, ChunkSlot> chunks = new HashMap<>();
   private final ArrayDeque<Column> discovery = new ArrayDeque<>();
   private final ArrayDeque<Column> validation = new ArrayDeque<>();
   private final Set<Column> changing = new HashSet<>();
   private final SnowSurfaceRenderer renderer = new SnowSurfaceRenderer();
   private final List<SnowSurfaceRenderer.Mesh> visible = new ArrayList<>();
   private final List<ChunkSlot> chunkOrder = new ArrayList<>();
   private final SnowGeometry.Stride stride = new SnowGeometry.Stride();
   private final BlockPos.MutableBlockPos samplePosition = new BlockPos.MutableBlockPos();
   private ClientLevel level;
   private long ticks;
   private int centerX = Integer.MIN_VALUE;
   private int centerZ = Integer.MIN_VALUE;
   private int chunkX = Integer.MIN_VALUE, chunkZ = Integer.MIN_VALUE, viewChunks;
   private long workDeadline;

   public static void blockChanged(ClientLevel level, BlockPos pos) {
      AmbienceSurfaces snow = active;
      if (snow == null || snow.level != level) return;
      for (int z = pos.getZ() - 1; z <= pos.getZ() + 1; z++) {
         for (int x = pos.getX() - 1; x <= pos.getX() + 1; x++) {
            Column column = snow.columns.get(key(x, z));
            if (column != null) {
               column.scan = null;
               column.needsDiscovery = true;
               snow.discover(column);
               column.slot.dirty = true;
            }
         }
      }
   }

   public void tick(ClientLevel nextLevel) {
      Minecraft minecraft = Minecraft.getInstance();
      LocalPlayer player = minecraft.player;
      if (nextLevel == null || player == null || minecraft.level != nextLevel) {
         reset();
         return;
      }
      if (level != nextLevel) {
         reset();
         level = nextLevel;
      }
      active = this;
      ticks++;
      recenter((int)Math.floor(player.getX()), (int)Math.floor(player.getZ()));
      refreshChunks();
      int[] budget = {BLOCK_READ_BUDGET};
      workDeadline = System.nanoTime() + 2_500_000L;
      // The walking area is checked first, including neighboring collision-state dependencies.
      for (int z = centerZ - 1; z <= centerZ + 1; z++) {
         for (int x = centerX - 1; x <= centerX + 1; x++) {
            Column column = columns.get(key(x, z));
            if (column != null && ticks - column.lastChecked >= 2) {
               sample(column, budget);
            }
         }
      }
      if (minecraft.hitResult instanceof BlockHitResult hit) {
         BlockPos target = hit.getBlockPos();
         for (int z = target.getZ() - 1; z <= target.getZ() + 1; z++) {
            for (int x = target.getX() - 1; x <= target.getX() + 1; x++) {
               Column column = columns.get(key(x, z));
               if (column != null && ticks - column.lastChecked >= 1) {
                  sample(column, budget);
               }
            }
         }
      }
      process(discovery, true, 1024, budget);
      process(validation, false, 48, budget);
      Iterator<Column> updates = changing.iterator();
      while (updates.hasNext()) {
         Column column = updates.next();
         boolean pending = false;
         for (Surface surface : column.surfaces) {
            if (surface.update(ticks)) column.slot.dirty = true;
            pending |= surface.cover.needsUpdates(ticks);
         }
         if (!column.active || !pending) updates.remove();
      }
      Input input = player.input == null ? Input.EMPTY : player.input.keyPresses;
      boolean eligible = player.isAlive() && !player.isSpectator()
         && !player.isPassenger() && !player.getAbilities().flying && !player.isFallFlying()
         && !player.isSwimming() && !player.isInWater() && !player.isInLava();
      boolean grounded = eligible && player.onGround();
      boolean walking = grounded && (input.forward() || input.backward() || input.left() || input.right());
      if (!eligible) {
         stride.reset();
      } else {
         double yaw = Math.toRadians(player.getYRot());
         for (Step step : stride.advance(player.getX(), player.getY(), player.getZ(),
            player.xo, player.yo, player.zo, grounded, walking, -Math.sin(yaw), Math.cos(yaw))) {
            stamp(step);
         }
      }
   }

   public void render() {
      Minecraft minecraft = Minecraft.getInstance();
      if (level == null || level != minecraft.level || minecraft.player == null) {
         return;
      }
      Vec3 camera = minecraft.gameRenderer.mainCamera().position();
      var frustum = minecraft.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.cullFrustum;
      visible.clear();
      long uploadDeadline = System.nanoTime() + 2_500_000L;
      int uploads = 0;
      for (ChunkSlot slot : chunkOrder) {
         if (slot.loaded == null) continue;
         LevelChunk loaded = level.getChunkSource().getChunk(slot.x, slot.z, ChunkStatus.FULL, false);
         if (loaded != slot.loaded) continue;
         boolean detailed = distanceSquared(slot.x * 16 + 8, slot.z * 16 + 8, camera) < 56.0 * 56.0;
         if (slot.detailed != detailed) { slot.detailed = detailed; slot.dirty = true; }
         if (frustum != null && !frustum.isVisible(new AABB(slot.x * 16, slot.minY, slot.z * 16,
            slot.x * 16 + 16, slot.maxY + 0.25, slot.z * 16 + 16))) continue;
         if (slot.dirty && uploads < 3 && (uploads == 0 || System.nanoTime() < uploadDeadline)) {
            SnowSurfaceRenderer.Mesh replacement = renderer.upload(slot.x * 16, slot.z * 16, builder -> build(slot, builder));
            if (slot.mesh != null) slot.mesh.close();
            slot.mesh = replacement;
            slot.dirty = false;
            uploads++;
         }
         if (slot.mesh != null) visible.add(slot.mesh);
      }
      renderer.draw(visible, camera);
   }

   private static double distanceSquared(double x, double z, Vec3 eye) {
      double dx = x - eye.x, dz = z - eye.z;
      return dx * dx + dz * dz;
   }

   private void build(ChunkSlot slot, BufferBuilder builder) {
      for (Column column : slot.columns) {
         if (column.chunk != slot.loaded) continue;
         for (Surface surface : column.surfaces) {
            double amount = surface.cover.accumulation(ticks);
            int light = surface.blockLight << 4 | surface.skyLight << 20;
            for (SnowCover.Region region : surface.cover.regions()) {
               int depth = region.compaction();
               if (depth == SnowCover.MAX_COMPACTION) continue;
               int alpha = (255 - depth * 255 / SnowCover.MAX_COMPACTION) << 24;
               int hidden = amount >= 1.0 && surface.patch.rectangle.equals(UNIT) ? hiddenEdges(column, surface.patch.y) : 0;
               SnowDriftMesh.LitVertex output = (x, y, z, nx, ny, nz) -> {
                  int normal = ((int)Math.round((nx * 0.5 + 0.5) * 255.0) << 16)
                     | ((int)Math.round((ny * 0.5 + 0.5) * 255.0) << 8) | (int)Math.round((nz * 0.5 + 0.5) * 255.0);
                  builder.addVertex((float)(column.x - slot.x * 16 + x), (float)y, (float)(column.z - slot.z * 16 + z))
                     .setUv((float)(Math.floorMod(column.x, 2048) + x), (float)(Math.floorMod(column.z, 2048) + z))
                     .setColor(alpha | normal).setLight(light);
               };
               if (amount >= 1.0) {
                  SnowDriftMesh.emitRounded(region.polygon(), surface.patch.rectangle, surface.patch.y,
                     column.x, column.z, depth, amount, slot.detailed, hidden, output);
               } else {
                  // Newly exposed ground fills in with opaque patches, retaining the existing footprint rules.
                  for (int z = 0; z < 4; z++) for (int x = 0; x < 4; x++) {
                     double radius = Math.clamp((amount - (x * 3 + z * 7) % 11 * 0.055) / 0.4, 0.0, 1.0) * 0.125;
                     if (radius <= 0.0) continue;
                     double cx = (x + 0.5) * 0.25, cz = (z + 0.5) * 0.25;
                     List<Point> part = SnowGeometry.intersect(region.polygon(), new Rect(cx - radius, cz - radius, cx + radius, cz + radius).polygon());
                     SnowDriftMesh.emitRounded(part, surface.patch.rectangle, surface.patch.y,
                        column.x, column.z, depth, amount, slot.detailed, 0, output);
                  }
               }
            }
         }
      }
   }

   private int hiddenEdges(Column column, double y) {
      return (continuous(column.x, column.z - 1, y) ? SnowDriftMesh.NORTH : 0)
         | (continuous(column.x + 1, column.z, y) ? SnowDriftMesh.EAST : 0)
         | (continuous(column.x, column.z + 1, y) ? SnowDriftMesh.SOUTH : 0)
         | (continuous(column.x - 1, column.z, y) ? SnowDriftMesh.WEST : 0);
   }

   private boolean continuous(int x, int z, double y) {
      Column column = columns.get(key(x, z));
      if (column == null || column.chunk == null || column.chunk != column.slot.loaded) return false;
      for (Surface surface : column.surfaces) {
         if (Math.abs(surface.patch.y - y) < 1.0E-7 && surface.patch.rectangle.equals(UNIT)
            && surface.cover.accumulation(ticks) >= 1.0) return true;
      }
      return false;
   }

   public void reset() {
      clearCache();
      stride.reset();
      level = null;
      ticks = 0L;
      centerX = Integer.MIN_VALUE;
      centerZ = Integer.MIN_VALUE;
      chunkX = chunkZ = Integer.MIN_VALUE;
      viewChunks = 0;
      renderer.close();
      if (active == this) active = null;
   }

   private void clearCache() {
      for (ChunkSlot slot : chunks.values()) if (slot.mesh != null) slot.mesh.close();
      columns.clear();
      chunks.clear();
      discovery.clear();
      validation.clear();
      changing.clear();
      visible.clear();
      chunkOrder.clear();
   }

   private void recenter(int x, int z) {
      centerX = x;
      centerZ = z;
      int distance = Math.max(1, Minecraft.getInstance().options.getEffectiveRenderDistance());
      if (chunkX == x >> 4 && chunkZ == z >> 4 && viewChunks == distance) return;
      chunkX = x >> 4; chunkZ = z >> 4; viewChunks = distance;
      Iterator<ChunkSlot> iterator = chunks.values().iterator();
      while (iterator.hasNext()) {
         ChunkSlot slot = iterator.next();
         if (Math.abs(slot.x - chunkX) > distance || Math.abs(slot.z - chunkZ) > distance) {
            for (Column column : slot.columns) { column.active = false; columns.remove(key(column.x, column.z)); changing.remove(column); }
            if (slot.mesh != null) slot.mesh.close();
             iterator.remove();
         }
      }
      discovery.removeIf(column -> !column.active);
      validation.removeIf(column -> !column.active);
      List<Offset> order = new ArrayList<>();
      for (int dz = -distance; dz <= distance; dz++) for (int dx = -distance; dx <= distance; dx++) order.add(new Offset(dx, dz));
      order.sort(Comparator.comparingInt(offset -> offset.x * offset.x + offset.z * offset.z));
      for (Offset offset : order) {
         int cx = chunkX + offset.x, cz = chunkZ + offset.z;
         chunks.computeIfAbsent(key(cx, cz), ignored -> new ChunkSlot(cx, cz));
      }
      chunkOrder.clear();
      for (Offset offset : order) chunkOrder.add(chunks.get(key(chunkX + offset.x, chunkZ + offset.z)));
   }

   private void refreshChunks() {
      for (ChunkSlot slot : chunkOrder) {
         LevelChunk loaded = level.getChunkSource().getChunk(slot.x, slot.z, ChunkStatus.FULL, false);
         if (loaded != slot.loaded) {
            slot.loaded = loaded;
            if (slot.mesh != null) slot.mesh.close();
            slot.mesh = null;
            slot.dirty = true;
            slot.minY = level.getMinY(); slot.maxY = slot.minY;
            if (loaded != null && slot.columns.isEmpty()) {
               for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                  Column column = new Column(slot.x * 16 + x, slot.z * 16 + z, slot);
                  columns.put(key(column.x, column.z), column);
                  slot.columns.add(column);
                  validation.addLast(column);
               }
            }
            for (Column column : slot.columns) {
               column.chunk = null;
               column.scan = null;
               column.surfaces = List.of();
               column.lastChecked = -100L;
               column.needsDiscovery = true;
               discover(column);
            }
         }
      }
   }

   private void discover(Column column) {
      if (!column.inDiscovery) {
         column.inDiscovery = true;
         discovery.addLast(column);
      }
   }

   private void process(ArrayDeque<Column> queue, boolean discovering, int limit, int[] budget) {
      int visits = Math.min(limit, queue.size());
      for (int i = 0; i < visits && budget[0] > 0 && System.nanoTime() < workDeadline; i++) {
         Column column = queue.removeFirst();
         if (discovering) {
            column.inDiscovery = false;
         }
         if (!column.active) {
            continue;
         }
         long interval = Math.abs(column.x - centerX) < 32 && Math.abs(column.z - centerZ) < 32 ? 40 : 400;
         if (discovering ? column.needsDiscovery : !column.needsDiscovery && ticks - column.lastChecked >= interval) {
            sample(column, budget);
         }
         if (discovering) {
            if (column.needsDiscovery) {
               discover(column);
            }
         } else {
            queue.addLast(column);
         }
      }
   }

   private void sample(Column column, int[] budget) {
      if (budget[0] <= 0 || column.lastWorked == ticks) {
         return;
      }
      column.lastWorked = ticks;
      LevelChunk chunk = column.slot.loaded;
      if (chunk == null || !chunk.hasPrimedHeightmap(Heightmap.Types.WORLD_SURFACE)) {
         column.needsDiscovery = false;
         column.lastChecked = ticks;
         return;
      }
      // ChunkAccess returns the occupied block Y; Level.getHeight would return Y + 1.
      int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, column.x & 15, column.z & 15);
      if (column.scan == null || column.scan.chunk != chunk || column.scan.top != top) {
         column.scan = new Scan(chunk, top);
      }
      Scan scan = column.scan;
      int remaining = Math.min(budget[0], SCAN_SLICE);
      while (!scan.finished && remaining-- > 0) {
         budget[0]--;
         if (scan.y < level.getMinY()) {
            scan.finished = true;
            break;
         }
         samplePosition.set(column.x, scan.y, column.z);
         BlockState state = chunk.getBlockState(samplePosition);
         scan.stateHash = 31L * scan.stateHash + state.hashCode();
         if (!state.isAir()) {
            if (SnowBlockShapes.sheltersWithoutSnow(state)) {
               scan.add(new Cap(UNIT, scan.y + 15.0 / 16.0, false));
            } else {
               for (AABB box : SnowBlockShapes.surfaces(state, level, samplePosition)) {
                  Rect rectangle = SnowGeometry.intersection(UNIT, new Rect(box.minX, box.minZ, box.maxX, box.maxZ));
                  if (rectangle != null && box.maxY - box.minY > 1.0E-7) {
                     scan.add(new Cap(rectangle, scan.y + box.maxY, true));
                  }
               }
            }
            FluidState fluid = state.getFluidState();
            if (!fluid.isEmpty()) {
               // Fluid shelters the ground below, but never becomes a snow surface itself.
               scan.add(new Cap(UNIT, scan.y + fluid.getHeight(level, samplePosition), false));
            }
         }
         // One further block catches fences/walls extending above their owning block.
         if (scan.uncovered.isEmpty()) {
            if (scan.coveredAt == Integer.MIN_VALUE) {
               scan.coveredAt = scan.y;
            } else if (scan.y < scan.coveredAt) {
               scan.finished = true;
            }
         }
         scan.y--;
      }
      if (scan.finished) {
         publish(column, scan);
         column.scan = null;
         column.needsDiscovery = false;
         column.lastChecked = ticks;
      }
   }

   private void publish(Column column, Scan scan) {
      scan.caps.sort(Comparator.comparingDouble(Cap::y).reversed().thenComparing(Cap::snow));
      List<Rect> uncovered = List.of(UNIT);
      List<Patch> patches = new ArrayList<>();
      for (Cap cap : scan.caps) {
         if (uncovered.isEmpty()) {
            break;
         }
         if (cap.snow) {
            for (Rect open : uncovered) {
               Rect visible = SnowGeometry.intersection(open, cap.rectangle);
               if (visible != null) {
                  patches.add(new Patch(visible, cap.y));
               }
            }
         }
         uncovered = SnowGeometry.subtractRectangles(uncovered, cap.rectangle);
      }
      boolean unchanged = column.chunk == scan.chunk && column.surfaces.size() == patches.size();
      if (unchanged) {
         for (int i = 0; i < patches.size(); i++) {
            if (!column.surfaces.get(i).patch.equals(patches.get(i))) {
               unchanged = false;
               break;
            }
         }
      }
      if (!unchanged) {
         Map<Patch, Surface> retained = new HashMap<>();
         if (column.chunk == scan.chunk) {
            for (Surface surface : column.surfaces) {
               retained.put(surface.patch, surface);
            }
         }
         List<Surface> surfaces = new ArrayList<>(patches.size());
         for (Patch patch : patches) {
            Surface exact = retained.get(patch);
            if (exact != null) {
               surfaces.add(exact);
               continue;
            }
            List<Rect> exposed = List.of(patch.rectangle);
            if (column.chunk == scan.chunk) {
               // A changed obstacle may repartition unchanged ground. Keep its age and footprints.
               for (Surface previous : column.surfaces) {
                  if (Math.abs(previous.patch.y - patch.y) > 1.0E-7) {
                     continue;
                  }
                  Rect overlap = SnowGeometry.intersection(previous.patch.rectangle, patch.rectangle);
                  if (overlap != null) {
                     if (overlap.equals(previous.patch.rectangle)) {
                        surfaces.add(previous);
                     } else {
                        Patch clipped = new Patch(overlap, patch.y);
                        surfaces.add(new Surface(clipped, column.x, column.z, previous.cover.clipped(overlap), ticks));
                     }
                     exposed = SnowGeometry.subtractRectangles(exposed, overlap);
                  }
               }
            }
            long exposedAt = column.chunk == scan.chunk ? ticks : ticks - SnowCover.ACCUMULATION_TICKS;
            for (Rect rectangle : exposed) {
               surfaces.add(new Surface(new Patch(rectangle, patch.y), column.x, column.z, exposedAt, ticks));
            }
         }
         column.surfaces = surfaces;
         column.slot.dirty = true;
         if ((column.x & 15) == 0 || (column.x & 15) == 15 || (column.z & 15) == 0 || (column.z & 15) == 15) {
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
               ChunkSlot neighbor = chunks.get(key((column.x + dx) >> 4, (column.z + dz) >> 4));
               if (neighbor != null) neighbor.dirty = true;
            }
         }
         changing.add(column);
      }
      column.chunk = scan.chunk;
      column.stateHash = scan.stateHash;
      for (Surface surface : column.surfaces) {
         column.slot.minY = Math.min(column.slot.minY, surface.patch.y);
         column.slot.maxY = Math.max(column.slot.maxY, surface.patch.y);
         samplePosition.set(column.x, (int)Math.floor(surface.patch.y + SURFACE_OFFSET), column.z);
         int sky = level.getBrightness(LightLayer.SKY, samplePosition), block = level.getBrightness(LightLayer.BLOCK, samplePosition);
         if (sky != surface.skyLight || block != surface.blockLight) column.slot.dirty = true;
         surface.skyLight = sky;
         surface.blockLight = block;
      }
   }

   private void stamp(Step step) {
      // A single foot per crossing. Right is perpendicular to actual horizontal travel, not yaw.
      double x = step.x() + step.forwardZ() * 0.115 * step.side();
      double z = step.z() - step.forwardX() * 0.115 * step.side();
      Column support = columns.get(key((int)Math.floor(x), (int)Math.floor(z)));
      if (support == null || support.chunk == null || support.chunk != support.slot.loaded) {
         return;
      }
      double contactY = Double.NaN;
      double nearest = 0.626;
      for (Surface surface : support.surfaces) {
         double delta = Math.abs(surface.patch.y - step.y());
         if (delta < nearest && surface.patch.rectangle.contains(x - support.x, z - support.z)) {
            nearest = delta;
            contactY = surface.patch.y;
         }
      }
      if (Double.isNaN(contactY)) {
         return;
      }
      List<Point> footprint = SnowGeometry.footprint(x, z, step.forwardX(), step.forwardZ(), 0.16, 0.30);
      Rect bounds = SnowGeometry.bounds(footprint);
      // The same rotated polygon is clipped against EVERY intersected block and exposed patch.
      for (int blockZ = (int)Math.floor(bounds.minZ()); blockZ <= (int)Math.floor(bounds.maxZ()); blockZ++) {
         for (int blockX = (int)Math.floor(bounds.minX()); blockX <= (int)Math.floor(bounds.maxX()); blockX++) {
            Column column = columns.get(key(blockX, blockZ));
            if (column == null || column.chunk == null || column.chunk != column.slot.loaded) {
               continue;
            }
            List<Point> local = SnowGeometry.translate(footprint, -blockX, -blockZ);
            Rect localBounds = SnowGeometry.bounds(local);
            for (Surface surface : column.surfaces) {
               if (Math.abs(surface.patch.y - contactY) < 0.025
                  && SnowGeometry.intersection(surface.patch.rectangle, localBounds) != null) {
                  if (surface.cover.stamp(local, ticks)) {
                     column.slot.dirty = true;
                     for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                        ChunkSlot neighbor = chunks.get(key((column.x + dx) >> 4, (column.z + dz) >> 4));
                        if (neighbor != null) neighbor.dirty = true;
                     }
                     changing.add(column);
                  }
               }
            }
         }
      }
   }

   private static long key(int x, int z) {
      return ((long)x << 32) ^ (z & 0xFFFFFFFFL);
   }

   private record Offset(int x, int z) {
   }

   private record Cap(Rect rectangle, double y, boolean snow) {
   }

   private record Patch(Rect rectangle, double y) {
   }

   private static final class Scan {
      final LevelChunk chunk;
      final int top;
      final List<Cap> caps = new ArrayList<>();
      List<Rect> uncovered = List.of(UNIT);
      int y;
      int coveredAt = Integer.MIN_VALUE;
      long stateHash = 1L;
      boolean finished;

      Scan(LevelChunk chunk, int top) {
         this.chunk = chunk;
         this.top = top;
         y = top;
      }

      void add(Cap cap) {
         caps.add(cap);
         uncovered = SnowGeometry.subtractRectangles(uncovered, cap.rectangle);
      }
   }

   private static final class ChunkSlot {
      final int x;
      final int z;
      final List<Column> columns = new ArrayList<>();
      LevelChunk loaded;
      SnowSurfaceRenderer.Mesh mesh;
      boolean dirty = true, detailed;
      double minY, maxY;

      ChunkSlot(int x, int z) {
         this.x = x;
         this.z = z;
      }
   }

   private static final class Column {
      final int x;
      final int z;
      final ChunkSlot slot;
      LevelChunk chunk;
      Scan scan;
      List<Surface> surfaces = List.of();
      long stateHash;
      long lastChecked = -100L;
      long lastWorked = -1L;
      boolean active = true;
      boolean needsDiscovery = true;
      boolean inDiscovery;

      Column(int x, int z, ChunkSlot slot) {
         this.x = x;
         this.z = z;
         this.slot = slot;
      }
   }

   private static final class Surface {
      final Patch patch;
      final SnowCover cover;
      int growthStep = -1;
      int skyLight = 15;
      int blockLight;

      Surface(Patch patch, int x, int z, long exposedAt, long tick) {
         this(patch, x, z, new SnowCover(patch.rectangle, exposedAt), tick);
      }

      Surface(Patch patch, int x, int z, SnowCover cover, long tick) {
         this.patch = patch;
         this.cover = cover;
         growthStep = (int)(cover.accumulation(tick) * 20.0);
      }

      boolean update(long tick) {
         boolean recovered = cover.recover(tick);
         int next = (int)(cover.accumulation(tick) * 20.0);
         boolean changed = recovered || growthStep != next;
         growthStep = next;
         return changed;
      }
   }
}
