package tech.templar.util.player;
import tech.templar.util.text.ClientText;
import tech.templar.auth.Account;
import tech.templar.auth.AuthException;
import tech.templar.auth.Session;
import tech.templar.world.Path;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.minecraft.UserApiService.UserProperties;
import com.mojang.authlib.yggdrasil.FriendsService;
import com.mojang.authlib.yggdrasil.ProfileResult;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import java.net.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lombok.Generated;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.gui.screens.social.RemoteFriendListUpdateHandler;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.telemetry.ClientTelemetryManager;
import tech.templar.base.mixins.IMinecraftAccessor;

public final class SwitchToOfflineUtil {
   public static boolean managedServices;

   public static void switchToOffline(String text) {
      UUID uUID = offlineUuid(text);
      net.minecraft.client.User user = new net.minecraft.client.User(text, uUID, "", Optional.empty(), Optional.empty());
      if (managedServices) {
         YggdrasilAuthenticationService yggdrasilAuthenticationService = YggdrasilAuthenticationService.createOffline(Proxy.NO_PROXY);
         install(
            new Session(
               user, UserApiService.OFFLINE, UserApiService.OFFLINE_PROPERTIES, new ProfileResult(new GameProfile(uUID, text)), yggdrasilAuthenticationService.createFriendsService("")
            ),
            false
         );
      } else {
         ((IMinecraftAccessor)Minecraft.getInstance()).crm$$$setUser(user);
      }
   }

   public static UUID offlineUuid(String name) {
      return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
   }

   public static Session prepareOnline(Account account) throws Exception {
      YggdrasilAuthenticationService yggdrasilAuthenticationService = new YggdrasilAuthenticationService(Proxy.NO_PROXY);
      UserApiService userApiService = yggdrasilAuthenticationService.createUserApiService(account.accessToken);
      UserProperties userProperties = userApiService.fetchProperties();
      ProfileResult profileResult = Minecraft.getInstance().services().sessionService().fetchProfile(account.uuid, true);
      if (profileResult != null && profileResult.profile().id().equals(account.uuid)) {
         net.minecraft.client.User user = new net.minecraft.client.User(account.name, account.uuid, account.accessToken, Optional.of(account.clientId), Optional.empty());
         return new Session(user, userApiService, userProperties, profileResult, yggdrasilAuthenticationService.createFriendsService(account.accessToken));
      } else {
         throw new AuthException(ClientText.label("Не удалось загрузить подтверждённый профиль Minecraft."));
      }
   }

   public static void switchToOnline(Session session) {
      Session localSession = session;
      if (Minecraft.getInstance().level != null) {
         String text = "\uf649\uf6a2\uf634\uf62f\uf633層\uf633\uf62e層\uf637\uf633\uf69b\uf62b層\uf636\uf630\uf69b\uf630\uf62f層\uf69c\uf637\uf630\uf638\uf635\uf634層\uf62b\uf631\uf631\uf62b\uf69a\uf638\uf699\uf62b海";
         int value = 471154354;
         String localText = foogei(text, value);
         IllegalStateException illegalStateException = new IllegalStateException(localText);
         throw illegalStateException;
      }

      Session session2 = localSession;
      boolean flag = true;
      install(session2, flag);
      managedServices = true;
   }

