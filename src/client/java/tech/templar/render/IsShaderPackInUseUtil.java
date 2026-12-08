package tech.templar.render;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

public class IsShaderPackInUseUtil {
   public static Boolean irisAvailable = null;
   public static Method isShaderPackInUseMethod = null;
   public static Object irisApiInstance = null;
   public static boolean initializationAttempted = false;

   public static boolean isShaderPackInUse() {
      if (!isIrisAvailable()) {
         return false;
      }

      if (initializationAttempted && irisApiInstance == null) {
         return false;
      }

      try {
         if (irisApiInstance == null) {
            initializationAttempted = true;
            Class<?> irisApiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Method getInstanceMethod = irisApiClass.getMethod("getInstance");
            irisApiInstance = getInstanceMethod.invoke(null);
            if (irisApiInstance == null) {
               System.err.println("Iris API instance is null - Iris may not be fully initialized yet");
               return false;
            }

            isShaderPackInUseMethod = irisApiInstance.getClass().getMethod("isShaderPackInUse");
         }

         return (Boolean)isShaderPackInUseMethod.invoke(irisApiInstance);
      } catch (Exception exception) {
         System.err.println("Failed to check Iris shader status: " + exception.getMessage());
         irisApiInstance = null;
         isShaderPackInUseMethod = null;
         return false;
      }
   }

   public static boolean isIrisAvailable() {
      if (irisAvailable == null) {
         irisAvailable = FabricLoader.getInstance().isModLoaded("iris");
      }

      return irisAvailable;
   }

   public static void reset() {
      irisApiInstance = null;
      isShaderPackInUseMethod = null;
      initializationAttempted = false;
   }
}
