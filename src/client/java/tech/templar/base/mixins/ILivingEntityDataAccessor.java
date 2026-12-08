package tech.templar.base.mixins;

import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface ILivingEntityDataAccessor {
   @Accessor("DATA_LIVING_ENTITY_FLAGS")
   static EntityDataAccessor<Byte> templar$getLivingEntityFlags() {
      throw new AssertionError();
   }

   @Accessor("DATA_EFFECT_PARTICLES")
   static EntityDataAccessor<List<ParticleOptions>> templar$getEffectParticles() {
      throw new AssertionError();
   }
}
