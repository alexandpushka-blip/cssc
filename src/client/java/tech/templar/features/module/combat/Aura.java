package tech.templar.features.module.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.base.event.Attack;
import tech.templar.base.event.Event;
import tech.templar.base.event.Move;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.UpdateEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Multipoints;
import tech.templar.base.setting.Size;
import tech.templar.base.setting.Targets;
import tech.templar.util.math.CalculateFovUtil;
import tech.templar.util.math.GetNearestPointUtil;
import tech.templar.util.player.MoveCorrection;
import tech.templar.util.world.BasicThrowUtil;
import tech.templar.world.DidRayTraceHitUtil;
import tech.templar.util.world.IsInWebUtil;
import tech.templar.world.Rotation;
import tech.templar.world.RotationBuilder;
import tech.templar.world.RotationHandler;
import tech.templar.world.RotationResolver;
import tech.templar.world.SmoothRotationJitter;
import tech.templar.world.BuilderRotationDynamics;
import tech.templar.world.BuilderAimControl;
import tech.templar.world.MultipointSelector;
import tech.templar.world.BuilderOvershoot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static net.minecraft.util.Mth.wrapDegrees;

/**
 * AttackAura — порт модуля из wonderful (1.21.4).
 *
 * <p>Перенесено «как там»:
 * <ul>
 *   <li>таргеты (Игроки/Голые/Невидимки/Мирные/Мобы) и приоритеты выбора;</li>
 *   <li>ротации «Smooth» (плавно в точку 0.6 высоты), «Snap» (snap-удар через очередь
 *       на следующий тик с проверкой готовности наводки), «NoRotate» (тело держится
 *       на свободном обзоре);</li>
 *   <li>«Умные криты», водные криты, набор исключений {@link #cannotPerformCrit()};</li>
 *   <li>сброс спринта, «Не бить когда ешь», отжимание и ломание щита, проверка
 *       наведения, «Бить через стены», обход RW-стен (ломание блока пакетом,
 *       snap вниз);</li>
 *   <li>коррекция «Свободная / Сфокусированная» и профиль Builder «Mouse»
 *       используют обработку WASD и плавные шаги мыши из source-26.3.</li>
 * </ul>
 *
 * <p>Не перенесено (зависят от клиент-специфичных систем wonderful):
 * ротации «Data», «Sloth», «WellMine», «Test», «WhiteRise»
 * и TPS-синхронизация кулдауна.
 */
@ModuleInfo(name = "AttackAura", category = Category.Combat, desc = "Автоматически наводится и бьёт таргета")
public class Aura extends Module {
   private static final int WATER_CRIT_INTENT_TICKS = 8;
   private static final int WATER_CRIT_CONTACT_TICKS = 10;
   private static final double WATER_CRIT_MIN_UPWARD_VELOCITY = 0.05;

   private static int lastWaterContactTick = Integer.MIN_VALUE;
   private static int lastWaterCritIntentTick = Integer.MIN_VALUE;

