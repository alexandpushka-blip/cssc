package tech.templar.render;

import lombok.Generated;

public enum FontType {
   Plain(0),
   Bold(1),
   Italic(2);

   public final int id;

   @Generated
   FontType(final int id) {
      this.id = id;
   }
}
