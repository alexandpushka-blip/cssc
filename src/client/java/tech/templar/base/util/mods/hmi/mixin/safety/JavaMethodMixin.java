package tech.templar.base.util.mods.hmi.mixin.safety;

import java.lang.reflect.Method;
import java.util.Map;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.util.script.LuaSafe;

@Mixin(targets = "org/luaj/vm2/lib/jse/JavaMethod", remap = false)
public class JavaMethodMixin {
   @Unique
   private byte hmi$safety;
   @Shadow
   @Final
   private Method method;
   @Shadow
   @Final
   private static Map methods;

   @Inject(method = "invokeMethod", at = @At("HEAD"), cancellable = true)
   private void isSafe(Object par1, Varargs par2, CallbackInfoReturnable<LuaValue> cir) {
      if (this.hmi$safety == 0) {
         this.hmi$safety = (byte)(
            !this.method.isAnnotationPresent(LuaSafe.class) && !this.method.getName().equals("getOrDefault") && !this.method.getName().equals("put") ? 2 : 1
         );
      }

      if (this.hmi$safety == 2) {
         cir.setReturnValue(LuaValue.NIL);
      }
   }

   static {
      System.out.println("HMI Lua safety layer loaded!");
   }
}
