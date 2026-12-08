package tech.templar.util.world;

public record Identity(String login, int uid) {

   public String uidText() {
      return this.uid >= 0 ? Integer.toString(this.uid) : "--";
   }

   public String watermarkText() {
      return this.login;
   }

   public String discordText() {
      return "Name: " + this.login + " | Uid: " + this.uidText();
   }
}
