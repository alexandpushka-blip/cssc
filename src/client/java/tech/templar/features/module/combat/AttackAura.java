package tech.templar.features.module.combat;

import lombok.Generated;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import tech.templar.Templar;
import tech.templar.world.AttackPerperator;
import tech.templar.util.math.CalculateFovUtil;
import tech.templar.base.module.Category;
import tech.templar.base.event.UpdateEvent;
import tech.templar.base.event.PostMotionEvent;
import tech.templar.base.module.ClickType;
import tech.templar.base.setting.ColorMode;
import tech.templar.util.world.ElytraActiveUtil;
import tech.templar.base.event.Event;
import tech.templar.util.math.GetFixRotateUtil;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.event.Move;
import tech.templar.world.RangeTargetFinder;
import tech.templar.world.Rotation;
import tech.templar.world.RotationBuilder;
import tech.templar.world.RotationHandler;
import tech.templar.world.RotationResolver;
import tech.templar.world.Simulated;
import tech.templar.base.setting.Size;
import tech.templar.base.event.SkipEvent;
import tech.templar.world.SpaceOnlyAttackPerperator;
import tech.templar.world.TargetFinder;
import tech.templar.base.setting.Targets;
import tech.templar.util.player.MoveCorrection;

@ModuleInfo(name = "AttackAura", category = Category.Combat)
public class AttackAura extends Module {
   public final Targets targets = new Targets("Цели")
      .values(
         new Glow("Игроки").defaultValue(true),
         new Glow("Голые").defaultValue(true),
         new Glow("Животные").defaultValue(false),
         new Glow("Мобы").defaultValue(false)
      );
   public final Size range = new Size("Дистанция атаки").mmi(2.5F, 6.0F, 0.1F).defaultValue(3.0F);
   public final Size preRange = new Size("Дистанция наводки").mmi(0.0F, 3.0F, 0.1F).defaultValue(1.0F);
   /** Коррекция движения: «Свободная» — идём по камере, «Таргет» — по наводке на цель. */
   public final ColorMode correction = new ColorMode("Коррекция движения")
      .defaultValue(MoveCorrection.FREE)
      .values(MoveCorrection.FREE, MoveCorrection.TARGET);
   public final Targets options = new Targets("Опции")
      .values(
         new Glow("Только криты").defaultValue(true),
         new Glow("Умные криты").defaultValue(true),
         new Glow("Только с пробелом").defaultValue(false),
         new Glow("Не бить если ешь").defaultValue(true),
         new Glow("Проверка на наводку").defaultValue(true),
         new Glow("Бить через стены").defaultValue(true),
         new Glow("Показать наводку").defaultValue(true)
      );
   public final AttackPerperator attackPerperator = new SpaceOnlyAttackPerperator()
      .fov(() -> 360.0)
      .range(this.range::getValue)
      .attackIfEat(() -> this.options.isEnabled("Не бить если ешь"))
      .tpsSync(() -> false)
      .onlyCrits(() -> this.options.isEnabled("Только криты"))
      .smartCrits(() -> this.options.isEnabled("Умные криты"))
      .spaceOnly(() -> this.options.isEnabled("Только криты") && this.options.isEnabled("Только с пробелом"))
      .clickType(() -> ClickType.v1_9)
      .randomizeClicks(() -> false)
      .attackThroughWalls(() -> this.options.isEnabled("Бить через стены"))
      .raycast(() -> this.options.isEnabled("Проверка на наводку"));
   public final TargetFinder targetFinder = new RangeTargetFinder()
      .range(() -> this.range.getValue() + this.preRange.getValue())
      .elytraRange(() -> 60.0)
      .saveCurrentTarget(() -> true)
      .filterEntities(
         Player.class,
         p -> p.getArmorValue() != 0 && this.targets.isEnabled("Игроки") && !Templar.getInstance().getFriendManager().isFriend(p.getScoreboardName()),
         3
      )
      .filterEntities(
         Player.class,
         p -> p.getArmorValue() == 0 && this.targets.isEnabled("Голые") && !Templar.getInstance().getFriendManager().isFriend(p.getScoreboardName()),
         3
      )
      .filterEntities(Mob.class, e -> this.targets.isEnabled("Мобы") && !(e instanceof Villager), 2)
      .filterEntities(Animal.class, animal -> this.targets.isEnabled("Животные"), 1)
      .elytraHighPriority(() -> false);
   public int lastSlot = -1;

   @Override
   public void onEvent(Event event) {
      if (mc.player != null) {
         if (event instanceof PostMotionEvent
            && mc.player.hasEffect(MobEffects.SLOW_FALLING)
            && this.targetFinder.getTarget() != null) {
            this.attackPerperator.setTarget(this.targetFinder.getTarget());
            this.attackPerperator.setFoundedTicks(this.targetFinder.getFoundedTicks());
            this.attackPerperator.handleAttack();
         }

         if (event instanceof SkipEvent
            && (
               !mc.player.hasEffect(MobEffects.SLOW_FALLING)
                  || this.targetFinder.getTarget() == null
            )) {
            LivingEntity target = this.targetFinder.findTarget();
            if (target != null) {
               this.attackPerperator.setTarget(target);
               this.attackPerperator.setFoundedTicks(this.targetFinder.getFoundedTicks());
               this.handleVanillaRotation(target);
               this.attackPerperator.handleAttack();
            } else {
               this.attackPerperator.setTarget(null);
            }

            this.targetFinder.updateTicks();
         }

         if (event instanceof Move input) {
            this.handleInput(input);
         }

         if (event instanceof UpdateEvent) {
            LivingEntity target = this.targetFinder.getTarget();
            if (target != null) {
               this.handleVanillaRotation(target);
            }
         }
      }
   }

   public void handleInput(Move e) {
      if (mc.player.isInLava() && this.attackPerperator.getCooldownTicks() <= 1) {
         e.setJump(false);
      }

      // Коррекция движения — в миксинах: «Свободная» пересчитывает ввод в систему
      // камеры (KeyboardInputMixin), «Таргет» считает скорость от yaw наводки
      // (EntityMixin). См. tech.templar.util.player.MoveCorrection.
   }

   public void handleVanillaRotation(LivingEntity target) {
      Rotation rot = CalculateFovUtil.calculate(target.getBoundingBox().getCenter().add(0.0, 0.15F, 0.0));
      // The builder clamps the shortest yaw path, applies a real per-tick speed
      // and quantizes the mouse delta without the old modulo jump at -180/180.
      RotationBuilder.to(rot)
         .owner(this)
         .speed(42.0F, 34.0F)
         .returnSpeed(180.0F)
         .timeout(2)
         .priority(99)
         .silent()
         .mouseStep()
         .apply();
   }

   @Override
   public void onEnable() {
      super.onEnable();
      if (!this.correction.is(MoveCorrection.FREE) && !this.correction.is(MoveCorrection.TARGET)) {
         this.correction.setValue(MoveCorrection.FREE);
      }
      this.attackPerperator.setTarget(null);
      this.targetFinder.setTarget(null);
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.attackPerperator.setTarget(null);
      this.targetFinder.setTarget(null);
   }

   @Generated
   public Targets getTargets() {
      return this.targets;
   }

   @Generated
   public ColorMode getCorrection() {
      return this.correction;
   }

   @Generated
   public AttackPerperator getAttackPerperator() {
      return this.attackPerperator;
   }

   @Generated
   public TargetFinder getTargetFinder() {
      return this.targetFinder;
   }
}
