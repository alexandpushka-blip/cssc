package tech.templar.auth;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import lombok.Generated;

public class AltManager {
   public static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.ROOT);
   public static final Comparator<Alts> PINNED_FIRST = Comparator.comparing(alt -> !alt.isPinned());
   public final List<Alts> alts = new ArrayList<>();
   public String activeName = "";

   public Alts addAlt(String name) {
      String clean = name == null ? "" : name.trim();
      if (clean.isEmpty()) {
         return null;
      }

      for (Alts alt : this.alts) {
         if (alt.getName().equalsIgnoreCase(clean)) {
            return alt;
         }
      }

      Alts alt = new Alts(clean, LocalDateTime.now().format(DATE_FORMAT), false);
      this.alts.add(alt);
      return alt;
   }

   public void addAlt(Alts alt) {
      this.alts.add(alt);
   }

   public boolean removeAlt(Alts alt) {
      return this.alts.remove(alt);
   }

   public void clearAlts() {
      this.alts.clear();
   }

   public List<Alts> getSortedAlts() {
      List<Alts> sorted = new ArrayList<>(this.alts);
      sorted.sort(PINNED_FIRST);
      return sorted;
   }

   public void copySortedAlts(List<Alts> destination) {
      destination.clear();

      for (Alts alt : this.alts) {
         if (alt.isPinned()) {
            destination.add(alt);
         }
      }

      for (Alts alt : this.alts) {
         if (!alt.isPinned()) {
            destination.add(alt);
         }
      }
   }

   @Generated
   public List<Alts> getAlts() {
      return this.alts;
   }

   @Generated
   public String getActiveName() {
      return this.activeName;
   }

   @Generated
   public void setActiveName(String activeName) {
      this.activeName = activeName;
   }
}
