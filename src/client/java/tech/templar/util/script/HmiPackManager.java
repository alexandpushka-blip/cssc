package tech.templar.util.script;
import tech.templar.util.cache.FrameSnapshot;
import tech.templar.util.cache.HandAddonCaches;
import tech.templar.util.render.HasPendingUtil;
import tech.templar.render.Camera;
import tech.templar.render.HandRenderOverrides;
import tech.templar.render.HeldItemBatch;

import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.item.ItemStack;
import tech.templar.Templar;

public final class HmiPackManager {
   public static final String PACK = "holdmyitems:pack_test";
   public static CompletableFuture<Void> reload;
   public static boolean loaded;
   public static boolean bootstrapped;

   public static boolean requested() {
      return false;
   }

   public static boolean active() {
      return false;
   }

   public static String animationPreset() {
      return "standard";
   }

   public static void bootstrap() {
      if (!bootstrapped) {
         bootstrapped = true;
         HmiScriptLoader.initialize();
         new HmiInitializer().onInitialize();
         ClientTickEvents.END_CLIENT_TICK.register(HmiPackManager::updatePack);
         ClientTickEvents.END_CLIENT_TICK.register(HmiScriptLoader::tick);
         ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> HmiScriptLoader.close());
         ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> clearFrameState());
      }
   }

   public static void updatePack(Minecraft mc) {
      if (reload != null) {
         if (!reload.isDone()) {
            return;
         }

         loaded = !reload.isCompletedExceptionally() && mc.getResourcePackRepository().getSelectedIds().contains("holdmyitems:pack_test");
         reload = null;
      }

      boolean desired = requested();
      PackRepository repository = mc.getResourcePackRepository();
      boolean selected = repository.getSelectedIds().contains("holdmyitems:pack_test");
      if (selected == desired) {
         if (selected && HandAddonCaches.handScriptCache != null) {
            loaded = true;
         }
      } else if (!desired || repository.getPack("holdmyitems:pack_test") != null) {
         loaded = false;
         clearFrameState();
         ArrayList<String> packs = new ArrayList<>(repository.getSelectedIds());
         if (desired) {
            packs.add("holdmyitems:pack_test");
         } else {
            packs.remove("holdmyitems:pack_test");
         }

         repository.setSelected(packs);
         reload = mc.reloadResourcePacks();
      }
   }

   public static void clearFrameState() {
      FrameSnapshot.clear();
      HandRenderOverrides.registry.clear();
      HandRenderOverrides.particles.clear();
      HandRenderOverrides.modelPartAnimator.clear();
      HandRenderOverrides.debugTextRenderer.clear();
      HandRenderOverrides.mainHandItem = HandRenderOverrides.offHandItem = HandRenderOverrides.renderedStack = ItemStack.EMPTY;
      HasPendingUtil.clear();
      HmiUseTracker.clear();
      HeldItemBatch.clear();
      Minecraft mc = Minecraft.getInstance();
      if (mc.gameRenderer != null && mc.gameRenderer.mainCamera() instanceof Camera camera) {
         camera.hmi$setRotationValues(0.0F, 0.0F, 0.0F);
         camera.hmi$setPosValues(0.0F, 0.0F, 0.0F);
      }
   }
}
