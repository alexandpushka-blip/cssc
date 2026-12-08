package tech.templar.features.module.visuals;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import tech.templar.Templar;
import tech.templar.base.event.Event;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Size;

@ModuleInfo(name = "SwingAnimations", desc = "Кастомные анимации ударов от первого лица", category = Category.Visuals)
public class SwingAnimations extends Module {
    private static final float DEFAULT_SPEED = 7.0F;

    public final ColorMode mode = new ColorMode("Мод").defaultValue("Никакой")
            .values("Никакой", "Swipe", "Down", "Smooth", "Smooth 2", "Power", "Feast", "Twist", "Default",
                    "Self", "Self 2", "Forward", "Touch", "BlockHit", "Pander", "Curt", "Slash", "Stab", "Spin",
                    "Bounce", "Reset", "Мод 4", "Punchy");
    private final Size power = new Size("Сила").mmi(0.0F, 10.0F, 1.0F).defaultValue(3.0F)
            .setVisible(this::usesLegacyPower);
    private final Size hitStrength = new Size("Сила взмаха").mmi(0.5F, 3.0F, 0.1F).defaultValue(1.0F)
            .setVisible(this::usesHitStrength);
    public final Size speed = new Size("Скорость").mmi(0.0F, 10.0F, 1.0F).defaultValue(7.0F)
            .setVisible(() -> !mode.is("Punchy"));
    public final Size angle = new Size("Угол").mmi(0.0F, 360.0F, 5.0F).defaultValue(90.0F)
            .setVisible(() -> mode.is("Self") || mode.is("Self 2"));
    private final Size tipTilt = new Size("Наклон кончика").mmi(-90.0F, 90.0F, 1.0F).defaultValue(-20.0F)
            .setVisible(() -> mode.is("Мод 4"));
    private final Size swingIntensity = new Size("Интенсивность взмаха").mmi(1.0F, 10.0F, 1.0F).defaultValue(5.0F)
            .setVisible(() -> mode.is("Мод 4"));
    private int activeSwingDuration;
    private boolean swingDurationLocked;

    public static SwingAnimations getInstance() {
        Templar client = Templar.getInstance();
        return client == null || client.getModuleManager() == null
                ? null : client.getModuleManager().find(SwingAnimations.class);
    }

    @Override
    public void onEnable() {
        resetSwingDuration();
        super.onEnable();
    }

    @Override
    public void onDisable() {
        resetSwingDuration();
        super.onDisable();
    }

    @Override
    public void onEvent(Event event) {
        // The hand renderer and local-player duration producer consume this module directly.
    }

    public boolean isMode(String value) {
        return mode.is(value);
    }

    public boolean shouldOverrideVanilla() {
        if (!isEnabled() || mode.is("Никакой") || mode.is("Punchy")) return false;
        return true;
    }