   public final ColorMode rotationType = new ColorMode("Ротация") {
      @Override
      public void setValue(String value) {
         super.setValue("Smooth".equalsIgnoreCase(value) || "Snap".equalsIgnoreCase(value)
            || "NoRotate".equalsIgnoreCase(value) || "Builder".equalsIgnoreCase(value) ? value : "Smooth");
      }
   }
       .defaultValue("Smooth")
       .values("Smooth", "Snap", "NoRotate", "Builder");
   public final ColorMode builderProfile = new ColorMode("Профиль Builder")
       .defaultValue("Mouse")
       .values("Mouse", "Linear", "EaseOut", "EaseIn", "EaseInOut", "Cubic", "Quintic",
          "Exponential", "Circular", "Logarithmic", "Critical", "Smooth", "Spring", "Adaptive", "Sine")
       .setVisible(this::isBuilderRotation);
   public final Glow builderUseMultipoints = new Glow("Мультипоинты")
      .defaultValue(false).setVisible(this::isBuilderRotation);
    public final Multipoints builderPoints = new Multipoints("Точки наводки")
       .setVisible(() -> this.isBuilderRotation() && this.builderUseMultipoints.getValue());
    public final Size builderMultipointInterval = new Size("Интервал мультипоинтов")
       .mmi(100.0F, 3000.0F, 50.0F).defaultValue(500.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderUseMultipoints.getValue());
    public final ColorMode builderAimPoint = new ColorMode("Точка наводки")
       .values("Высота", "Центр", "Ближайшая", "Голова", "Грудь", "Ноги", "Случайная").defaultValue("Высота")
       .setVisible(() -> this.isBuilderRotation() && !this.builderUseMultipoints.getValue());
    public final Size builderRandomAimInterval = new Size("Интервал случайной точки")
       .mmi(100.0F, 3000.0F, 50.0F).defaultValue(500.0F)
       .setVisible(() -> this.isBuilderRotation() && !this.builderUseMultipoints.getValue() && this.builderAimPoint.is("Случайная"));
    public final Size builderRandomAimInset = new Size("Отступ от края хитбокса %")
       .mmi(0.0F, 40.0F, 1.0F).defaultValue(8.0F)
       .setVisible(() -> this.isBuilderRotation() && !this.builderUseMultipoints.getValue() && this.builderAimPoint.is("Случайная"));
    public final Glow builderSmoothAimPoint = new Glow("Плавная точка наводки")
       .defaultValue(true).setVisible(this::isBuilderRotation);
    public final Glow builderAimPointVariation = new Glow("Смена точки наведения")
       .defaultValue(false).setVisible(this::isBuilderRotation);
    public final Size builderAimPointVariationStrength = new Size("Разброс точки %")
       .mmi(0.0F, 100.0F, 1.0F).defaultValue(25.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderAimPointVariation.getValue());
    public final Size builderAimPointVariationInterval = new Size("Интервал смены точки")
       .mmi(100.0F, 2000.0F, 50.0F).defaultValue(450.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderAimPointVariation.getValue());
    public final Size builderAimPointSmoothness = new Size("Плавность точки")
      .mmi(0.02F, 0.5F, 0.01F).defaultValue(0.1F)
      .setVisible(() -> this.isBuilderRotation() && this.builderSmoothAimPoint.getValue());
   public final Glow builderReaction = new Glow("Реакция на цель")
      .defaultValue(false).setVisible(this::isBuilderRotation);
   public final Size builderReactionMin = new Size("Мин. реакция")
      .mmi(0.0F, 500.0F, 10.0F).defaultValue(80.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderReaction.getValue());
   public final Size builderReactionMax = new Size("Макс. реакция")
      .mmi(0.0F, 500.0F, 10.0F).defaultValue(160.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderReaction.getValue());
   public final Size builderYawSpeed = new Size("Скорость yaw")
      .mmi(1.0F, 180.0F, 0.5F).defaultValue(48.0F).setVisible(this::isBuilderRotation);
    public final Size builderPitchSpeed = new Size("Скорость pitch")
       .mmi(1.0F, 180.0F, 0.5F).defaultValue(36.0F).setVisible(this::isBuilderRotation);
    public final Size builderYawSpeedScale = new Size("Множитель yaw %")
       .mmi(10.0F, 300.0F, 5.0F).defaultValue(100.0F).setVisible(this::isBuilderRotation);
    public final Size builderPitchSpeedScale = new Size("Множитель pitch %")
       .mmi(10.0F, 300.0F, 5.0F).defaultValue(100.0F).setVisible(this::isBuilderRotation);
    public final Glow builderIndependentAxisDynamics = new Glow("Раздельная динамика осей")
       .defaultValue(false).setVisible(this::isBuilderRotation);
    public final Size builderYawAcceleration = new Size("Ускорение yaw")
       .mmi(0.5F, 180.0F, 0.5F).defaultValue(14.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderIndependentAxisDynamics.getValue());
    public final Size builderPitchAcceleration = new Size("Ускорение pitch")
       .mmi(0.5F, 180.0F, 0.5F).defaultValue(14.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderIndependentAxisDynamics.getValue());
    public final Size builderYawDeceleration = new Size("Торможение yaw")
       .mmi(0.5F, 180.0F, 0.5F).defaultValue(20.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderIndependentAxisDynamics.getValue());
    public final Size builderPitchDeceleration = new Size("Торможение pitch")
       .mmi(0.5F, 180.0F, 0.5F).defaultValue(20.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderIndependentAxisDynamics.getValue());
   public final Glow builderRandomSpeed = new Glow("Случайная скорость")
      .defaultValue(true).setVisible(this::isBuilderRotation);
    public final Size builderRandomSpeedMin = new Size("Мин. скорость %")
       .mmi(10.0F, 300.0F, 1.0F).defaultValue(80.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderRandomSpeed.getValue());
    public final Size builderRandomSpeedMax = new Size("Макс. скорость %")
       .mmi(10.0F, 300.0F, 1.0F).defaultValue(110.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderRandomSpeed.getValue());
    public final Size builderRandomIntervalMin = new Size("Мин. интервал скорости")
       .mmi(50.0F, 5000.0F, 50.0F).defaultValue(300.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderRandomSpeed.getValue());
    public final Size builderRandomIntervalMax = new Size("Макс. интервал скорости")
       .mmi(50.0F, 5000.0F, 50.0F).defaultValue(800.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderRandomSpeed.getValue());
    public final Size builderRandomSpeedSmoothness = new Size("Плавность скорости")
       .mmi(0.02F, 2.0F, 0.02F).defaultValue(0.25F)
      .setVisible(() -> this.isBuilderRotation() && this.builderRandomSpeed.getValue());
   public final Glow builderRandomSpeedAxes = new Glow("Раздельный рандом")
      .defaultValue(true).setVisible(() -> this.isBuilderRotation() && this.builderRandomSpeed.getValue());
   public final Glow builderTracking = new Glow("Сопровождение цели")
      .defaultValue(true).setVisible(this::isBuilderRotation);
   public final Size builderTrackingYaw = new Size("Yaw на цели")
      .mmi(1.0F, 180.0F, 0.5F).defaultValue(18.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderTracking.getValue());
   public final Size builderTrackingPitch = new Size("Pitch на цели")
      .mmi(1.0F, 180.0F, 0.5F).defaultValue(12.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderTracking.getValue());
    public final Size builderTrackingAngle = new Size("Угол сопровождения")
       .mmi(0.1F, 90.0F, 0.1F).defaultValue(3.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderTracking.getValue());
    public final Size builderTrackingExitMultiplier = new Size("Гистерезис выхода")
       .mmi(1.05F, 4.0F, 0.05F).defaultValue(1.8F)
       .setVisible(() -> this.isBuilderRotation() && this.builderTracking.getValue());
    public final Glow builderTrackingRayOnly = new Glow("Сопровождать только по лучу")
       .defaultValue(false).setVisible(() -> this.isBuilderRotation() && this.builderTracking.getValue());
    public final Size builderTrackingSmoothness = new Size("Плавность сопровождения")
       .mmi(0.02F, 2.0F, 0.02F).defaultValue(0.25F)
      .setVisible(() -> this.isBuilderRotation() && this.builderTracking.getValue());
   public final Size builderTrackingAcceleration = new Size("Ускорение на цели")
      .mmi(0.5F, 180.0F, 0.5F).defaultValue(6.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderTracking.getValue());
    public final Size builderTrackingDeceleration = new Size("Торможение на цели")
       .mmi(0.5F, 180.0F, 0.5F).defaultValue(10.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderTracking.getValue());
    public final Glow builderAdaptiveCruise = new Glow("Скорость по углу ошибки")
       .defaultValue(false).setVisible(this::isBuilderRotation);
    public final Size builderCruiseFarSpeed = new Size("Скорость на большом угле %")
       .mmi(10.0F, 200.0F, 5.0F).defaultValue(100.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderAdaptiveCruise.getValue());
    public final Size builderCruiseNearSpeed = new Size("Скорость у цели %")
       .mmi(10.0F, 200.0F, 5.0F).defaultValue(40.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderAdaptiveCruise.getValue());
    public final Size builderCruiseAngle = new Size("Угол изменения скорости")
       .mmi(1.0F, 180.0F, 1.0F).defaultValue(45.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderAdaptiveCruise.getValue());
    public final Size builderCruiseSmoothness = new Size("Плавность скорости по углу")
       .mmi(0.05F, 1.0F, 0.05F).defaultValue(0.2F)
       .setVisible(() -> this.isBuilderRotation() && this.builderAdaptiveCruise.getValue());
    public final ColorMode builderCruiseCurve = new ColorMode("Кривая скорости по углу")
       .values("Плавно", "Линейно", "Резко").defaultValue("Плавно")
       .setVisible(() -> this.isBuilderRotation() && this.builderAdaptiveCruise.getValue());
   public final Size builderMinYawSpeed = new Size("Мин. скорость yaw")
      .mmi(0.0F, 180.0F, 0.5F).defaultValue(0.0F).setVisible(this::isBuilderRotation);
   public final Size builderMinPitchSpeed = new Size("Мин. скорость pitch")
      .mmi(0.0F, 180.0F, 0.5F).defaultValue(0.0F).setVisible(this::isBuilderRotation);
   public final Size builderAcceleration = new Size("Ускорение ротации")
      .mmi(0.5F, 180.0F, 0.5F).defaultValue(14.0F).setVisible(this::isBuilderRotation);
   public final Size builderDeceleration = new Size("Торможение ротации")
      .mmi(0.5F, 180.0F, 0.5F).defaultValue(20.0F).setVisible(this::isBuilderRotation);
   public final Size builderSlowdownAngle = new Size("Угол замедления")
      .mmi(5.0F, 180.0F, 1.0F).defaultValue(75.0F)
      .setVisible(() -> this.isBuilderRotation() && !this.builderProfile.is("Linear"));
   public final Size builderReturnSpeed = new Size("Скорость возврата")
      .mmi(1.0F, 180.0F, 0.5F).defaultValue(60.0F).setVisible(this::isBuilderRotation);
   public final Glow builderSeparateReturn = new Glow("Раздельный возврат")
      .defaultValue(false).setVisible(this::isBuilderRotation);
   public final Size builderPitchReturnSpeed = new Size("Возврат pitch")
      .mmi(1.0F, 180.0F, 0.5F).defaultValue(45.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderSeparateReturn.getValue());
    public final Size builderReturnDelay = new Size("Задержка возврата")
       .mmi(0.0F, 20.0F, 1.0F).defaultValue(2.0F).setVisible(this::isBuilderRotation);
    public final Size builderSnapAngle = new Size("Точность остановки")
       .mmi(0.01F, 5.0F, 0.01F).defaultValue(0.35F).setVisible(this::isBuilderRotation);
   public final Size builderAimHeight = new Size("Высота наводки")
      .mmi(0.1F, 0.95F, 0.05F).defaultValue(0.6F)
      .setVisible(() -> this.isBuilderRotation() && (this.builderUseMultipoints.getValue() || this.builderAimPoint.is("Высота")));
    public final Size builderPrediction = new Size("Предикт Builder")
       .mmi(0.0F, 3.0F, 0.1F).defaultValue(0.0F).setVisible(this::isBuilderRotation);
    public final Size builderElytraPrediction = new Size("Предикт на элитрах")
       .mmi(0.0F, 8.0F, 0.1F).defaultValue(3.0F).setVisible(this::isBuilderRotation);
    public final Size builderPredictionHorizontalScale = new Size("Предикт по горизонтали %")
       .mmi(0.0F, 300.0F, 5.0F).defaultValue(100.0F).setVisible(this::isBuilderRotation);
    public final Size builderPredictionVerticalScale = new Size("Предикт по вертикали %")
       .mmi(0.0F, 300.0F, 5.0F).defaultValue(100.0F).setVisible(this::isBuilderRotation);
    public final Size builderPredictionSmoothing = new Size("Сглаживание скорости цели")
       .mmi(0.0F, 0.5F, 0.01F).defaultValue(0.08F).setVisible(this::isBuilderRotation);
   public final Size builderYawOffset = new Size("Смещение yaw")
      .mmi(-30.0F, 30.0F, 0.5F).defaultValue(0.0F).setVisible(this::isBuilderRotation);
   public final Size builderPitchOffset = new Size("Смещение pitch")
      .mmi(-30.0F, 30.0F, 0.5F).defaultValue(0.0F).setVisible(this::isBuilderRotation);
   public final Glow builderJitter = new Glow("Плавный jitter")
      .defaultValue(true).setVisible(this::isBuilderRotation);
    public final ColorMode builderJitterPattern = new ColorMode("Вид jitter")
       .values("Волна", "Шум", "Смешанный", "Эллипс", "Пульс", "Двойная волна", "Орбита").defaultValue("Смешанный")
      .setVisible(() -> this.isBuilderRotation() && this.builderJitter.getValue());
   public final Glow builderJitterSensitivity = new Glow("Jitter по чувствительности")
      .defaultValue(true).setVisible(() -> this.isBuilderRotation() && this.builderJitter.getValue());
   public final Size builderJitterMouseSteps = new Size("Мин. шагов jitter")
      .mmi(0.0F, 4.0F, 0.25F).defaultValue(2.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderJitter.getValue() && this.builderJitterSensitivity.getValue());
   public final Size builderJitterYaw = new Size("Jitter yaw")
      .mmi(0.0F, 3.0F, 0.05F).defaultValue(0.65F)
      .setVisible(() -> this.isBuilderRotation() && this.builderJitter.getValue());
   public final Size builderJitterPitch = new Size("Jitter pitch")
      .mmi(0.0F, 3.0F, 0.05F).defaultValue(0.35F)
      .setVisible(() -> this.isBuilderRotation() && this.builderJitter.getValue());
   public final Size builderJitterSpeed = new Size("Скорость jitter")
      .mmi(0.1F, 2.0F, 0.05F).defaultValue(0.65F)
      .setVisible(() -> this.isBuilderRotation() && this.builderJitter.getValue());
   public final Size builderJitterSmoothness = new Size("Плавность jitter")
      .mmi(0.2F, 2.0F, 0.05F).defaultValue(1.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderJitter.getValue());
   public final Size builderTrackingJitter = new Size("Jitter на цели %")
      .mmi(0.0F, 100.0F, 1.0F).defaultValue(40.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderTracking.getValue() && this.builderJitter.getValue());
   public final Glow builderOvershoot = new Glow("Перелёт")
      .defaultValue(true).setVisible(this::isBuilderRotation);
   public final Size builderOvershootChance = new Size("Шанс перелёта %")
      .mmi(0.0F, 100.0F, 1.0F).defaultValue(35.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderOvershoot.getValue());
   public final Size builderOvershootYaw = new Size("Перелёт yaw")
      .mmi(0.0F, 5.0F, 0.05F).defaultValue(1.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderOvershoot.getValue());
   public final Size builderOvershootPitch = new Size("Перелёт pitch")
      .mmi(0.0F, 5.0F, 0.05F).defaultValue(0.5F)
      .setVisible(() -> this.isBuilderRotation() && this.builderOvershoot.getValue());
   public final Size builderOvershootAngle = new Size("Угол перелёта")
      .mmi(0.5F, 12.0F, 0.1F).defaultValue(2.5F)
      .setVisible(() -> this.isBuilderRotation() && this.builderOvershoot.getValue());
   public final Size builderOvershootOutward = new Size("Время вылета")
      .mmi(50.0F, 500.0F, 10.0F).defaultValue(120.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderOvershoot.getValue());
   public final Size builderOvershootReturn = new Size("Возврат перелёта")
      .mmi(100.0F, 1500.0F, 10.0F).defaultValue(350.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderOvershoot.getValue());
   public final Size builderOvershootCooldown = new Size("Пауза перелёта")
      .mmi(300.0F, 3000.0F, 50.0F).defaultValue(900.0F)
      .setVisible(() -> this.isBuilderRotation() && this.builderOvershoot.getValue());
    public final Glow builderOvershootOnce = new Glow("Перелёт один раз")
       .defaultValue(true).setVisible(() -> this.isBuilderRotation() && this.builderOvershoot.getValue());
    public final Size builderOvershootRepetitions = new Size("Повторений ошибок")
       .mmi(1.0F, 5.0F, 1.0F).defaultValue(2.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderOvershoot.getValue());
    public final ColorMode builderOvershootMistakeType = new ColorMode("Тип ошибки")
       .values("Перелёт", "Недолёт", "Сбоку", "Случайный").defaultValue("Случайный")
       .setVisible(() -> this.isBuilderRotation() && this.builderOvershoot.getValue() && mc.hasSingleplayerServer());
    public final Glow builderMouseStep = new Glow("Шаг мыши")
       .defaultValue(true).setVisible(this::isBuilderRotation);
    public final Size builderMouseStepScale = new Size("Масштаб шага мыши %")
       .mmi(25.0F, 400.0F, 5.0F).defaultValue(100.0F)
       .setVisible(() -> this.isBuilderRotation() && this.builderMouseStep.getValue());
   public final Targets targets = new Targets("Таргеты")
      .values(
         new Glow("Игроки").defaultValue(true),
         new Glow("Голые").defaultValue(true),
         new Glow("Невидимки").defaultValue(true),
         new Glow("Мирные").defaultValue(false),
         new Glow("Мобы").defaultValue(true)
      );
   public final Size range = new Size("Дистанция атаки").mmi(0.0F, 6.0F, 0.05F).defaultValue(3.0F);
   public final Size aimRange = new Size("Дистанция наводки").mmi(0.0F, 6.0F, 0.05F).defaultValue(3.0F);
   public final Size elytraAimRange = new Size("Дистанция на элитрах").mmi(10.0F, 100.0F, 0.05F).defaultValue(50.0F);
   public final ColorMode hitMode = new ColorMode("Режим ударов")
      .defaultValue("Умные криты")
      .values("Только криты", "Умные криты");
   public final Glow critsOnlyWithJump = new Glow("Только криты при пробеле").defaultValue(false);
   public final Glow sprintReset = new Glow("Сброс спринта").defaultValue(true);
   public final Glow throughWalls = new Glow("Бить через стены").defaultValue(true);
   public final Glow rwWallBypass = new Glow("Обход рв стен").defaultValue(false);
   public final Glow rwWallLookDown = new Glow("Смотреть вниз").defaultValue(false).setVisible(this.rwWallBypass::getValue);
   public final Glow raycast = new Glow("Проверка на наведение").defaultValue(false);
   public final Glow unpressShield = new Glow("Отжимать щит").defaultValue(false);
   public final Glow breakShield = new Glow("Ломать щит").defaultValue(true);
   public final Glow attackOnEating = new Glow("Не бить когда ешь").defaultValue(true);
   public final Glow clientLook = new Glow("Наводка от первого лица").defaultValue(false);
   public final ColorMode moveFix = new ColorMode("Коррекция") {
      @Override
      public void setValue(String value) {
         super.setValue("Полная".equalsIgnoreCase(value) || MoveCorrection.TARGET.equalsIgnoreCase(value)
            ? MoveCorrection.FOCUSED : value);
      }
   }
      .defaultValue(MoveCorrection.FREE)
      .values(MoveCorrection.FREE, MoveCorrection.FOCUSED);
   public final ColorMode priority = new ColorMode("Приоритет")
      .defaultValue("Дистанция")
      .values("Дистанция", "Здоровье", "Угол", "Никакой");

