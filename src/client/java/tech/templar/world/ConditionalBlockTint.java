package tech.templar.world;
import tech.templar.util.world.Property;

import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public record ConditionalBlockTint(BlockTintSource original, BooleanSupplier active, IntSupplier color) implements BlockTintSource {
   public static final int NO_TINT = -1;

   public int color(BlockState state) {
      return this.active.getAsBoolean() ? this.color.getAsInt() : (this.original == null ? -1 : this.original.color(state));
   }

   public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
      return this.active.getAsBoolean() ? this.color.getAsInt() : (this.original == null ? -1 : this.original.colorInWorld(state, level, pos));
   }

   public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
      return this.active.getAsBoolean() ? this.color.getAsInt() : (this.original == null ? -1 : this.original.colorAsTerrainParticle(state, level, pos));
   }

   public Set<net.minecraft.world.level.block.state.properties.Property<?>> relevantProperties() {
      return this.original == null ? Set.of() : this.original.relevantProperties();
   }
}