    public void renderSwordAnimation(PoseStack matrices, float swingProgress, float equipProgress, HumanoidArm arm,
                                     float tickProgress, float lastEquipProgress, float currentEquipProgress) {
        swingProgress = Mth.clamp(swingProgress, 0.0F, 1.0F);
        float anim = (float) Math.sin(swingProgress * Math.PI);
        float sin1 = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
        float sin2 = Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
        float sinSmooth = Mth.sin(swingProgress * (float) Math.PI) * 0.5F;
        float strength = hitStrength.getValue();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;

        switch (mode.getValue()) {
            case "Никакой" -> renderVanilla(matrices, swingProgress, equipProgress, arm);
            case "Twist" -> {
                matrices.translate(side * 0.56F, -0.36F, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(80.0F * side));
                matrices.mulPose(Axis.XP.rotationDegrees(sin2 * -90.0F * strength));
                matrices.mulPose(Axis.ZP.rotationDegrees((sin1 - sin2) * 60.0F * side * strength));
                matrices.mulPose(Axis.XP.rotationDegrees(-30.0F));
                matrices.translate(0.0F, -0.1F, 0.05F);
            }
            case "Swipe" -> {
                matrices.translate(side * 0.56F, -0.32F, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(70.0F * side));
                matrices.mulPose(Axis.ZP.rotationDegrees(-20.0F * side));
                matrices.mulPose(Axis.YP.rotationDegrees(sin2 * sin1 * -5.0F * strength));
                matrices.mulPose(Axis.XP.rotationDegrees(sin2 * sin1 * -120.0F * strength));
                matrices.mulPose(Axis.XP.rotationDegrees(-70.0F));
            }
            case "Default" -> {
                matrices.translate(side * 0.56F, -0.52F - sin2 * 0.5F * strength, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(45.0F * side));
                matrices.mulPose(Axis.YP.rotationDegrees(-45.0F * side));
            }
            case "Down" -> {
                matrices.translate(side * 0.56F, -0.32F, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(76.0F * side));
                matrices.mulPose(Axis.YP.rotationDegrees(sin2 * -5.0F * strength));
                matrices.mulPose(Axis.XN.rotationDegrees(sin2 * -100.0F * strength));
                matrices.mulPose(Axis.XP.rotationDegrees(sin2 * -155.0F * strength));
                matrices.mulPose(Axis.XP.rotationDegrees(-100.0F));
            }
            case "Smooth" -> {
                matrices.translate(side * 0.56F, -0.42F, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(side * (45.0F + sin1 * -20.0F * strength)));
                matrices.mulPose(Axis.ZP.rotationDegrees(side * sin2 * -20.0F * strength));
                matrices.mulPose(Axis.XP.rotationDegrees(sin2 * -80.0F * strength));
                matrices.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
                matrices.translate(0.0F, -0.1F, 0.0F);
            }
            case "Smooth 2" -> {
                matrices.translate(side * 0.56F, -0.42F, -0.72F);
                matrices.mulPose(Axis.XP.rotationDegrees(sin2 * -80.0F * strength));
                matrices.translate(0.0F, -0.1F, 0.0F);
            }
            case "Power" -> {
                matrices.translate(side * 0.56F, -0.32F, -0.72F);
                matrices.translate(-sinSmooth * sinSmooth * sin1 * side * strength, 0.0F, 0.0F);
                matrices.mulPose(Axis.YP.rotationDegrees(61.0F * side));
                matrices.mulPose(Axis.ZP.rotationDegrees(sin2 * strength));
                matrices.mulPose(Axis.YP.rotationDegrees(sin2 * sin1 * -5.0F * strength));
                matrices.mulPose(Axis.XP.rotationDegrees(sin2 * sin1 * -30.0F * strength));
                matrices.mulPose(Axis.XP.rotationDegrees(-60.0F));
                matrices.mulPose(Axis.XP.rotationDegrees(sinSmooth * -60.0F * strength));
            }
            case "Feast" -> {
                matrices.translate(side * 0.56F, -0.32F, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(30.0F * side));
                matrices.mulPose(Axis.YP.rotationDegrees(sin2 * 75.0F * side * strength));
                matrices.mulPose(Axis.XP.rotationDegrees(sin2 * -45.0F * strength));
                matrices.mulPose(Axis.YP.rotationDegrees(30.0F * side));
                matrices.mulPose(Axis.XP.rotationDegrees(-80.0F));
                matrices.mulPose(Axis.YP.rotationDegrees(35.0F * side));
            }
            case "Self 2" -> {
                matrices.translate(side * 0.56F, -0.52F, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(side * 90.0F));
                matrices.mulPose(Axis.ZP.rotationDegrees(side * -30.0F));
                matrices.mulPose(Axis.XP.rotationDegrees((float) (-angle.getValue() - power.getValue() * 10.0 * sin2)));
            }
            case "Forward" -> {
                matrices.translate(side * 0.56F, -0.52F, -0.72F);
                matrices.translate(0.0F, 0.0F, -0.3F * sin2);
                matrices.mulPose(Axis.XP.rotationDegrees(sin2 * -35.0F));
                matrices.mulPose(Axis.ZP.rotationDegrees(side * sin2 * 35.0F));
            }
            case "Self" -> {
                matrices.translate(side * 0.56F, -0.52F, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(side * 90.0F));
                matrices.mulPose(Axis.ZP.rotationDegrees(side * -60.0F));
                matrices.mulPose(Axis.XP.rotationDegrees((float) (-angle.getValue() - power.getValue() * 10.0 * sin2)));
            }
            case "Touch" -> {
                matrices.translate(side * 0.56F, -0.52F, -0.72F);
                matrices.scale(1F, 1F, (float) (1.0 + anim * (double) power.getValue() / 4.0));
                matrices.translate(0.0F, 0.0F, -0.265F);
                matrices.mulPose(Axis.XP.rotationDegrees(-100.0F));
            }
            case "Curt" -> {
                matrices.translate(side * 0.56F, -0.52F, -0.72F);
                float sqrtSwing = Mth.sqrt(swingProgress);
                float sinMain = Mth.sin(sqrtSwing * (float) Math.PI);
                float sinExtra = Mth.sin(swingProgress * (float) Math.PI);
                matrices.translate(side * (0.4F - sinMain * 0.2F), -0.2F + sinMain * 0.3F, -0.5F - sinExtra * 0.2F);
                matrices.mulPose(Axis.YP.rotationDegrees(side * 91.0F));
                matrices.mulPose(Axis.ZP.rotationDegrees(side * (-40.0F + sinMain * -100.0F)));
                matrices.mulPose(Axis.XP.rotationDegrees(-60.0F));
            }
            case "Pander" -> {
                matrices.translate(side * 0.56F, -0.52F, -0.72F);
                matrices.scale(0.8F, 0.8F, 0.8F);
                float anim2 = 1.0F - Mth.lerp(tickProgress, lastEquipProgress, currentEquipProgress);
                matrices.translate(side * (0.3F - anim * 0.15F), 0.2F - anim2 * 0.12F, -0.15F - anim * 0.13F);
                matrices.mulPose(Axis.YP.rotationDegrees(side * (76.0F - 10.0F * anim)));
                matrices.mulPose(Axis.ZP.rotationDegrees(side * (-16.0F - 8.0F * anim)));
                matrices.mulPose(Axis.XP.rotationDegrees(-83.0F - 26.0F * anim));
            }
            case "BlockHit" -> {
                matrices.translate(side * 0.56F, -0.52F, -0.72F);
                float f = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
                float g = Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
                matrices.mulPose(Axis.YP.rotationDegrees(side * 45.0F));
                matrices.mulPose(Axis.XP.rotationDegrees(f * -20.0F));
                matrices.mulPose(Axis.ZP.rotationDegrees(side * g * -20.0F));
                matrices.mulPose(Axis.XP.rotationDegrees(g * -80.0F));
                matrices.translate(side * 0.4F, 0.2F, 0.2F);
                matrices.translate(side * -0.5F, 0.08F, 0.0F);
                matrices.mulPose(Axis.YP.rotationDegrees(side * 20.0F));
                matrices.mulPose(Axis.XP.rotationDegrees(-80.0F));
                matrices.mulPose(Axis.YP.rotationDegrees(side * 20.0F));
            }
            case "Slash" -> {
                matrices.translate(side * 0.56F, -0.42F, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(55.0F * side));
                matrices.mulPose(Axis.ZP.rotationDegrees(side * (30.0F - sin1 * 60.0F * strength)));
                matrices.mulPose(Axis.XP.rotationDegrees(sin2 * -110.0F * strength));
                matrices.mulPose(Axis.XP.rotationDegrees(-45.0F));
                matrices.translate(0.0F, -0.08F, 0.0F);
            }
            case "Stab" -> {
                matrices.translate(side * 0.56F, -0.52F, -0.72F);
                matrices.translate(0.0F, sin1 * 0.06F, -0.55F * sin2 * strength);
                matrices.mulPose(Axis.YP.rotationDegrees(side * 12.0F));
                matrices.mulPose(Axis.XP.rotationDegrees(-15.0F + sin1 * -18.0F * strength));
            }
            case "Spin" -> {
                matrices.translate(side * 0.56F, -0.42F, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(45.0F * side));
                matrices.mulPose(Axis.XP.rotationDegrees(sin2 * -55.0F * strength));
                matrices.mulPose(Axis.ZP.rotationDegrees(side * anim * 360.0F * strength));
                matrices.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
                matrices.translate(0.0F, -0.1F, 0.0F);
            }
            case "Bounce" -> {
                matrices.translate(side * 0.56F, -0.52F + anim * 0.28F * strength, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(45.0F * side));
                matrices.mulPose(Axis.XP.rotationDegrees(sin2 * -70.0F * strength));
                matrices.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
                matrices.translate(0.0F, -0.1F, 0.0F);
            }
            case "Reset" -> {
                matrices.translate(side * 0.56F, -0.42F, -0.72F);
                matrices.mulPose(Axis.YP.rotationDegrees(45.0F * side));
                matrices.mulPose(Axis.ZP.rotationDegrees(side * sin1 * -35.0F * strength));
                matrices.mulPose(Axis.XP.rotationDegrees(sin1 * -95.0F * strength));
                matrices.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
                matrices.translate(0.0F, -0.08F, 0.0F);
            }
            case "Мод 4" -> {
                float power4 = swingIntensity.getValue() * 10.0F;
                matrices.translate(side * 0.72F, -0.5F, -1.0F);
                matrices.mulPose(Axis.XP.rotationDegrees(-tipTilt.getValue()));
                matrices.mulPose(Axis.YP.rotationDegrees(side * 90.0F));
                matrices.mulPose(Axis.ZP.rotationDegrees(side * -75.0F));
                matrices.mulPose(Axis.XP.rotationDegrees(-45.0F - power4 * anim));
                matrices.mulPose(Axis.YP.rotationDegrees(side * power4 * anim * 0.5F));
            }
        }
    }

