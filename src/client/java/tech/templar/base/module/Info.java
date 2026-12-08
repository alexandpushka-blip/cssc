package tech.templar.base.module;

import lombok.Generated;

public class Info {
   public final String name;
   public final String description;
   public final Category category;
   public String icon;

   public Info(String name, String description, Category category) {
      this.name = name;
      this.description = description;
      this.category = category;
   }

   public Info(String name, String description, Category category, String icon) {
      this.name = name;
      this.description = description;
      this.category = category;
      this.icon = icon;
   }

   public String displayName() {
      return tech.templar.util.text.ClientText.label(this.name);
   }

   public String displayDescription() {
      return tech.templar.util.text.ClientText.label(this.description);
   }

   public String name() {
      return this.name;
   }

   public String description() {
      return this.description;
   }

   public Category category() {
      return this.category;
   }

   public String icon() {
      return this.icon;
   }

   @Generated
   public String getName() {
      return this.name;
   }

   @Generated
   public String getDescription() {
      return this.description;
   }

   @Generated
   public Category getCategory() {
      return this.category;
   }

   @Generated
   public String getIcon() {
      return this.icon;
   }
}
