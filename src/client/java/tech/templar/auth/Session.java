package tech.templar.auth;
import tech.templar.util.player.User;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.minecraft.UserApiService.UserProperties;
import com.mojang.authlib.yggdrasil.FriendsService;
import com.mojang.authlib.yggdrasil.ProfileResult;

public final class Session {
   public final net.minecraft.client.User user;
   public final UserApiService api;
   public final UserProperties properties;
   public final ProfileResult profile;
   public final FriendsService friends;

   public Session(net.minecraft.client.User user, UserApiService api, UserProperties properties, ProfileResult profile, FriendsService friends) {
      this.user = user;
      this.api = api;
      this.properties = properties;
      this.profile = profile;
      this.friends = friends;
   }

   @Override
   public String toString() {
      return "OnlineSession[redacted]";
   }
}
