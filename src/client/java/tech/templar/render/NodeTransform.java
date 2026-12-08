package tech.templar.render;

import org.joml.Quaternionf;
import org.joml.Vector3f;

public record NodeTransform(Vector3f translation, Quaternionf rotation, Vector3f scale) {
}
