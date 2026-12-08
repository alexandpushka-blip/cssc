package tech.templar.util.script;
import tech.templar.base.event.HmiScriptReloadListener;
import tech.templar.render.HandRenderOverrides;

import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HmiInitializer implements ModInitializer {
   public static final String MOD_ID = "holdmyitems";
   public static Matrix4f matricesMain = new Matrix4f();
   public static Matrix4f matricesOff = new Matrix4f();
   public static float tickProgress = 0.0F;
   public static final Logger LOGGER = LoggerFactory.getLogger("holdmyitems");
   public static Minecraft client = Minecraft.getInstance();
   public static double prevTime = 0.0;
   public static float deltaTime = 0.0F;

   public void onInitialize() {
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("templar", "hmi_debug"), (context, tickCounter) -> {
         if (HmiPackManager.active()) {
            AtomicInteger y = new AtomicInteger(10);
            HandRenderOverrides.debugTextRenderer.get().forEach(str -> {
               context.text(Minecraft.getInstance().font, str, 10, y.get(), -1, true);
               y.addAndGet(10);
            });
            HandRenderOverrides.debugTextRenderer.clear();
         }
      });
      ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(HmiScriptReloadListener.INSTANCE);
      Identifier packIdentifier = Identifier.fromNamespaceAndPath("holdmyitems", "pack_test");
      FabricLoader.getInstance().getModContainer("templar").ifPresent(container -> {
         ResourceLoader.registerBuiltinPack(packIdentifier, container, Component.literal("Templar HMI animations"), PackActivationType.NORMAL);
         LOGGER.info("Registered embedded resource pack: {}", packIdentifier);
      });
   }
}
