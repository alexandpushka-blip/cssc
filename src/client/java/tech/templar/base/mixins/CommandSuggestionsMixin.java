package tech.templar.base.mixins;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.CommandSuggestions.SuggestionsList;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.Templar;
import tech.templar.features.command.PrivateCommandFilter;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {
   @Shadow
   @Nullable
   private ParseResults<ClientSuggestionProvider> currentParse;
   @Shadow
   @Nullable
   private CompletableFuture<Suggestions> pendingSuggestions;
   @Shadow
   @Nullable
   private SuggestionsList suggestions;
   @Shadow
   private boolean keepSuggestions;
   @Shadow
   @Final
   private boolean commandsOnly;
   @Shadow
   @Final
   private boolean onlyShowIfCursorPastError;
   @Shadow
   @Final
   private EditBox input;
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   @Final
   private List<FormattedCharSequence> commandUsage;

   @Shadow
   public abstract void showSuggestions(boolean flag);

   @Shadow
   private static int getLastWordIndex(String text) {
      throw new AssertionError();
   }

   @Overwrite
   public void updateCommandInfo() {
      String command = this.input.getValue();
      if (PrivateCommandFilter.hidesSuggestions(command)) {
         this.currentParse = null;
         this.pendingSuggestions = Suggestions.empty();
         this.suggestions = null;
         this.keepSuggestions = false;
         this.input.setSuggestion(null);
         this.commandUsage.clear();
      } else {
         if (this.currentParse != null && !this.currentParse.getReader().getString().equals(command)) {
            this.currentParse = null;
         }

         if (!this.keepSuggestions) {
            this.input.setSuggestion(null);
            this.suggestions = null;
         }

         this.commandUsage.clear();
         StringReader reader = new StringReader(command);
         boolean startsWithSlash = reader.canRead() && reader.peek() == '/';
         if (startsWithSlash) {
            reader.skip();
         }

         int cursor = this.input.getCursorPosition();
         if (reader.canRead() && reader.peek() == '.') {
            reader.skip();
            CommandDispatcher<ClientSuggestionProvider> dispatcher = (CommandDispatcher<ClientSuggestionProvider>)(Object) Templar.getInstance().getCommandManager().getCommandDispatcher();
            if (this.currentParse == null) {
               this.currentParse = dispatcher.parse(reader, null);
            }

            int start = this.onlyShowIfCursorPastError ? reader.getCursor() : 1;
            if (cursor >= start && (this.suggestions == null || !this.keepSuggestions)) {
               this.pendingSuggestions = dispatcher.getCompletionSuggestions(this.currentParse, cursor);
               this.pendingSuggestions.thenRun(() -> {
                  if (this.pendingSuggestions.isDone()) {
                     this.showSuggestions(false);
                  }
               });
            }
         } else {
            boolean isCommand = this.commandsOnly || startsWithSlash;
            if (isCommand) {
               CommandDispatcher<ClientSuggestionProvider> dispatcher = this.minecraft.player.connection.getCommands();
               if (this.currentParse == null) {
                  this.currentParse = dispatcher.parse(reader, this.minecraft.player.connection.getSuggestionsProvider());
               }

               int start = this.onlyShowIfCursorPastError ? reader.getCursor() : 1;
               if (cursor >= start && (this.suggestions == null || !this.keepSuggestions)) {
                  this.pendingSuggestions = dispatcher.getCompletionSuggestions(this.currentParse, cursor);
                  this.pendingSuggestions.thenRun(() -> {
                     if (this.pendingSuggestions.isDone()) {
                        this.showSuggestions(false);
                     }
                  });
               }
            } else {
               String partial = command.substring(0, cursor);
               int start = getLastWordIndex(partial);
               Collection<String> suggestions = this.minecraft.player.connection.getSuggestionsProvider().getCustomTabSuggestions();
               SuggestionsBuilder builder = new SuggestionsBuilder(partial, start);
               String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);

               for (String suggestion : suggestions) {
                  if (suggestion.toLowerCase(Locale.ROOT).startsWith(remaining)) {
                     builder.suggest(suggestion);
                  }
               }

               this.pendingSuggestions = builder.buildFuture();
            }
         }
      }
   }

   @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
   private void templar$hidePrivateCommandSuggestions(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
      if (PrivateCommandFilter.hidesSuggestions(this.input.getValue())) {
         ci.cancel();
      }
   }
}
