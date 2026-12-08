package tech.templar.util.script;
import tech.templar.base.setting.ActionType;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.GetBindEvent;
import tech.templar.render.BlurAware;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;
import lombok.Generated;

public class MacroManager implements Listener, BlurAware {
   public final ConcurrentLinkedQueue<Macro> macros = new ConcurrentLinkedQueue<>();

   public MacroManager() {
      EventBus.register(this);
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof GetBindEvent e) {
         if (mc.player == null || e.getBind().getActionType() == ActionType.HOLD || mc.gui.screen() != null) {
            return;
         }

         for (Macro macro : this.macros) {
            if (!macro.isGuiOnly() && macro.getKey() == e.getBind().getKey()) {
               if (macro.getMessage().startsWith("/")) {
                  mc.player.connection.sendCommand(macro.getMessage().substring(1));
               } else {
                  mc.player.connection.sendChat(macro.getMessage());
               }
            }
         }
      }
   }

   public void addMacro(String name, String message, int key) {
      this.macros.add(new Macro(name, message, key));
   }

   public void addMacro(String name, String message, int key, boolean guiOnly) {
      Macro macro = new Macro(name, message, key);
      macro.setGuiOnly(guiOnly);
      this.macros.add(macro);
   }

   public void run(Macro macro) {
      if (mc.player != null && macro != null) {
         String message = macro.getMessage();
         if (message.startsWith("/")) {
            mc.player.connection.sendCommand(message.substring(1));
         } else {
            mc.player.connection.sendChat(message);
         }
      }
   }

   public boolean removeMacro(String name) {
      return this.macros.removeIf(macro -> macro.getName().equalsIgnoreCase(name));
   }

   public boolean removeMacro(Macro macro) {
      return this.macros.remove(macro);
   }

   public List<Macro> snapshot() {
      return new ArrayList<>(this.macros);
   }

   public void moveMacro(int from, int to) {
      List<Macro> list = new ArrayList<>(this.macros);
      if (from >= 0 && from < list.size() && to >= 0 && to < list.size() && from != to) {
         Macro moved = list.remove(from);
         list.add(to, moved);
         this.macros.clear();
         this.macros.addAll(list);
      }
   }

   public Optional<Macro> getMacro(String name) {
      for (Macro macro : this.macros) {
         if (macro.getName().equalsIgnoreCase(name)) {
            return Optional.of(macro);
         }
      }

      return Optional.empty();
   }

   public void clearMacros() {
      this.macros.clear();
   }

   @Generated
   public ConcurrentLinkedQueue<Macro> getMacros() {
      return this.macros;
   }
}
