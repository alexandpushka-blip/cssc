package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemUseAnimation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.At.Shift;
import tech.templar.features.module.visuals.ViewModel;
import tech.templar.world.TargetUtil;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.Templar;
import tech.templar.features.module.visuals.Hands;
import tech.templar.features.module.visuals.SwingAnimations;
import tech.templar.world.RotationResolver;

@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
   @Shadow
   @Final
   private Minecraft minecraft;
   @Unique
   private boolean templar$skipViewModelTransform;

   @Shadow
   private float mainHandHeight;

   @Shadow
   private float oMainHandHeight;

   @ModifyArg(
      method = "submitHandsWithItems",
      at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;", ordinal = 0),
      index = 0
   )
   private float templar$stabilizeHandPitchBob(float degrees) {
      return RotationResolver.isActive() ? 0.0F : degrees;
   }

   @ModifyArg(
      method = "submitHandsWithItems",
      at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;", ordinal = 1),
      index = 0
   )
   private float templar$stabilizeHandYawBob(float degrees) {
      return RotationResolver.isActive() ? 0.0F : degrees;
   }

   @Inject(method = "submitHandsWithItems", at = @At("HEAD"))
   private void templar$handsCaptureStart(
      float tickDelta,
      PoseStack poseStack,
      SubmitNodeCollector submitNodeCollector,
      LocalPlayer player,
      int packedLight,
      CallbackInfo ci
   ) {
      Hands hands = this.templar$handsModule();
      if (hands != null && !TargetUtil.isCapturing()) {
         hands.startCapture();
      }
   }

   @WrapOperation(
      method = "submitArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V"
      )
   )
   private void templar$swingEquipTransform(
      ItemInHandRenderer renderer, PoseStack poseStack, HumanoidArm arm, float equipProgress, Operation<Void> original,
      AbstractClientPlayer player, float tickProgress, float pitch, InteractionHand hand, float swingProgress,
      ItemStack item, float renderedEquipProgress, PoseStack matrices, SubmitNodeCollector collector, int light
   ) {
      if (!this.templar$shouldOverrideSwing(SwingAnimations.getInstance(), player, hand, item)) {
         original.call(renderer, poseStack, arm, equipProgress);
      }
   }

   @WrapOperation(
      method = "submitArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;swingArm(FLcom/mojang/blaze3d/vertex/PoseStack;ILnet/minecraft/world/entity/HumanoidArm;)V"
      )
   )
   private void templar$swingAttackTransform(
      ItemInHandRenderer renderer, float swingProgress, PoseStack poseStack, int side, HumanoidArm arm,
      Operation<Void> original, AbstractClientPlayer player, float tickProgress, float pitch, InteractionHand hand,
      float renderedSwingProgress, ItemStack item, float equipProgress, PoseStack matrices,
      SubmitNodeCollector collector, int light
   ) {
      SwingAnimations animations = SwingAnimations.getInstance();
      if (this.templar$shouldOverrideSwing(animations, player, hand, item)) {
         animations.renderSwordAnimation(poseStack, swingProgress, equipProgress, arm,
            tickProgress, this.oMainHandHeight, this.mainHandHeight);
      } else {
         original.call(renderer, swingProgress, poseStack, side, arm);
      }
   }

   @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = Shift.AFTER))
   private void templar$applyViewModelOffset(
      AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand, float swingProgress,
      ItemStack stack, float equippedProgress, PoseStack poseStack, SubmitNodeCollector collector, int combinedLight, CallbackInfo ci
   ) {
      this.templar$skipViewModelTransform = this.templar$isEatDrinkUse(player, hand, stack);
      if (!this.templar$skipViewModelTransform) {
         ViewModel viewModel = Templar.getInstance().getModuleManager().find(ViewModel.class);
         if (viewModel != null) {
            viewModel.applyOffset(poseStack, hand);
            if (stack.isEmpty()) {
               viewModel.applyEmptyHandScaleAlignment(poseStack, hand, swingProgress);
            } else {
               viewModel.applyHeldItemScaleAlignment(poseStack, hand);
            }
         }
      }
   }

   @Inject(method = "submitArmWithItem", at = @At("RETURN"))
   private void templar$finishSharedViewModelTransform(
      AbstractClientPlayer player, float partialTicks, float pitch, InteractionHand hand, float swingProgress,
      ItemStack stack, float equippedProgress, PoseStack poseStack, SubmitNodeCollector collector, int combinedLight, CallbackInfo ci
   ) {
      this.templar$skipViewModelTransform = false;
   }

   @WrapOperation(
      method = "submitArmWithItem",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"
      )
   )
   private void templar$scaleViewModelItem(
      ItemInHandRenderer renderer, LivingEntity entity, ItemStack stack, ItemDisplayContext context,
      PoseStack poseStack, SubmitNodeCollector collector, int light, Operation<Void> original
   ) {
      if (this.templar$skipViewModelTransform) {
         original.call(renderer, entity, stack, context, poseStack, collector, light);
      } else {
         ViewModel viewModel = Templar.getInstance().getModuleManager().find(ViewModel.class);
         InteractionHand hand = this.templar$handForContext(entity, context);
         if (viewModel != null && hand != null) {
            poseStack.pushPose();
            try {
               viewModel.applyScale(poseStack, hand);
               original.call(renderer, entity, stack, context, poseStack, collector, light);
            } finally {
               poseStack.popPose();
            }
         } else {
            original.call(renderer, entity, stack, context, poseStack, collector, light);
         }
      }
   }

   @WrapOperation(
      method = "renderPlayerArm",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/entity/player/AvatarRenderer;renderRightHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;Z)V"
      )
   )
   private void templar$scaleViewModelRightArm(
      AvatarRenderer<?> renderer, PoseStack poseStack, SubmitNodeCollector collector, int light, Identifier skin,
      boolean sleeve, Operation<Void> original, @Local(argsOnly = true) HumanoidArm arm
   ) {
      this.templar$renderScaledArm(renderer, poseStack, collector, light, skin, sleeve, arm, original);
   }

   @WrapOperation(
      method = "renderPlayerArm",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/entity/player/AvatarRenderer;renderLeftHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;Z)V"
      )
   )
   private void templar$scaleViewModelLeftArm(
      AvatarRenderer<?> renderer, PoseStack poseStack, SubmitNodeCollector collector, int light, Identifier skin,
      boolean sleeve, Operation<Void> original, @Local(argsOnly = true) HumanoidArm arm
   ) {
      this.templar$renderScaledArm(renderer, poseStack, collector, light, skin, sleeve, arm, original);
   }

   @Unique
   private void templar$renderScaledArm(
      AvatarRenderer<?> renderer, PoseStack poseStack, SubmitNodeCollector collector, int light, Identifier skin,
      boolean sleeve, HumanoidArm arm, Operation<Void> original
   ) {
      if (this.templar$skipViewModelTransform) {
         original.call(renderer, poseStack, collector, light, skin, sleeve);
      } else {
         InteractionHand hand = this.minecraft.player != null && arm == this.minecraft.player.getMainArm()
            ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
         ViewModel viewModel = Templar.getInstance().getModuleManager().find(ViewModel.class);
         poseStack.pushPose();
         try {
            if (viewModel != null) {
               viewModel.applyScale(poseStack, hand);
            }
            original.call(renderer, poseStack, collector, light, skin, sleeve);
         } finally {
            poseStack.popPose();
         }
      }
   }

   @Unique
   private InteractionHand templar$handForContext(LivingEntity entity, ItemDisplayContext context) {
      HumanoidArm renderedArm;
      if (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND) {
         renderedArm = HumanoidArm.RIGHT;
      } else if (context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
         renderedArm = HumanoidArm.LEFT;
      } else {
         return null;
      }
      return renderedArm == entity.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
   }

   @Unique
   private boolean templar$isEatDrinkUse(AbstractClientPlayer player, InteractionHand hand, ItemStack stack) {
      if (player.isUsingItem() && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == hand) {
         ItemUseAnimation animation = stack.getUseAnimation();
         return animation == ItemUseAnimation.EAT || animation == ItemUseAnimation.DRINK;
      }
      return false;
   }

   @Unique
   private boolean templar$shouldOverrideSwing(
      SwingAnimations animations, AbstractClientPlayer player, InteractionHand hand, ItemStack item
   ) {
      return animations != null
         && animations.shouldOverrideVanilla()
         && hand == InteractionHand.MAIN_HAND
         && !item.isEmpty()
         && !item.has(DataComponents.MAP_ID)
         && !item.is(Items.CROSSBOW)
         && !player.isScoping()
         && !player.isAutoSpinAttack()
         && !(player.isUsingItem() && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == hand)
         && item.getSwingAnimation().type() == SwingAnimationType.WHACK;
   }

   @Unique
   private Hands templar$handsModule() {
      Templar client = Templar.getInstance();
      if (client == null || client.getModuleManager() == null) {
         return null;
      }

      return client.getModuleManager().find(Hands.class);
   }
}
