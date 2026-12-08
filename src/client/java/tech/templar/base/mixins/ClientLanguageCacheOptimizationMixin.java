package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import tech.templar.util.text.TextWrapCache;

@Mixin(ClientLanguage.class)
public abstract class ClientLanguageCacheOptimizationMixin {
   @Unique
   private final TextWrapCache templar$visualOrder = new TextWrapCache();

   @WrapMethod(method = "getVisualOrder")
   private FormattedCharSequence templar$reuseVisualOrder(FormattedText text, Operation<FormattedCharSequence> original) {
      if ((Class<?>)this.getClass() == ClientLanguage.class && RenderSystem.isOnRenderThread()) {
         FormattedText snapshot = this.templar$visualOrder.begin(text);
         if (snapshot == null) {
            return (FormattedCharSequence)original.call(new Object[]{text});
         }

         try {
            FormattedCharSequence hit = this.templar$visualOrder.find();
            return hit != null ? hit : this.templar$visualOrder.remember((FormattedCharSequence)original.call(new Object[]{snapshot}));
         } finally {
            this.templar$visualOrder.end();
         }
      } else {
         return (FormattedCharSequence)original.call(new Object[]{text});
      }
   }
}
