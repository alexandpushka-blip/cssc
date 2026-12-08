package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import tech.templar.util.text.TextLayoutCache;
import tech.templar.util.text.PreparedTextAccess;
import tech.templar.util.system.Probe;
import tech.templar.util.cache.Stable;
import tech.templar.util.text.Widths;

@Mixin(Font.class)
public abstract class FontWidthCacheMixin implements PreparedTextAccess {
   @Unique
   private final Widths templar$widths = new Widths();
   @Unique
   private final TextLayoutCache<Integer> templar$styledWidths = new TextLayoutCache<>();
   @Unique
   private final TextLayoutCache<PreparedText> templar$guiText = new TextLayoutCache<>();
   @Unique
   private final TextLayoutCache<PreparedText> templar$worldText = new TextLayoutCache<>();

   @Override
   public TextLayoutCache<PreparedText> templar$preparedGuiText() {
      return this.templar$guiText;
   }

   @Override
   public TextLayoutCache<PreparedText> templar$preparedWorldText() {
      return this.templar$worldText;
   }

   @WrapMethod(method = "width(Lnet/minecraft/network/chat/FormattedText;)I")
   private int templar$cachedStyledWidth(FormattedText text, Operation<Integer> original) {
      if ((Class<?>)this.getClass() != Font.class) {
         return (Integer)original.call(new Object[]{text});
      }

      Probe probe = this.templar$styledWidths.begin();
      if (probe == null) {
         return (Integer)original.call(new Object[]{text});
      }

      try {
         probe.capture(text);
         Integer hit = this.templar$styledWidths.find(0L, 0L, 0);
         if (hit != null) {
            return hit;
         }

         int width = ((Font)(Object)this).width(probe);
         this.templar$styledWidths.remember(0L, 0L, 0, width);
         return width;
      } finally {
         this.templar$styledWidths.end();
      }
   }

   @WrapMethod(method = "width(Lnet/minecraft/util/FormattedCharSequence;)I")
   private int templar$cachedSequenceWidth(FormattedCharSequence text, Operation<Integer> original) {
      if ((Class<?>)this.getClass() != Font.class) {
         return (Integer)original.call(new Object[]{text});
      }

      Stable stable = text instanceof Stable snapshot ? snapshot : null;
      if (stable != null) {
         Integer hit = this.templar$styledWidths.findStable(stable, 0L, 0L, 0);
         if (hit != null) {
            return hit;
         }
      }

      Probe probe = this.templar$styledWidths.begin();
      if (probe == null) {
         return (Integer)original.call(new Object[]{text});
      }

      try {
         probe.capture(text);
         Integer hit = this.templar$styledWidths.find(0L, 0L, 0, stable);
         if (hit != null) {
            return hit;
         }

         int width = (Integer)original.call(new Object[]{probe});
         this.templar$styledWidths.remember(0L, 0L, 0, width, stable);
         return width;
      } finally {
         this.templar$styledWidths.end();
      }
   }

   @WrapMethod(method = "width(Ljava/lang/String;)I")
   private int templar$cachedWidth(String text, Operation<Integer> original) {
      float cached = this.templar$widths.get(text);
      if (!Float.isNaN(cached)) {
         return (int)cached;
      }

      int width = (Integer)original.call(new Object[]{text});
      this.templar$widths.put(text, width);
      return width;
   }
}