   public LivingEntity target;
   private long cps;
   private boolean needSprintReset;
   private boolean sprintResetDone;
   private int sprintResetTicks;
   private int sprintResetDelay = 1;
   private int ticksToAttack;
   private int snapAttackAge = -1;
   private boolean snapAttackQueued;
   private LivingEntity snapAttackTarget;
   private float snapYaw;
   private float snapPitch;
   private boolean wasRotating;
   private final Random random = new Random();
   private final SmoothRotationJitter builderJitterMotion = new SmoothRotationJitter();
   private final BuilderRotationDynamics builderDynamics = new BuilderRotationDynamics();
    private final BuilderAimControl builderAimControl = new BuilderAimControl();
    private final MultipointSelector builderMultipointSelector = new MultipointSelector();
   private final BuilderOvershoot builderOvershootMotion = new BuilderOvershoot();

   @Override
   public void onEvent(Event event) {
      if (mc.player == null || mc.level == null) {
         this.resetBuilderMotion();
         return;
      }

      if (event instanceof TickEvent) {
         this.onTick();
      } else if (event instanceof UpdateEvent) {
         this.rotate();
      } else if (event instanceof Move move && move.isKeyStatePass()) {
         this.onMoveInput(move);
      } else if (event instanceof Attack attack) {
         this.onAttackEntity(attack);
      }
   }

