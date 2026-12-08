package tech.templar.render;

import org.joml.Matrix4f;

public record Skin(int[] nodes, Matrix4f[] inverseBind) {
}
