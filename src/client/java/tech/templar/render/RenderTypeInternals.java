package tech.templar.render;

import java.lang.reflect.Constructor;
import java.util.IdentityHashMap;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class RenderTypeInternals {
   public static final IdentityHashMap<RenderType, RenderType> TYPES = new IdentityHashMap<>();
   public static final java.lang.reflect.Field TYPE_SETUP = field(RenderType.class, "state");
   public static final java.lang.reflect.Field[] SETUP_FIELDS = new java.lang.reflect.Field[]{
      field(RenderSetup.class, "textures"),
      field(RenderSetup.class, "useLightmap"),
      field(RenderSetup.class, "useOverlay"),
      field(RenderSetup.class, "layeringTransform"),
      field(RenderSetup.class, "outputTarget"),
      field(RenderSetup.class, "textureTransform"),
      field(RenderSetup.class, "outlineProperty"),
      field(RenderSetup.class, "affectsCrumbling")
   };
   public static final Constructor<?> SETUP_CTOR = RenderSetup.class.getDeclaredConstructors()[0];

   public static java.lang.reflect.Field field(Class<?> type, String name) {
      try {
         java.lang.reflect.Field field = type.getDeclaredField(name);
         field.setAccessible(true);
         return field;
      } catch (ReflectiveOperationException failure) {
         throw new ExceptionInInitializerError(failure);
      }
   }

   public static RenderType translucent(RenderType original) {
      if (AnimatedShaderCache.isAnimated(original.pipeline())) {
         return original;
      }

      RenderType result = TYPES.get(original);
      if (result != null) {
         return result;
      }

      try {
         RenderSetup setup = (RenderSetup)TYPE_SETUP.get(original);
         Object[] args = new Object[10];
         args[0] = AnimatedShaderCache.model(original.pipeline());

         for (int i = 0; i < SETUP_FIELDS.length; i++) {
            args[i + 1] = SETUP_FIELDS[i].get(setup);
         }

         args[9] = true;
         result = RenderType.create("templar_camera_clip", (RenderSetup)SETUP_CTOR.newInstance(args));
      } catch (ReflectiveOperationException failure) {
         throw new IllegalStateException("Cannot copy block render setup", failure);
      }

      if (TYPES.size() >= 256) {
         TYPES.clear();
      }

      TYPES.put(original, result);
      return result;
   }

   static {
      SETUP_CTOR.setAccessible(true);
   }
}