   // ------------------------------------------------------------------
   // Тик
   // ------------------------------------------------------------------

   private void onTick() {
      this.trackWaterCrit();

      if (this.ticksToAttack > 0) {
         this.ticksToAttack--;
      }

      if (this.sprintResetDone) {
         this.sprintResetTicks++;
      }

      this.processAttack();
   }

   private void trackWaterCrit() {
      int age = mc.player.tickCount;
      if (mc.player.isInWater()) {
         lastWaterContactTick = age;
         if (mc.player.getDeltaMovement().y > WATER_CRIT_MIN_UPWARD_VELOCITY) {
            lastWaterCritIntentTick = age;
         }
      }
   }

   private void processAttack() {
       this.updateTarget();

       if (this.target != null) {
          if (this.critsOnlyWithJump.getValue() && !this.canCritical()) {
             return;
          }
          if (this.isBuilderRotation() && !this.isBuilderAimReady()) {
            return;
         }
         if ((this.shouldAttack() || this.shouldUseQueuedSnapAttack())
            && this.cps <= System.currentTimeMillis()) {
            if (this.attackOnEating.getValue() && this.shouldBlockAttackWhileUsingItem()) {
               return;
            }

            if (this.sprintReset.getValue()
               && mc.player.isSprinting()
               && !this.sprintResetDone) {
               this.needSprintReset = true;
               return;
            }

            if (this.sprintReset.getValue() && this.sprintResetDone && this.sprintResetTicks < this.sprintResetDelay) {
                return;
            }

            if (this.isSnapRotationActive()) {
               if (!this.prepareSnapAttack() || !this.shouldAttack()) {
                  return;
               }
            }

            this.attack();
            this.resetSnapAttack();
            this.sprintResetDone = false;
            this.sprintResetTicks = 0;
         }
      } else {
         this.cps = System.currentTimeMillis();
         this.sprintResetDone = false;
         this.sprintResetTicks = 0;
         this.ticksToAttack = 0;
         this.resetSnapAttack();
         if (this.wasRotating) {
            if (this.isBuilderRotation()) {
               RotationHandler.release(this);
            } else {
               RotationHandler.getInstance().stopRotation();
            }
            this.wasRotating = false;
         }
      }
   }

   // ------------------------------------------------------------------
   // Ротации
   // ------------------------------------------------------------------

   private boolean isBuilderRotation() {
      return this.rotationType.is("Builder");
   }

    private void resetBuilderMotion() {
      this.builderJitterMotion.reset();
      this.builderDynamics.reset();
       this.builderAimControl.reset();
       this.builderMultipointSelector.reset();
       this.builderOvershootMotion.reset();
    }

    private float blendAxisDynamics(float acquisition, float tracking, float blend) {
       return acquisition + (tracking - acquisition) * blend;
    }

   private boolean isBuilderAimReady() {
      return this.builderAimControl.ready(this.target, this.builderReaction.getValue(),
         this.builderReactionMin.getValue(), this.builderReactionMax.getValue());
   }

   private void rotate() {
      if (this.target == null || !this.isBuilderRotation()) {
         this.resetBuilderMotion();
      }
      if (this.target == null) {
         return;
      }

      this.wasRotating = true;

      if (this.rotationType.is("Snap")) {
         this.updateSnapRotation(this.target);
      } else if (this.isBuilderRotation()) {
         this.updateBuilderRotation(this.target);
      } else if (this.rotationType.is("NoRotate")) {
         RotationHandler.update(
            this,
            new Rotation(RotationResolver.getFreeYaw(), RotationResolver.getFreePitch()),
            100.0F + this.random.nextFloat() * 70.0F,
            100.0F + this.random.nextFloat() * 70.0F,
            100.0F + this.random.nextFloat() * 70.0F,
            100.0F + this.random.nextFloat() * 70.0F,
            1,
            6,
            false
         );
      } else {
         // Smooth: плавно в точку 0.6 высоты цели (как в wonderful).
         Vec3 aimPoint = this.target.position().add(0.0, this.target.getBbHeight() * 0.6, 0.0);
         Rotation rotation = CalculateFovUtil.calculate(aimPoint);
         RotationHandler.update(this, rotation, 360.0F, 360.0F, 360.0F, 360.0F, 1, 1, this.clientLook.getValue());
      }
   }

