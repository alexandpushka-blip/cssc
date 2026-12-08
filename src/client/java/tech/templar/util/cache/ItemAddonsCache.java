package tech.templar.util.cache;
import tech.templar.util.math.EasingsInstance;
import tech.templar.util.render.Ticker;
import tech.templar.util.script.HmiLuaCompiler;
import tech.templar.util.script.JsItemsInstance;
import tech.templar.util.script.JsTagsInstance;
import tech.templar.util.script.LuaGlobals;
import tech.templar.util.system.CInstance;
import tech.templar.util.system.IInstance;
import tech.templar.util.system.MInstance;
import tech.templar.util.system.PInstance;
import tech.templar.util.system.SInstance;
import tech.templar.render.core.Texture;
import tech.templar.render.particle.ParticleManagerInstance;
import tech.templar.render.HandRenderOverrides;
import tech.templar.render.HeldItemRenderContext;
import tech.templar.render.TextureInstance;
import tech.templar.base.setting.KeyBindManagerInstance;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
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

public class ItemAddonsCache {
   public static int swingSpeed = 9;
   public final Globals globals;
   public final LuaValue chunk;
   public boolean canRun = true;
   public static final HeldItemRenderContext context = new HeldItemRenderContext();
   public final MInstance mInstance = new MInstance();
   public final IInstance iInstance = new IInstance();
   public final TextureInstance textureInstance = new TextureInstance();
   public final JsItemsInstance jsItemsInstance = new JsItemsInstance();
   public final JsTagsInstance jsTagsInstance = new JsTagsInstance();
   public final PInstance pInstance = new PInstance();
   public final EasingsInstance easingsInstance = new EasingsInstance();
   public final KeyBindManagerInstance keyBindManagerInstance = new KeyBindManagerInstance();
   public final SInstance sInstance = new SInstance();
   public final CInstance cInstance = new CInstance();
   public final ParticleManagerInstance particleManagerInstance = new ParticleManagerInstance();

   public ItemAddonsCache(String sourceCode) throws IOException {
      this.globals = LuaGlobals.getInstance().sharedGlobals;
      this.globals.set("M", CoerceJavaToLua.coerce(this.mInstance));
      this.globals.set("I", CoerceJavaToLua.coerce(this.iInstance));
      this.globals.set("Texture", CoerceJavaToLua.coerce(this.textureInstance));
      this.globals.set("Items", CoerceJavaToLua.coerce(this.jsItemsInstance));
      this.globals.set("Tags", CoerceJavaToLua.coerce(this.jsTagsInstance));
      this.globals.set("P", CoerceJavaToLua.coerce(this.pInstance));
      this.globals.set("Easings", CoerceJavaToLua.coerce(this.easingsInstance));
      this.globals.set("KeyBindManager", CoerceJavaToLua.coerce(this.keyBindManagerInstance));
      this.globals.set("S", CoerceJavaToLua.coerce(this.sInstance));
      this.globals.set("C", CoerceJavaToLua.coerce(this.cInstance));
      this.globals.set("particleManager", CoerceJavaToLua.coerce(this.particleManagerInstance));
      this.globals.set("swingSpeed", LuaValue.valueOf(swingSpeed));
      this.globals.set("registry", CoerceJavaToLua.coerce(HandRenderOverrides.registry));
      this.globals.set("renderAsBlock", CoerceJavaToLua.coerce(HandRenderOverrides.renderAsBlock));
      this.globals.set("translateItem", CoerceJavaToLua.coerce(HandRenderOverrides.translateItem));
      this.globals.set("itemSwingSpeed", CoerceJavaToLua.coerce(HandRenderOverrides.itemSwingSpeed));
      this.globals.set("animator", CoerceJavaToLua.coerce(HandRenderOverrides.modelPartAnimator));
      this.globals.set("renderAsBlock", CoerceJavaToLua.coerce(HandRenderOverrides.renderAsBlock));
      this.globals.set("translateItem", CoerceJavaToLua.coerce(HandRenderOverrides.translateItem));
      this.globals.set("itemSwingSpeed", CoerceJavaToLua.coerce(HandRenderOverrides.itemSwingSpeed));
      this.globals.set("useDuration", CoerceJavaToLua.coerce(HandRenderOverrides.useDuration));
      this.globals.set("usingItem", CoerceJavaToLua.coerce(HandRenderOverrides.usingItem));
      this.globals.set("debugger", CoerceJavaToLua.coerce(HandRenderOverrides.debugTextRenderer));
      this.globals.set("applyBlockRotation", CoerceJavaToLua.coerce(HandRenderOverrides.applyBlockRotation));
      this.globals.set("context", CoerceJavaToLua.coerce(context));
      this.chunk = HmiLuaCompiler.compile(this.globals, sourceCode);
   }

   public void execute(
      PoseStack matrices,
      boolean bl,
      HashMap<String, Object> registry,
      float swingProgress,
      ItemStack item,
      AbstractClientPlayer player,
      InteractionHand hand,
      boolean mainHand,
      float deltaTime,
      float equipProgress,
      float mainHandSwingProgress,
      float offHandSwingProgress,
      boolean mainHandSwitchEvent,
      boolean offHandSwitchEvent,
      boolean swingMHand,
      boolean swingOHand,
      boolean interact,
      boolean blockBreaking,
      List<Ticker> particles
   ) {
      if (this.canRun) {
         try {
            context.update(
               matrices,
               bl,
               swingProgress,
               item,
               player,
               hand,
               mainHand,
               deltaTime,
               equipProgress,
               mainHandSwingProgress,
               offHandSwingProgress,
               mainHandSwitchEvent,
               offHandSwitchEvent,
               swingMHand,
               swingOHand,
               interact,
               blockBreaking,
               particles
            );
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
