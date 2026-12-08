package tech.templar.render;
import tech.templar.base.setting.KeyBindManagerInstance;
import tech.templar.util.ui.Context;
import tech.templar.util.math.EasingsInstance;
import tech.templar.util.cache.FrameSnapshot;
import tech.templar.util.script.HmiInitializer;
import tech.templar.util.script.HmiLuaCompiler;
import tech.templar.util.system.IInstance;
import tech.templar.util.script.JsItemsInstance;
import tech.templar.util.script.JsTagsInstance;
import tech.templar.util.script.LuaGlobals;
import tech.templar.util.system.MInstance;
import tech.templar.util.system.PInstance;

import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;

public class ItemModelCache {
   public static Context data = new Context(
      false,
      0.0F,
      Minecraft.getInstance().player,
      InteractionHand.MAIN_HAND,
      false,
      HmiInitializer.deltaTime,
      0.0F,
      0.0F,
      0.0F,
      false,
      false,
      false,
      false,
      false,
      false,
      ItemStack.EMPTY
   );
   public final Globals globals;
   public final LuaValue chunk;
   public boolean canRun = true;
   public final MInstance mInstance = new MInstance();
   public final IInstance iInstance = new IInstance();
   public final JsItemsInstance jsItemsInstance = new JsItemsInstance();
   public final JsTagsInstance jsTagsInstance = new JsTagsInstance();
   public final PInstance pInstance = new PInstance();
   public final EasingsInstance easingsInstance = new EasingsInstance();
   public final KeyBindManagerInstance keyBindManagerInstance = new KeyBindManagerInstance();

   public ItemModelCache(String sourceCode) throws IOException {
      this.globals = LuaGlobals.getInstance().sharedGlobals;
      this.globals.set("M", CoerceJavaToLua.coerce(this.mInstance));
      this.globals.set("I", CoerceJavaToLua.coerce(this.iInstance));
      this.globals.set("Items", CoerceJavaToLua.coerce(this.jsItemsInstance));
      this.globals.set("Tags", CoerceJavaToLua.coerce(this.jsTagsInstance));
      this.globals.set("P", CoerceJavaToLua.coerce(this.pInstance));
      this.globals.set("Easings", CoerceJavaToLua.coerce(this.easingsInstance));
      this.globals.set("KeyBindManager", CoerceJavaToLua.coerce(this.keyBindManagerInstance));
      this.globals.set("registry", CoerceJavaToLua.coerce(HandRenderOverrides.registry));
      this.globals.set("animator", CoerceJavaToLua.coerce(HandRenderOverrides.modelPartAnimator));
      this.globals.set("debugger", CoerceJavaToLua.coerce(HandRenderOverrides.debugTextRenderer));
      this.globals.set("data", CoerceJavaToLua.coerce(data));
      this.chunk = HmiLuaCompiler.compile(this.globals, sourceCode);
   }

   public void executeModel(Context data, ItemStack itemStack, AbstractClientPlayer player, ModelPartAnimator modelPartAnimator) {
      if (this.canRun) {
         try {
            ItemModelCache.data.set(data);
            this.globals.set("hmiPlayer", FrameSnapshot.lua(player));
            this.chunk.call();
         } catch (Exception exception) {
            System.err.println("[HoldMyItems] Lua runtime error: " + exception.getMessage());
            SystemToast.addOrUpdate(
               Minecraft.getInstance().gui.toastManager(),
               SystemToastId.PACK_LOAD_FAILURE,
               Component.nullToEmpty("HMI Lua Runtime error!"),
               Component.nullToEmpty(exception.getMessage())
            );
            this.canRun = false;
         }
      }
   }
}
