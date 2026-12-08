package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.BiFunction;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.render.FontGenerationUtil;
import tech.templar.render.RenderTypeCache;

@Mixin(RenderTypes.class)
public abstract class RenderTypeLookupOptimizationMixin {
   @Unique
   private static final RenderTypeCache<Object, Object> templar$cutout = new RenderTypeCache<>();
   @Unique
   private static final RenderTypeCache<Object, Object> templar$cutoutOffset = new RenderTypeCache<>();
   @Unique
   private static final RenderTypeCache<Object, Object> templar$translucent = new RenderTypeCache<>();
   @Unique
   private static final RenderTypeCache<Object, Object> templar$emissive = new RenderTypeCache<>();
   @Unique
   private static final RenderTypeCache<Object, Object> templar$beacon = new RenderTypeCache<>();

   @WrapOperation(
      method = "entityCutout(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;",
      at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
   )
   private static Object templar$cutoutLookup(BiFunction<?, ?, ?> factory, Object texture, Object flag, Operation<Object> original) {
      return templar$lookup(templar$cutout, factory, texture, flag, original);
   }

   @WrapOperation(
      method = "entityCutoutZOffset(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;",
      at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
   )
   private static Object templar$offsetLookup(BiFunction<?, ?, ?> factory, Object texture, Object flag, Operation<Object> original) {
      return templar$lookup(templar$cutoutOffset, factory, texture, flag, original);
   }

   @WrapOperation(
      method = "entityTranslucent(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;",
      at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
   )
   private static Object templar$translucentLookup(BiFunction<?, ?, ?> factory, Object texture, Object flag, Operation<Object> original) {
      return templar$lookup(templar$translucent, factory, texture, flag, original);
   }

   @WrapOperation(
      method = "entityTranslucentEmissive(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;",
      at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
   )
   private static Object templar$emissiveLookup(BiFunction<?, ?, ?> factory, Object texture, Object flag, Operation<Object> original) {
      return templar$lookup(templar$emissive, factory, texture, flag, original);
   }

   @WrapOperation(
      method = "beaconBeam(Lnet/minecraft/resources/Identifier;Z)Lnet/minecraft/client/renderer/rendertype/RenderType;",
      at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
   )
   private static Object templar$beaconLookup(BiFunction<?, ?, ?> factory, Object texture, Object flag, Operation<Object> original) {
      return templar$lookup(templar$beacon, factory, texture, flag, original);
   }

   @Unique
   private static Object templar$lookup(RenderTypeCache<Object, Object> cache, BiFunction<?, ?, ?> factory, Object texture, Object flag, Operation<Object> original) {
      if (FontGenerationUtil.ENABLED
         && RenderSystem.isOnRenderThread()
         && flag instanceof Boolean variant
         && factory.getClass().getName().equals("net.minecraft.util.Util$11")) {
         Object hit = cache.find(factory, texture, variant);
         if (hit != null) {
            return hit;
         }

         Object result = original.call(new Object[]{factory, texture, flag});
         cache.remember(factory, texture, variant, result);
         return result;
      } else {
         return original.call(new Object[]{factory, texture, flag});
      }
   }
}