    private void renderVanilla(PoseStack matrices, float swingProgress, float equipProgress, HumanoidArm arm) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        matrices.translate(side * 0.56F, -0.52F + equipProgress * -0.6F, -0.72F);
        float f = -0.4F * Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
        float g = 0.2F * Mth.sin(Mth.sqrt(swingProgress) * ((float) Math.PI * 2.0F));
        float h = -0.2F * Mth.sin(swingProgress * (float) Math.PI);
        matrices.translate(side * f, g, h);
        float f2 = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
        matrices.mulPose(Axis.YP.rotationDegrees(side * (45.0F + f2 * -20.0F)));
        float g2 = Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
        matrices.mulPose(Axis.ZP.rotationDegrees(side * g2 * -20.0F));
        matrices.mulPose(Axis.XP.rotationDegrees(g2 * -80.0F));
        matrices.mulPose(Axis.YP.rotationDegrees(side * -45.0F));
    }

    public int getSwingDuration(int vanillaDuration, boolean handSwinging, int handSwingTicks) {
        if (!swingDurationLocked || !handSwinging || handSwingTicks < 0) {
            float speedValue = Math.max(speed.getValue(), 0.1F);
            activeSwingDuration = Math.max(1, Math.round(vanillaDuration * DEFAULT_SPEED / speedValue));
            swingDurationLocked = handSwinging;
        }
        return activeSwingDuration;
    }

    private void resetSwingDuration() {
        activeSwingDuration = 0;
        swingDurationLocked = false;
    }

    private boolean usesLegacyPower() {
        return mode.is("Self") || mode.is("Self 2") || mode.is("Touch");
    }

    private boolean usesHitStrength() {
        return mode.is("Swipe") || mode.is("Down") || mode.is("Smooth") || mode.is("Smooth 2")
                || mode.is("Power") || mode.is("Feast") || mode.is("Twist") || mode.is("Default")
                || mode.is("Slash") || mode.is("Stab") || mode.is("Spin") || mode.is("Bounce") || mode.is("Reset");
    }
}
