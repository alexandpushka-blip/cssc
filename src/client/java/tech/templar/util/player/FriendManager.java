package tech.templar.util.player;
import tech.templar.world.Entity;

import java.util.ArrayList;
import java.util.List;
import lombok.Generated;

public class FriendManager {
   public final List<Friend> friends = new ArrayList<>();

   public void addFriend(String name) {
      if (!this.isFriend(name)) {
         this.friends.add(new Friend(name));
      }
   }

   public boolean removeFriend(String name) {
      return this.friends.removeIf(friend -> friend.getName().equalsIgnoreCase(name));
   }

   public boolean isFriend(net.minecraft.world.entity.Entity entity) {
      if (this.friends.isEmpty()) {
         return false;
      }

      String scoreboardName = entity.getScoreboardName();

      for (Friend friend : this.friends) {
         if (friend.getName().equalsIgnoreCase(scoreboardName)) {
            return true;
         }
      }

      return false;
   }

   public boolean isFriend(String name) {
      for (Friend friend : this.friends) {
         if (friend.getName().equalsIgnoreCase(name)) {
            return true;
         }
      }

      return false;
   }

   public void clearFriends() {
      this.friends.clear();
   }

   @Generated
   public List<Friend> getFriends() {
      return this.friends;
   }
}
