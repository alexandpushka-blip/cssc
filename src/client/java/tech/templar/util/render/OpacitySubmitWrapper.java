package tech.templar.util.render;
import tech.templar.util.misc.Handle;
import tech.templar.render.RenderTypeInternals;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.IdentityHashMap;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class OpacitySubmitWrapper {
   public static final IdentityHashMap<Object, Handle> WRAPPERS = new IdentityHashMap<>();

   public static SubmitNodeCollector wrap(SubmitNodeCollector collector) {
      return wrap(collector, 0.15F);
   }

   public static SubmitNodeCollector wrap(SubmitNodeCollector collector, float opacity) {
      return (SubmitNodeCollector)wrapObject(collector, SubmitNodeCollector.class, opacity);
   }

   public static Object wrapObject(Object delegate, Class<?> type, float opacity) {
      Handle existing = WRAPPERS.get(delegate);
      if (existing != null) {
         existing.opacity = opacity;
         return existing.wrapper;
      }

      Handle handle = new Handle();
      handle.opacity = opacity;
      Object wrapper = Proxy.newProxyInstance(
         type.getClassLoader(),
         new Class[]{type},
         (proxy, method, args) -> {
            Object[] actual = args;
            if (args != null) {
               for (int i = 0; i < args.length; i++) {
                  if (args[i] instanceof RenderType renderType) {
                     if (actual == args) {
                        actual = (Object[])args.clone();
                     }

                     actual[i] = RenderTypeInternals.translucent(renderType);
                  }
               }

               if (method.getName().equals("submitText") && args.length == 10) {
                  actual = (Object[])args.clone();
                  actual[6] = fade((Integer)args[6], handle.opacity);
                  actual[8] = fade((Integer)args[8], handle.opacity);
               }
            }

            try {
               if (method.isDefault()) {
                  return InvocationHandler.invokeDefault(proxy, method, actual);
               }

               Object result = method.invoke(delegate, actual);
               return method.getName().equals("order") && result instanceof OrderedSubmitNodeCollector
                  ? wrapObject(result, OrderedSubmitNodeCollector.class, handle.opacity)
                  : result;
            } catch (InvocationTargetException failure) {
               throw failure.getCause();
            }
         }
      );
      if (WRAPPERS.size() >= 64) {
         WRAPPERS.clear();
      }

      handle.wrapper = wrapper;
      WRAPPERS.put(delegate, handle);
      return wrapper;
   }

   public static int fade(int color, float opacity) {
      return color & 16777215 | Math.round((color >>> 24) * opacity) << 24;
   }
}
