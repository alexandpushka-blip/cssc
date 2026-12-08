package tech.templar.render.particle;
import tech.templar.util.render.Ticker;

import java.util.function.Consumer;
import org.luaj.vm2.LuaFunction;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;

public class LuaParticleCallback implements Consumer<Ticker> {
   public final LuaFunction function;

   public LuaParticleCallback(LuaFunction function) {
      this.function = function;
   }

   public void accept(Ticker particle) {
      try {
         this.function.call(CoerceJavaToLua.coerce(particle));
      } catch (Exception exception) {
         exception.printStackTrace();
      }
   }
}
