package tech.templar.util.io;
import tech.templar.util.player.RichPresence;
import tech.templar.util.system.Handlers;

import com.sun.jna.Library;

public interface DiscordNative extends Library {
   void Discord_UpdateHandlers(Handlers handlers);

   void Discord_UpdatePresence(RichPresence richPresence);

   void Discord_Respond(String text, int value);

   void Discord_Register(String localText, String text2);

   void Discord_Shutdown();

   void Discord_UpdateConnection();

   void Discord_RegisterSteamGame(String text3, String text4);

   void Discord_RunCallbacks();

   void Discord_Initialize(String text5, Handlers localHandlers, boolean flag, String text6);

   void Discord_ClearPresence();
}