   public static void install(Session session, boolean flag) {
      Session localSession = session;
      boolean localFlag = flag;
      Minecraft localMinecraft = Minecraft.getInstance();
      IMinecraftAccessor iMinecraftAccessor = (IMinecraftAccessor)localMinecraft;
      Session session2;
      Minecraft minecraft2;
      IMinecraftAccessor localIMinecraftAccessor;
      ProfileKeyPairManager profileKeyPairManager;
      if (localFlag) {
         Session session3 = localSession;
         Minecraft minecraft3 = localMinecraft;
         IMinecraftAccessor iMinecraftAccessor2 = iMinecraftAccessor;
         UserApiService userApiService = session3.api;
         net.minecraft.client.User localUser = session3.user;
         java.nio.file.Path path = minecraft3.gameDirectory.toPath();
         ProfileKeyPairManager localProfileKeyPairManager = ProfileKeyPairManager.create(userApiService, localUser, path);
         session2 = session3;
         minecraft2 = minecraft3;
         localIMinecraftAccessor = iMinecraftAccessor2;
         profileKeyPairManager = localProfileKeyPairManager;
      } else {
         Session session4 = localSession;
         Minecraft minecraft4 = localMinecraft;
         IMinecraftAccessor iMinecraftAccessor3 = iMinecraftAccessor;
         ProfileKeyPairManager profileKeyPairManager2 = ProfileKeyPairManager.EMPTY_KEY_MANAGER;
         session2 = session4;
         minecraft2 = minecraft4;
         localIMinecraftAccessor = iMinecraftAccessor3;
         profileKeyPairManager = profileKeyPairManager2;
      }

      FriendsService friendsService = session2.friends;
      RemoteFriendListUpdateHandler remoteFriendListUpdateHandler = new RemoteFriendListUpdateHandler(friendsService, minecraft2);
      UserApiService localUserApiService = session2.api;
      FriendsService localFriendsService = session2.friends;
      PlayerSocialManager playerSocialManager = new PlayerSocialManager(minecraft2, localUserApiService, localFriendsService, remoteFriendListUpdateHandler);
      UserApiService userApiService2 = session2.api;
      net.minecraft.client.User user2 = session2.user;
      ClientTelemetryManager clientTelemetryManager = new ClientTelemetryManager(minecraft2, userApiService2, user2);
      ReportEnvironment reportEnvironment = ReportEnvironment.local();
      UserApiService userApiService3 = session2.api;
      ReportingContext reportingContext = ReportingContext.create(reportEnvironment, userApiService3);
      localIMinecraftAccessor.templar$getFriendHandler().close();
      minecraft2.getTelemetryManager().close();
      net.minecraft.client.User user3 = session2.user;
      localIMinecraftAccessor.crm$$$setUser(user3);
      CompletableFuture completableFuture = CompletableFuture.completedFuture(session2.profile);
      localIMinecraftAccessor.templar$setProfileFuture(completableFuture);
      UserApiService userApiService4 = session2.api;
      localIMinecraftAccessor.templar$setUserApiService(userApiService4);
      Session session5 = session2;
      IMinecraftAccessor iMinecraftAccessor4 = localIMinecraftAccessor;
      ProfileKeyPairManager profileKeyPairManager3 = profileKeyPairManager;
      RemoteFriendListUpdateHandler localRemoteFriendListUpdateHandler = remoteFriendListUpdateHandler;
      PlayerSocialManager localPlayerSocialManager = playerSocialManager;
      ClientTelemetryManager localClientTelemetryManager = clientTelemetryManager;
      ReportingContext localReportingContext = reportingContext;
      CompletableFuture localCompletableFuture = CompletableFuture.completedFuture(session5.properties);
      iMinecraftAccessor4.templar$setUserPropertiesFuture(localCompletableFuture);
      iMinecraftAccessor4.templar$setProfileKeyPairManager(profileKeyPairManager3);
      iMinecraftAccessor4.templar$setFriendHandler(localRemoteFriendListUpdateHandler);
      iMinecraftAccessor4.templar$setPlayerSocialManager(localPlayerSocialManager);
      iMinecraftAccessor4.templar$setTelemetryManager(localClientTelemetryManager);
      iMinecraftAccessor4.templar$setReportingContext(localReportingContext);
   }

   @Generated
   public SwitchToOfflineUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static String foogei(String text, int value) {
      char[] ch = new char[text.length()];

      for (int localValue = 0; localValue < ch.length; localValue++) {
         ch[localValue] = (char)(text.charAt(localValue) - 575906114 - 1574431482 + 462249431 - 681637940 - -776432368 ^ value);
      }

      return new String(ch);
   }
}
