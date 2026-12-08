package tech.templar.auth;

import lombok.Generated;

public class Alts {
   public final String name;
   public final String date;
   public final String key;
   public boolean pinned;
   public String lastServer = "";
   public boolean microsoft;
   public String microsoftId = "";

   public Alts(String name, String date, boolean pinned) {
      this.name = name;
      this.date = date;
      this.key = name + "|" + date;
      this.pinned = pinned;
   }

   public String key() {
      return this.key;
   }

   @Generated
   public String getName() {
      return this.name;
   }

   @Generated
   public String getDate() {
      return this.date;
   }

   @Generated
   public String getKey() {
      return this.key;
   }

   @Generated
   public boolean isPinned() {
      return this.pinned;
   }

   @Generated
   public String getLastServer() {
      return this.lastServer;
   }

   @Generated
   public boolean isMicrosoft() {
      return this.microsoft;
   }

   @Generated
   public String getMicrosoftId() {
      return this.microsoftId;
   }

   @Generated
   public void setPinned(boolean pinned) {
      this.pinned = pinned;
   }

   @Generated
   public void setLastServer(String lastServer) {
      this.lastServer = lastServer;
   }

   @Generated
   public void setMicrosoft(boolean microsoft) {
      this.microsoft = microsoft;
   }

   @Generated
   public void setMicrosoftId(String microsoftId) {
      this.microsoftId = microsoftId;
   }
}
