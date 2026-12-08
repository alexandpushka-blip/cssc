package tech.templar.base.mixins;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.minecraft.UserApiService.UserProperties;
import com.mojang.authlib.yggdrasil.ProfileResult;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface IMinecraftAccessor {
   @Mutable
   @Accessor("user")
   void crm$$$setUser(User user);

   @Mutable
   @Accessor("profileFuture")
   void templar$setProfileFuture(CompletableFuture<ProfileResult> completableFuture);

   @Mutable
   @Accessor("userApiService")
   void templar$setUserApiService(UserApiService userApiService);

   @Mutable
   @Accessor("userPropertiesFuture")
   void templar$setUserPropertiesFuture(CompletableFuture<UserProperties> localCompletableFuture);

   @Mutable
   @Accessor("profileKeyPairManager")
   void templar$setProfileKeyPairManager(ProfileKeyPairManager profileKeyPairManager);

   @Mutable
   @Accessor("playerSocialManager")
   void templar$setPlayerSocialManager(PlayerSocialManager playerSocialManager);

   @Accessor("remoteFriendListUpdateHandler")
   RemoteFriendListUpdateHandler templar$getFriendHandler();

   @Mutable
   @Accessor("remoteFriendListUpdateHandler")
   void templar$setFriendHandler(RemoteFriendListUpdateHandler remoteFriendListUpdateHandler);

   @Mutable
   @Accessor("telemetryManager")
   void templar$setTelemetryManager(ClientTelemetryManager clientTelemetryManager);

   @Accessor("reportingContext")
   void templar$setReportingContext(ReportingContext reportingContext);

   @Accessor("rightClickDelay")
   void templar$setRightClickDelay(int value);

   @Accessor("hitResult")
   void templar$setHitResult(HitResult hitResult);

   @Invoker("continueAttack")
   void templar$continueAttack(boolean flag);

   @Invoker("startAttack")
   boolean templar$startAttack();
}
