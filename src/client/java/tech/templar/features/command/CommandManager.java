package tech.templar.features.command;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.Packet;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import lombok.Generated;
import net.minecraft.commands.CommandSource;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import org.apache.commons.compress.utils.Lists;
import tech.templar.features.command.impl.AltmanagerCommand;
import tech.templar.features.command.impl.BindCommand;
import tech.templar.features.command.impl.CfgCommand;
import tech.templar.features.command.impl.FriendCommand;
import tech.templar.features.command.impl.GpsCommand;
import tech.templar.features.command.impl.HelpCommand;
import tech.templar.features.command.impl.MacroCommand;
import tech.templar.features.command.impl.MacroguiCommand;
import tech.templar.features.command.impl.PilotCommand;
import tech.templar.features.command.impl.RctCommand;
import tech.templar.features.command.impl.StaffCommand;
import tech.templar.features.command.impl.ToggleCommand;
import tech.templar.features.command.impl.VclipCommand;

public class CommandManager implements Listener {
   public final List<CommandList> commandList = Lists.newArrayList();
   public final CommandDispatcher<CommandSource> commandDispatcher = new CommandDispatcher();
   public final BindCommand bindCommand = new BindCommand();
   public final MacroCommand macroCommand = new MacroCommand();
   public final MacroguiCommand macroGuiCommand = new MacroguiCommand();
   public final FriendCommand friendCommand = new FriendCommand();
   public final CfgCommand configCommand = new CfgCommand();
   public final StaffCommand staffCommand = new StaffCommand();
   public final ToggleCommand toggleCommand = new ToggleCommand();
   public final GpsCommand gpsCommand = new GpsCommand();
   public final PilotCommand pilotCommand = new PilotCommand();
   public final HelpCommand helpCommand = new HelpCommand();
   public final RctCommand rctCommand = new RctCommand();
   public final AltmanagerCommand altManagerCommand = new AltmanagerCommand();
   public final VclipCommand vClipCommand = new VclipCommand();

   public CommandManager() {
      List.of(
            this.bindCommand,
            this.macroCommand,
            this.macroGuiCommand,
            this.friendCommand,
            this.configCommand,
            this.staffCommand,
            this.toggleCommand,
            this.gpsCommand,
             this.pilotCommand,
            this.helpCommand,
            this.rctCommand,
            this.altManagerCommand,
            this.vClipCommand
         )
         .forEach(command -> {
            this.commandList.add(command);
            LiteralArgumentBuilder<CommandSource> builder = command.literal(command.getHeader().name());
            command.build(builder);
            this.commandDispatcher.register(builder);
         });
      EventBus.register(this);
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof Packet packetEvent && packetEvent.getPacket() instanceof ServerboundChatPacket packet && this.tryExecute(packet.message())) {
         packetEvent.cancel();
      }
   }

   public boolean tryExecute(String text) {
      if (text == null) {
         return false;
      }

      if (text.startsWith(".")) {
         String localText = text.substring(1).trim();
         if (localText.isEmpty()) {
            return true;
         }

         try {
            this.commandDispatcher.execute(localText, null);
         } catch (CommandSyntaxException commandSyntaxException) {
         }

         return true;
      } else {
         return false;
      }
   }

   @Generated
   public List<CommandList> getCommandList() {
      return this.commandList;
   }

   @Generated
   public CommandDispatcher<CommandSource> getCommandDispatcher() {
      return this.commandDispatcher;
   }

   @Generated
   public BindCommand getBindCommand() {
      return this.bindCommand;
   }

   @Generated
   public MacroCommand getMacroCommand() {
      return this.macroCommand;
   }

   @Generated
   public MacroguiCommand getMacroGuiCommand() {
      return this.macroGuiCommand;
   }

   @Generated
   public FriendCommand getFriendCommand() {
      return this.friendCommand;
   }

   @Generated
   public CfgCommand getConfigCommand() {
      return this.configCommand;
   }

   @Generated
   public StaffCommand getStaffCommand() {
      return this.staffCommand;
   }

   @Generated
   public ToggleCommand getToggleCommand() {
      return this.toggleCommand;
   }

   @Generated
   public GpsCommand getGpsCommand() {
      return this.gpsCommand;
   }

   @Generated
   public PilotCommand getPilotCommand() {
      return this.pilotCommand;
   }

   @Generated
   public HelpCommand getHelpCommand() {
      return this.helpCommand;
   }

   @Generated
   public RctCommand getRctCommand() {
      return this.rctCommand;
   }

   @Generated
   public AltmanagerCommand getAltManagerCommand() {
      return this.altManagerCommand;
   }

   @Generated
   public VclipCommand getVClipCommand() {
      return this.vClipCommand;
   }

}