   private void updateBuilderRotation(LivingEntity target) {
      if (!this.isBuilderAimReady()) {
         return;
      }
       Vec3 point = switch (this.builderAimPoint.getValue()) {
          case "Центр" -> target.getBoundingBox().getCenter();
          case "Ближайшая" -> GetNearestPointUtil.getNearestPoint(target.getBoundingBox(), 0.0);
          case "Голова" -> target.position().add(0.0, target.getBbHeight() * 0.88, 0.0);
          case "Грудь" -> target.position().add(0.0, target.getBbHeight() * 0.58, 0.0);
          case "Ноги" -> target.position().add(0.0, target.getBbHeight() * 0.16, 0.0);
          case "Случайная" -> this.builderAimControl.randomPoint(target, target.getBoundingBox(),
             this.builderRandomAimInset.getValue(), this.builderRandomAimInterval.getValue());
          default -> target.position().add(0.0, target.getBbHeight() * this.builderAimHeight.getValue(), 0.0);
      };
       if (this.builderUseMultipoints.getValue()) {
         // Empty or hidden multipoints always fall back to the configured height.
         point = target.position().add(0.0, target.getBbHeight() * this.builderAimHeight.getValue(), 0.0);
         Vec3 eye = mc.player.getEyePosition();
         Vec3 selected = this.builderMultipointSelector.select(target, this.builderPoints, target.getBoundingBox(), eye,
             new Rotation(mc.player).toVector(), candidate -> this.throughWalls.getValue() || this.rwWallBypass.getValue()
                || mc.level.clip(new ClipContext(eye, candidate, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player))
                   .getType() == HitResult.Type.MISS, this.builderMultipointInterval.getValue());
          if (selected != null) point = selected;
       } else {
          this.builderMultipointSelector.reset();
        }
       point = this.builderAimControl.varyPoint(target, point, target.getBoundingBox(),
          this.builderAimPointVariation.getValue(), this.builderAimPointVariationStrength.getValue(),
          this.builderAimPointVariationInterval.getValue());
       point = this.builderAimControl.smoothPoint(target.position(), point, target.getBoundingBox(),
          this.builderSmoothAimPoint.getValue() || this.builderAimPointVariation.getValue(), this.builderAimPointSmoothness.getValue());
       RotationBuilder.Profile profile = switch (this.builderProfile.getValue()) {
          case "Mouse" -> RotationBuilder.Profile.MOUSE;
          case "Linear" -> RotationBuilder.Profile.LINEAR;
          case "EaseIn" -> RotationBuilder.Profile.EASE_IN;
          case "EaseInOut" -> RotationBuilder.Profile.EASE_IN_OUT;
          case "Cubic" -> RotationBuilder.Profile.CUBIC;
          case "Quintic" -> RotationBuilder.Profile.QUINTIC;
          case "Exponential" -> RotationBuilder.Profile.EXPONENTIAL;
          case "Circular" -> RotationBuilder.Profile.CIRCULAR;
          case "Logarithmic" -> RotationBuilder.Profile.LOGARITHMIC;
          case "Critical" -> RotationBuilder.Profile.CRITICAL;
          case "Smooth" -> RotationBuilder.Profile.SMOOTH;
         case "Spring" -> RotationBuilder.Profile.SPRING;
         case "Adaptive" -> RotationBuilder.Profile.ADAPTIVE;
         case "Sine" -> RotationBuilder.Profile.SINE;
         default -> RotationBuilder.Profile.EASE_OUT;
      };
       Vec3 targetMotion = this.builderAimControl.smoothMovement(target, target.getDeltaMovement(), this.builderPredictionSmoothing.getValue());
       boolean elytraPrediction = mc.player.isFallFlying() && target.isFallFlying();
       float predictionTicks = elytraPrediction ? this.builderElytraPrediction.getValue() : this.builderPrediction.getValue();
       Vec3 predicted = point.add(targetMotion.x * predictionTicks * this.builderPredictionHorizontalScale.getValue() / 100.0,
          targetMotion.y * predictionTicks * this.builderPredictionVerticalScale.getValue() / 100.0,
          targetMotion.z * predictionTicks * this.builderPredictionHorizontalScale.getValue() / 100.0);
      Rotation rotation = CalculateFovUtil.calculate(predicted);
      Rotation offsetRotation = new Rotation(rotation.getYaw() + this.builderYawOffset.getValue(),
         Mth.clamp(rotation.getPitch() + this.builderPitchOffset.getValue(), -90.0F, 90.0F));
      float yawError = wrapDegrees(offsetRotation.getYaw() - mc.player.getYRot());
      float pitchError = offsetRotation.getPitch() - mc.player.getXRot();
      double traceDistance = mc.player.getEyePosition().distanceTo(target.getBoundingBox().getCenter())
         + target.getBbHeight() + target.getBbWidth();
      boolean onTarget = this.builderTracking.getValue() && DidRayTraceHitUtil.rayTrace(
         new Rotation(mc.player), traceDistance, target.getBoundingBox());
      BuilderRotationDynamics.Speeds speeds = this.builderDynamics.update(target, onTarget,
         (float)Math.hypot(yawError, pitchError), this.builderYawSpeed.getValue(), this.builderPitchSpeed.getValue(),
         new BuilderRotationDynamics.RandomSpeed(this.builderRandomSpeed.getValue(),
            this.builderRandomSpeedMin.getValue() / 100.0F, this.builderRandomSpeedMax.getValue() / 100.0F,
            this.builderRandomIntervalMin.getValue() / 1000.0F, this.builderRandomIntervalMax.getValue() / 1000.0F,
            this.builderRandomSpeedSmoothness.getValue(), this.builderRandomSpeedAxes.getValue()),
          new BuilderRotationDynamics.Tracking(this.builderTracking.getValue(),
             this.builderTrackingYaw.getValue(), this.builderTrackingPitch.getValue(),
             this.builderTrackingAngle.getValue(), this.builderTrackingSmoothness.getValue(),
             this.builderTrackingExitMultiplier.getValue(), this.builderTrackingRayOnly.getValue()),
          new BuilderRotationDynamics.Cruise(this.builderAdaptiveCruise.getValue(), this.builderCruiseFarSpeed.getValue(),
             this.builderCruiseNearSpeed.getValue(), this.builderCruiseAngle.getValue(), this.builderCruiseSmoothness.getValue(),
             this.builderCruiseCurve.getValue()));
      float trackingBlend = speeds.trackingBlend();
      float jitterScale = 1.0F + (this.builderTrackingJitter.getValue() / 100.0F - 1.0F) * trackingBlend;
      float jitterYaw = this.builderJitterYaw.getValue() * jitterScale;
      float jitterPitch = this.builderJitterPitch.getValue() * jitterScale;
      if (this.builderMouseStep.getValue() && this.builderJitterSensitivity.getValue()) {
         float minimum = tech.templar.util.math.GetFixRotateUtil.getGCDValue() * this.builderJitterMouseSteps.getValue();
         if (jitterYaw > 0.0F) jitterYaw = Math.max(jitterYaw, minimum);
         if (jitterPitch > 0.0F) jitterPitch = Math.max(jitterPitch, minimum);
      }
      Rotation jitter = this.builderJitterMotion.apply(new Rotation(0.0F, 0.0F), this.builderJitter.getValue(),
         jitterYaw, jitterPitch, this.builderJitterSpeed.getValue(), this.builderJitterSmoothness.getValue(),
         this.builderJitterPattern.getValue());
       Rotation overshoot = this.builderOvershootMotion.update(target, yawError, pitchError,
          new BuilderOvershoot.Settings(this.builderOvershoot.getValue() && mc.hasSingleplayerServer(), this.builderOvershootChance.getValue(),
             this.builderOvershootYaw.getValue(), this.builderOvershootPitch.getValue(), this.builderOvershootAngle.getValue(),
             this.builderOvershootOutward.getValue(), this.builderOvershootReturn.getValue(),
             this.builderOvershootCooldown.getValue(), this.builderOvershootOnce.getValue(),
             Math.round(this.builderOvershootRepetitions.getValue()), this.builderOvershootMistakeType.getValue()));
      RotationBuilder.to(offsetRotation)
         .owner(this)
         .profile(profile)
          .speed(speeds.yaw() * this.builderYawSpeedScale.getValue() / 100.0F,
             speeds.pitch() * this.builderPitchSpeedScale.getValue() / 100.0F)
         .minSpeed(this.builderMinYawSpeed.getValue(), this.builderMinPitchSpeed.getValue())
          .acceleration(this.blendAxisDynamics(this.builderIndependentAxisDynamics.getValue()
                ? this.builderYawAcceleration.getValue() : this.builderAcceleration.getValue(),
             this.builderTrackingAcceleration.getValue(), trackingBlend),
             this.blendAxisDynamics(this.builderIndependentAxisDynamics.getValue()
                ? this.builderPitchAcceleration.getValue() : this.builderAcceleration.getValue(),
             this.builderTrackingAcceleration.getValue(), trackingBlend))
          .deceleration(this.blendAxisDynamics(this.builderIndependentAxisDynamics.getValue()
                ? this.builderYawDeceleration.getValue() : this.builderDeceleration.getValue(),
             this.builderTrackingDeceleration.getValue(), trackingBlend),
             this.blendAxisDynamics(this.builderIndependentAxisDynamics.getValue()
                ? this.builderPitchDeceleration.getValue() : this.builderDeceleration.getValue(),
             this.builderTrackingDeceleration.getValue(), trackingBlend))
          .slowdownAngle(this.builderSlowdownAngle.getValue())
          .snapThreshold(this.builderSnapAngle.getValue())
          .mouseStepScale(this.builderMouseStepScale.getValue() / 100.0F)
         .returnSpeed(this.builderReturnSpeed.getValue(), this.builderSeparateReturn.getValue()
            ? this.builderPitchReturnSpeed.getValue() : this.builderReturnSpeed.getValue())
         .timeout(Math.round(this.builderReturnDelay.getValue()))
         .priority(1)
         .clientRotation(this.clientLook.getValue())
         .quantize(this.builderMouseStep.getValue())
         .motionOffset(jitter.getYaw() + overshoot.getYaw(), jitter.getPitch() + overshoot.getPitch())
         .preview(false)
         .apply();
   }

