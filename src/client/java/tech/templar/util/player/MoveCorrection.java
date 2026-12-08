package tech.templar.util.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import tech.templar.Templar;
import tech.templar.base.module.ModuleManager;
import tech.templar.features.module.combat.Aura;
import tech.templar.world.Rotation;
import tech.templar.world.RotationHandler;
import tech.templar.world.RotationResolver;

/**
 * Коррекция движения под наводку AttackAura.
 *
 * <p>Алгоритм source-26.3 выбирает ближайшее из восьми направлений WASD.
 * «Свободная» сохраняет направление относительно камеры, «Сфокусированная» —
 * относительно цели. Аура применяет коррекцию перед созданием состояния клавиш,
 * чтобы итоговый вектор движения использовал те же направления.
 */
public final class MoveCorrection {

    public static final String FREE = "Свободная";
    public static final String FOCUSED = "Сфокусированная";
    public static final String TARGET = "Таргет";

    private MoveCorrection() {
    }

    /** Активный модуль ауры или {@code null}. */
    public static Aura aura() {
        Templar templar = Templar.getInstance();
        if (templar == null) {
            return null;
        }
        ModuleManager manager = templar.getModuleManager();
        return manager == null ? null : manager.find(Aura.class);
    }

    /** «Свободная»: ввод пересчитывается в систему камеры. */
    public static boolean free() {
        Aura aura = aura();
        return aura != null
                && aura.isEnabled()
                && Minecraft.getInstance().player != null
                && aura.moveFix.is(FREE);
    }

    /** «Сфокусированная»: движение относительно цели. */
    public static boolean target() {
        Aura aura = aura();
        return aura != null
                && aura.isEnabled()
                && Minecraft.getInstance().player != null
                && aura.moveFix.is(FOCUSED);
    }

    /** Eight-direction WASD correction ported from source-26.3 RotationManager. */
    public static float[] correctKeyboardInput(float forward, float strafe, float desiredYaw, float rotationYaw) {
        if (forward == 0.0F && strafe == 0.0F) {
            return new float[]{forward, strafe};
        }

        float desiredDirection = Mth.wrapDegrees((float)Math.toDegrees(direction(desiredYaw, forward, strafe)));
        float correctedForward = 0.0F;
        float correctedStrafe = 0.0F;
        double bestDifference = Double.MAX_VALUE;
        for (int candidateForward = -1; candidateForward <= 1; candidateForward++) {
            for (int candidateStrafe = -1; candidateStrafe <= 1; candidateStrafe++) {
                if (candidateForward != 0 || candidateStrafe != 0) {
                    float candidateDirection = Mth.wrapDegrees((float)Math.toDegrees(
                            direction(rotationYaw, candidateForward, candidateStrafe)));
                    double difference = Math.abs(Mth.wrapDegrees(desiredDirection - candidateDirection));
                    if (difference < bestDifference) {
                        bestDifference = difference;
                        correctedForward = candidateForward;
                        correctedStrafe = candidateStrafe;
                    }
                }
            }
        }
        return new float[]{correctedForward, correctedStrafe};
    }

    private static double direction(float yaw, float forward, float strafe) {
        if (forward < 0.0F) {
            yaw += 180.0F;
        }
        float diagonal = forward < 0.0F ? -0.5F : (forward > 0.0F ? 0.5F : 1.0F);
        if (strafe > 0.0F) {
            yaw -= 90.0F * diagonal;
        }
        if (strafe < 0.0F) {
            yaw += 90.0F * diagonal;
        }
        return Math.toRadians(yaw);
    }

    /** Yaw свободного обзора: свободная камера при silent-ротации, иначе камера как есть. */
    public static float viewYaw() {
        return RotationResolver.isActive() ? RotationResolver.getFreeYaw() : Rotation.cameraYaw();
    }

    /** Yaw наводки ауры — то, куда реально уходит удар. */
    public static float auraYaw() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return 0.0F;
        }
        RotationHandler handler = RotationHandler.getInstance();
        Rotation aim = handler.targetRotation();
        if (aim == null || !handler.isRotating()) {
            return player.getYRot();
        }
        return aim.getYaw();
    }
}
