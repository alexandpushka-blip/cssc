package tech.templar;

import lombok.Generated;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.multiplayer.ServerData;
import tech.templar.auth.AltManager;
import tech.templar.auth.Alts;
import tech.templar.render.BlurAware;
import tech.templar.render.particle.ParticleEditorBootstrap;
import tech.templar.base.event.ServerEventNotifier;
import tech.templar.ui.ClickGui;
import tech.templar.features.command.CommandManager;
import tech.templar.config.ConfigManager;
import tech.templar.config.ConfigLoadSound;
import tech.templar.util.render.CrmInstance;
import tech.templar.util.player.FriendManager;
import tech.templar.network.ServerIconCache;
import tech.templar.util.script.MacroManager;
import tech.templar.base.module.ModuleManager;
import tech.templar.render.particle.Particle;
import tech.templar.world.ReleaseWorldUtil;
import tech.templar.util.script.HmiPackManager;
import tech.templar.util.player.StaffManager;
import tech.templar.util.player.WindowsMediaSessionReader;
import tech.templar.render.CapeGeometrySubmitter;
import tech.templar.ui.HudManager;
import tech.templar.util.system.ZapisatorManager;

public class Templar implements ClientModInitializer, BlurAware {
   public static Templar instance;
   public CrmInstance crmInstance;
   public ModuleManager moduleManager;
   public ClickGui clickGui;
   public FriendManager friendManager;
   public MacroManager macroManager;
   public StaffManager staffManager;
   public AltManager altManager;
   public ConfigManager configManager;
   public ZapisatorManager zapisatorManager;
   public CommandManager commandManager;

   public void onInitializeClient() {
      Templar self = this;
      instance = self;
      tech.templar.util.mods.PunchyBridge.bootstrap();
      ConfigLoadSound.preload();
      HmiPackManager.bootstrap();
      WindowsMediaSessionReader.INSTANCE.start();
      ZapisatorManager localZapisatorManager = new ZapisatorManager();
      self.zapisatorManager = localZapisatorManager;
      Particle.discoverCustomStyles();
      ModuleManager localModuleManager = new ModuleManager();
      self.moduleManager = localModuleManager;
      ClickGui localClickGui = new ClickGui();
      self.clickGui = localClickGui;
      FriendManager localFriendManager = new FriendManager();
      self.friendManager = localFriendManager;
      MacroManager localMacroManager = new MacroManager();
      self.macroManager = localMacroManager;
      StaffManager localStaffManager = new StaffManager();
      self.staffManager = localStaffManager;
      AltManager localAltManager = new AltManager();
      self.altManager = localAltManager;
      ConfigManager localConfigManager = new ConfigManager();
      self.configManager = localConfigManager;
      Event event = ClientTickEvents.END_CLIENT_TICK;
      EndTick endTick = client -> ServerIconCache.tick();
      event.register(endTick);
      ClientTickEvents.END_CLIENT_TICK.register(CapeGeometrySubmitter::tick);
      Event event2 = ClientPlayConnectionEvents.JOIN;
      Join join = (handler, sender, client) -> {
         ServerData server = client.getCurrentServer();
         if (server != null) {
            for (Alts alt : this.altManager.getAlts()) {
               if (alt.getName().equalsIgnoreCase(client.getUser().getName()) && !server.ip.equals(alt.getLastServer())) {
                  alt.setLastServer(server.ip);
                  this.configManager.saveAccounts();
                  break;
               }
            }
         }
      };
      event2.register(join);
      Event event3 = ClientLifecycleEvents.CLIENT_STOPPING;
      ClientStopping clientStopping = client -> {
         WindowsMediaSessionReader.INSTANCE.stop();
         HudManager.MUSIC_BAR.releaseArtwork();
         ServerIconCache.close();
         net.minecraft.client.Minecraft.getInstance().options.save();
         this.configManager.shutdown();
         ConfigLoadSound.close();
      };
      event3.register(clientStopping);
      Event event4 = ClientPlayConnectionEvents.DISCONNECT;
      Disconnect disconnect = (handler, client) -> client.execute(ReleaseWorldUtil::releaseWorld);
      event4.register(disconnect);
      CommandManager localCommandManager = new CommandManager();
      self.commandManager = localCommandManager;
      ParticleEditorBootstrap.bootstrap();
      ServerEventNotifier.bootstrap();
   }

   @Generated
   public static Templar getInstance() {
      return instance;
   }

   @Generated
   public CrmInstance getCrmInstance() {
      return this.crmInstance;
   }

   @Generated
   public void setCrmInstance(CrmInstance crmInstance) {
      this.crmInstance = crmInstance;
   }

   @Generated
   public ModuleManager getModuleManager() {
      return this.moduleManager;
   }

   @Generated
   public ClickGui getClickGui() {
      return this.clickGui;
   }

   @Generated
   public FriendManager getFriendManager() {
      return this.friendManager;
   }

   @Generated
   public MacroManager getMacroManager() {
      return this.macroManager;
   }

   @Generated
   public StaffManager getStaffManager() {
      return this.staffManager;
   }

   @Generated
   public AltManager getAltManager() {
      return this.altManager;
   }

   @Generated
   public ConfigManager getConfigManager() {
      return this.configManager;
   }

   @Generated
   public ZapisatorManager getZapisatorManager() {
      return this.zapisatorManager;
   }

   @Generated
   public CommandManager getCommandManager() {
      return this.commandManager;
   }
}