   private void updateSnapRotation(LivingEntity target) {
      Vec3 point = GetNearestPointUtil.getNearestPoint(target.getBoundingBox(), 0.0);
      Vec3 predicted = this.getPredictedRotationPoint(target, point);
      Rotation rotation = CalculateFovUtil.calculate(predicted);
      this.snapYaw = rotation.getYaw();
      this.snapPitch = rotation.getPitch();

      boolean isAttackTick = mc.player.tickCount <= this.snapAttackAge;

      float finalYaw = this.snapYaw;
      float finalPitch = this.snapPitch;
      if (!isAttackTick) {
         if (this.shouldKeepRwWallPitchDown()) {
            finalPitch = 90.0F;
         } else {
            finalYaw = RotationResolver.getFreeYaw();
            finalPitch = RotationResolver.getFreePitch();
         }
      }

      RotationHandler.update(
         this, new Rotation(finalYaw, finalPitch), 360.0F, 360.0F, 360.0F, 360.0F, 0, 6, this.clientLook.getValue()
      );
   }

   private Vec3 getPredictedRotationPoint(LivingEntity target, Vec3 point) {
      if (mc.player.isFallFlying() && target.isFallFlying()) {
         // Предикт на 3 тика вперёд по скорости цели.
         return point.add(target.getDeltaMovement().scale(3.0));
      }

      return point;
   }

   private boolean isSnapRotationActive() {
      return this.rotationType.is("Snap") || this.isUsingRwWallSnap();
   }

   private boolean isUsingRwWallSnap() {
      return this.rwWallBypass.getValue() && this.target != null && this.isTargetBehindWall(this.target);
   }

   private boolean shouldKeepRwWallPitchDown() {
      return this.isUsingRwWallSnap() && this.rwWallLookDown.getValue();
   }

   private boolean prepareSnapAttack() {
      if (!this.snapAttackQueued) {
         this.snapAttackQueued = true;
         this.snapAttackAge = mc.player.tickCount + 1;
         this.snapAttackTarget = this.target;
         return false;
      }

      if (mc.player.tickCount > this.snapAttackAge) {
         this.resetSnapAttack();
         return false;
      }

      return this.isSnapAimReadyForAttack();
   }

   private boolean shouldUseQueuedSnapAttack() {
      if (!this.snapAttackQueued || this.target == null || this.target != this.snapAttackTarget) {
         return false;
      }

      if (mc.player.tickCount > this.snapAttackAge + 1) {
         this.resetSnapAttack();
         return false;
      }

      return mc.player.tickCount >= this.snapAttackAge;
   }

   private boolean isSnapAimReadyForAttack() {
      if (this.target == null) {
         return false;
      }

      float yawDiff = Math.abs(wrapDegrees(this.snapYaw - mc.player.getYRot()));
      float pitchDiff = Math.abs(this.snapPitch - mc.player.getXRot());
      boolean onTarget = this.isUsingRwWallSnap()
         || (mc.player.isFallFlying() && this.target.isFallFlying())
         || DidRayTraceHitUtil.rayTrace(
            new Rotation(mc.player.getYRot(), mc.player.getXRot()),
            this.range.getValue() * 2.0,
            this.target.getBoundingBox()
         );

      return yawDiff <= 3.0F && pitchDiff <= 2.5F && onTarget;
   }

   private void resetSnapAttack() {
      this.snapAttackAge = -1;
      this.snapAttackQueued = false;
      this.snapAttackTarget = null;
   }

   // ------------------------------------------------------------------
   // Ввод: сброс спринта и коррекция движения
   // ------------------------------------------------------------------

   private void onMoveInput(Move move) {
      if (this.needSprintReset) {
         move.setForward(0.0F);
         move.setStrafe(0.0F);
         this.needSprintReset = false;
         this.sprintResetDone = true;
         this.sprintResetTicks = 0;
         this.sprintResetDelay = 1 + this.random.nextInt(3);
         return;
      }

      this.applyMoveFix(move);
   }

   private void applyMoveFix(Move move) {
      if (this.rotationType.is("NoRotate") || !RotationResolver.isActive()) {
         return;
      }

      RotationHandler handler = RotationHandler.getInstance();
      boolean returning = this.isBuilderRotation() && handler.priorityOwner == null
         && handler.currentPriority() == 0 && handler.isRotating();
      if (handler.priorityOwner != this && !returning) {
         return;
      }

      float forward = move.getForward();
      float strafe = move.getStrafe();
      float movementYaw = mc.player.isFallFlying() ? mc.player.getYRot()
         : this.moveFix.is(MoveCorrection.FREE) || this.target == null || returning
            ? this.viewYaw() : this.targetDirectionYaw();
      float[] corrected = MoveCorrection.correctKeyboardInput(forward, strafe, movementYaw, mc.player.getYRot());
      move.setForward(corrected[0]);
      move.setStrafe(corrected[1]);
      if (corrected[0] != forward || corrected[1] != strafe) {
         move.setSprint(move.isSprint() && corrected[0] > 0.0F && !move.isSneak());
      }
   }

   private float targetDirectionYaw() {
      Rotation rotation = CalculateFovUtil.calculate(this.target.getBoundingBox().getCenter());
      return rotation.getYaw();
   }

   private float viewYaw() {
      return RotationResolver.isActive() ? RotationResolver.getFreeYaw() : Rotation.cameraYaw();
   }

   // ------------------------------------------------------------------
   // Ручной удар фиксирует цель
   // ------------------------------------------------------------------

   private void onAttackEntity(Attack event) {
      if (event.getEntity() instanceof LivingEntity living && this.isValidTarget(living)) {
         this.target = living;
      }
   }

   // ------------------------------------------------------------------
   // Условия удара
   // ------------------------------------------------------------------

   private boolean shouldAttack() {
      if (mc.player.getAttackStrengthScale(1.5F) < this.aiCooldown()) {
         return false;
      }

      if (this.raycast.getValue()
         && !this.isUsingRwWallSnap()
         && !(mc.player.isFallFlying() && this.target.isFallFlying())
         && !this.rayHitsTarget()) {
         return false;
      }

      if (mc.player.isFallFlying() && this.target.isFallFlying()) {
         Vec3 targetPos = this.target.position().add(0.0, this.target.getBbHeight() / 2.0, 0.0);
         Vec3 predicted = targetPos.add(this.target.getDeltaMovement().scale(3.0));
         if (mc.player.getEyePosition().distanceTo(predicted) > 5.0) {
             return false;
         }
      } else {
         double distance = mc.player.getEyePosition().distanceTo(this.target.getBoundingBox().getCenter());
          Vec3 checkPoint = distance > 3.0 ? GetNearestPointUtil.getNearestPoint(this.target.getBoundingBox(), 0.0) : this.target.getBoundingBox().getCenter();
          if (mc.player.getEyePosition().distanceTo(checkPoint) > this.range.getValue()) {
             return false;
         }
      }

      return this.canCritical();
   }

   private boolean rayHitsTarget() {
      Rotation rotation = new Rotation(mc.player.getYRot(), mc.player.getXRot());
      return DidRayTraceHitUtil.rayTrace(rotation, this.range.getValue(), this.target.getBoundingBox());
   }

   private float aiCooldown() {
       ItemStack stack = mc.player.getMainHandItem();
       float vanillaThreshold = stack.isEmpty() ? 0.9F
          : stack.getItem() instanceof AxeItem || stack.getItem() instanceof ShovelItem ? 0.95F : 0.93F;
        return vanillaThreshold;
    }

   private boolean canCritical() {
      boolean isCritPossible = !mc.player.onGround()
         && mc.player.getDeltaMovement().y < 0.0
         && mc.player.fallDistance > 0.0F;

       if (this.critsOnlyWithJump.getValue()) {
          boolean sprintCanBeReset = !mc.player.isSprinting() || this.sprintReset.getValue();
          return mc.options.keyJump.isDown() && !this.cannotPerformCrit() && isCritPossible && sprintCanBeReset;
       }

      if (this.isTryingWaterCrit()) {
         return this.isWaterCritWindow();
      }

      if (this.cannotPerformCrit()) {
         return true;
      }

      if (this.hitMode.is("Умные криты")) {
         return mc.player.onGround() || isCritPossible;
      }

      return isCritPossible;
   }

   /** Крит в принципе невозможен — значит бить можно всегда. */
   private boolean cannotPerformCrit() {
      return mc.player.isInLava()
         || mc.player.onClimbable()
         || mc.player.getPose() == Pose.SWIMMING && mc.player.isUnderWater()
         || mc.player.hasEffect(MobEffects.LEVITATION)
         || mc.player.hasEffect(MobEffects.SLOW_FALLING)
         || mc.player.hasEffect(MobEffects.BLINDNESS)
         || IsInWebUtil.isInWeb()
         || mc.player.isFallFlying()
         || mc.player.isPassenger()
         || mc.player.getAbilities().flying
         || mc.player.isInWater();
   }

   private boolean isTryingWaterCrit() {
      // long: с Integer.MIN_VALUE (без контакта) int-вычитание переполнялось
      // в отрицательное и окно считалось «открытым» всегда — из-за этого
      // режимы ударов игнорировались и аура била в любом положении.
      return (long) mc.player.tickCount - lastWaterCritIntentTick <= WATER_CRIT_INTENT_TICKS;
   }

   private boolean isWaterCritWindow() {
      return (long) mc.player.tickCount - lastWaterContactTick <= WATER_CRIT_CONTACT_TICKS;
   }

   // ------------------------------------------------------------------
   // Удар
   // ------------------------------------------------------------------

   private void attack() {
       InteractionHand blockedHand = null;
      if (this.unpressShield.getValue()) {
         blockedHand = this.getBlockingShieldHand();
         if (blockedHand != null) {
            mc.player.stopUsingItem();
         }
      }

      this.tryBreakRwWallBlockPacket();

      boolean attacked = false;
      if (this.target instanceof Player player && player.isBlocking() && this.breakShield.getValue()) {
         attacked = this.shieldBreak(player);
      }

      if (!attacked) {
         mc.gameMode.attack(mc.player, this.target);
      }

       mc.player.swing(InteractionHand.MAIN_HAND);

      if (blockedHand != null) {
         this.restoreShieldBlocking(blockedHand);
      }

      this.cps = System.currentTimeMillis() + 470L + this.random.nextInt(51);
      this.ticksToAttack = 10;
   }

   private void tryBreakRwWallBlockPacket() {
      if (!this.rwWallBypass.getValue() || this.target == null || mc.getConnection() == null) {
         return;
      }

      if (mc.player.hasLineOfSight(this.target)) {
         return;
      }

      Vec3 start = mc.player.getEyePosition();
      Vec3 end = this.target.getBoundingBox().getCenter();
      HitResult hit = mc.level.clip(new ClipContext(
         start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player
      ));

      if (!(hit instanceof BlockHitResult blockHit) || blockHit.getType() != HitResult.Type.BLOCK) {
         return;
      }

      BlockPos blockPos = blockHit.getBlockPos();
      BlockState state = mc.level.getBlockState(blockPos);
      if (state.isAir() || state.getDestroySpeed(mc.level, blockPos) < 0.0F) {
         return;
      }

      Direction direction = blockHit.getDirection() == null ? Direction.UP : blockHit.getDirection();
      mc.getConnection().send(new ServerboundPlayerActionPacket(
         ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, blockPos, direction
      ));
      mc.getConnection().send(new ServerboundPlayerActionPacket(
         ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, blockPos, direction
      ));
   }

   private boolean shieldBreak(Player entity) {
      int axeSlot = this.findAxeSlot(0, Inventory.getSelectionSize() + 27);
      if (axeSlot == -1) {
         return false;
      }

      int previousSlot = mc.player.getInventory().getSelectedSlot();
      int hotbarAxe = this.findAxeSlot(0, Inventory.getSelectionSize());
      if (hotbarAxe != -1) {
         return this.attackWithSilentHotbarSlot(hotbarAxe, previousSlot);
      }

      if (mc.player.containerMenu.containerId != 0) {
         return false;
      }

      int swapHotbarSlot = this.findSilentSwapHotbarSlot(previousSlot);
      if (swapHotbarSlot == -1) {
         return false;
      }

      this.swapInventoryIntoHotbar(axeSlot, swapHotbarSlot);
      boolean attacked;
      try {
         attacked = this.attackWithSilentHotbarSlot(swapHotbarSlot, previousSlot);
      } finally {
         this.swapInventoryIntoHotbar(axeSlot, swapHotbarSlot);
      }

      return attacked;
   }

   private int findAxeSlot(int start, int end) {
      Inventory inventory = mc.player.getInventory();
      for (int slot = start; slot < end; slot++) {
         ItemStack stack = inventory.getItem(slot);
         if (!stack.isEmpty() && stack.getItem() instanceof AxeItem) {
            return slot;
         }
      }

      return -1;
   }

   private boolean attackWithSilentHotbarSlot(int attackSlot, int previousSlot) {
      if (mc.getConnection() == null) {
         return false;
      }

      mc.player.getInventory().setSelectedSlot(attackSlot);
      mc.getConnection().send(new ServerboundSetCarriedItemPacket(attackSlot));
      try {
         mc.gameMode.attack(mc.player, this.target);
         return true;
      } finally {
         mc.player.getInventory().setSelectedSlot(previousSlot);
         mc.getConnection().send(new ServerboundSetCarriedItemPacket(previousSlot));
      }
   }

   private void swapInventoryIntoHotbar(int inventorySlot, int hotbarSlot) {
      int syncId = mc.player.containerMenu.containerId;
      mc.gameMode.handleContainerInput(syncId, inventorySlot, hotbarSlot, ContainerInput.SWAP, mc.player);
      if (mc.getConnection() != null) {
         mc.getConnection().send(new ServerboundContainerClosePacket(syncId));
      }
   }

   private int findSilentSwapHotbarSlot(int previousSlot) {
      for (int slot = 8; slot >= 0; slot--) {
         if (slot != previousSlot) {
            return slot;
         }
      }

      return previousSlot >= 0 && previousSlot < 9 ? previousSlot : -1;
   }

   private InteractionHand getBlockingShieldHand() {
      if (!mc.player.isBlocking()) {
         return null;
      }

      InteractionHand hand = mc.player.getUsedItemHand();
      if (hand == null) {
         return null;
      }

      return this.isShieldStack(mc.player.getItemInHand(hand)) ? hand : null;
   }

   private boolean shouldBlockAttackWhileUsingItem() {
      if (!mc.player.isUsingItem()) {
         return false;
      }

      return !(this.unpressShield.getValue() && this.getBlockingShieldHand() != null);
   }

   private void restoreShieldBlocking(InteractionHand hand) {
      if (!this.isShieldStack(mc.player.getItemInHand(hand)) || mc.player.isUsingItem()) {
         return;
      }

      mc.gameMode.useItem(mc.player, hand);
   }

   private boolean isShieldStack(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() instanceof ShieldItem;
   }

   // ------------------------------------------------------------------
   // Таргеты
   // ------------------------------------------------------------------

   private void updateTarget() {
      if (!this.isEnabled()) {
         this.target = null;
         return;
      }

      // Сначала берём цель под прицелом — она же показывается в TargetHud,
      // чтобы киллаура и HUD всегда смотрели на одного таргета.
      if (mc.crosshairPickEntity instanceof LivingEntity picked && this.isValidTarget(picked)) {
         if (this.target != picked) {
            this.resetSnapAttack();
         }
         this.target = picked;
         return;
      }

      if (this.target != null && this.isValidTarget(this.target)) {
         return;
      }

      this.target = this.findTarget();
   }

   private LivingEntity findTarget() {
      List<LivingEntity> entities = new ArrayList<>();

      AABB search = mc.player.getBoundingBox().inflate(this.getMaxAimRange() + 4.0);
      for (Entity entity : mc.level.getEntities(mc.player, search, e -> e instanceof LivingEntity)) {
         LivingEntity living = (LivingEntity) entity;
         if (this.isValidTarget(living)) {
            entities.add(living);
         }
      }

      if (entities.isEmpty()) {
         return null;
      }

      if (this.priority.is("Дистанция")) {
         entities.sort(Comparator.comparingDouble(entity ->
            entity.getBoundingBox().getCenter().distanceToSqr(mc.player.getEyePosition())));
      } else if (this.priority.is("Здоровье")) {
         entities.sort(Comparator.comparingDouble(LivingEntity::getHealth));
      } else if (this.priority.is("Угол")) {
         entities.sort(Comparator.comparingDouble(entity -> {
            Rotation rotation = CalculateFovUtil.calculate(entity.getBoundingBox().getCenter());
            double dy = Math.abs(wrapDegrees(rotation.getYaw() - mc.player.getYRot()));
            double dp = Math.abs(wrapDegrees(rotation.getPitch() - mc.player.getXRot()));
            return dy + dp;
         }));
      }

      return entities.get(0);
   }

   private boolean isValidTarget(LivingEntity entity) {
      if (entity == null || entity == mc.player) {
         return false;
      }

      if (!entity.isAlive() || entity.getHealth() <= 0.0F) {
         return false;
      }

      if (entity instanceof ArmorStand || entity instanceof IronGolem || entity instanceof net.minecraft.world.entity.ambient.Bat) {
         return false;
      }

      if (AntiBot.isBot(entity)) {
         return false;
      }

      if (entity instanceof Player player) {
         if (!this.targets.isEnabled("Игроки")) {
            return false;
         }

         if (player.getArmorValue() == 0 && !this.targets.isEnabled("Голые")) {
            return false;
         }

         if (player.hasEffect(MobEffects.INVISIBILITY) && !this.targets.isEnabled("Невидимки")) {
            return false;
         }

         Templar templar = Templar.getInstance();
         if (templar != null && templar.getFriendManager() != null
            && templar.getFriendManager().isFriend(player.getScoreboardName())) {
            return false;
         }
      } else if (entity instanceof Animal) {
         if (!this.targets.isEnabled("Мирные")) {
            return false;
         }
      } else if (entity instanceof Monster) {
         if (!this.targets.isEnabled("Мобы")) {
            return false;
         }
      } else {
         return false;
      }

      Vec3 nearestPoint = GetNearestPointUtil.getNearestPoint(entity.getBoundingBox(), 0.0);
      if (mc.player.getEyePosition().distanceTo(nearestPoint) > this.getMaxAimRange()) {
         return false;
      }

      return this.throughWalls.getValue() || this.rwWallBypass.getValue() || mc.player.hasLineOfSight(entity);
   }

   private boolean isTargetBehindWall(LivingEntity entity) {
      if (!mc.player.hasLineOfSight(entity)) {
         return true;
      }

      return this.hasNarrowRwWallGap(entity);
   }

   private boolean hasNarrowRwWallGap(LivingEntity entity) {
      if (!this.rwWallBypass.getValue() || mc.level == null) {
         return false;
      }

      Vec3 eyePos = mc.player.getEyePosition();
      AABB box = entity.getBoundingBox();
      double centerX = box.getCenter().x;
      double centerZ = box.getCenter().z;
      Vec3[] points = new Vec3[]{
         box.getCenter(),
         new Vec3(centerX, box.minY + box.getYsize() * 0.72, centerZ),
         new Vec3(centerX, box.maxY - 0.08, centerZ),
         new Vec3(centerX, box.minY + 0.12, centerZ),
         new Vec3(box.minX + 0.04, box.minY + box.getYsize() * 0.55, centerZ),
         new Vec3(box.maxX - 0.04, box.minY + box.getYsize() * 0.55, centerZ),
         new Vec3(centerX, box.minY + box.getYsize() * 0.55, box.minZ + 0.04),
         new Vec3(centerX, box.minY + box.getYsize() * 0.55, box.maxZ - 0.04)
      };

      int blocked = 0;
      int clear = 0;
      for (Vec3 point : points) {
         HitResult hit = mc.level.clip(new ClipContext(
            eyePos, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player
         ));

         if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            blocked++;
         } else {
            clear++;
         }
      }

      return clear > 0 && blocked >= clear;
   }

   private float getMaxAimRange() {
      return mc.player.isFallFlying()
         ? this.elytraAimRange.getValue()
         : this.range.getValue() + this.aimRange.getValue();
   }

   // ------------------------------------------------------------------
   // Жизненный цикл
   // ------------------------------------------------------------------

   @Override
   public void onEnable() {
      super.onEnable();
      this.resetState();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.resetState();
      if (this.isBuilderRotation()) {
         RotationHandler.release(this);
      } else {
         RotationHandler.getInstance().stopRotation();
      }
   }

   private void resetState() {
      if (!this.moveFix.is(MoveCorrection.FREE) && !this.moveFix.is(MoveCorrection.FOCUSED)) {
         this.moveFix.setValue(MoveCorrection.FREE);
      }
      if (!this.hitMode.is("Только криты") && !this.hitMode.is("Умные криты")) {
         this.hitMode.setValue("Умные криты");
      }
      this.target = null;
      this.needSprintReset = false;
      this.sprintResetDone = false;
      this.sprintResetTicks = 0;
      this.sprintResetDelay = 1;
      this.ticksToAttack = 0;
      this.wasRotating = false;
      this.resetBuilderMotion();
      this.resetSnapAttack();
      if (mc.player != null) {
         this.cps = System.currentTimeMillis();
      }
   }
}
