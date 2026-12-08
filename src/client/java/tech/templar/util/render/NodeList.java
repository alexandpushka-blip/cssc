package tech.templar.util.render;

import org.joml.Matrix4f;

public record NodeList(String name, int parent, Matrix4f bindLocal) {
}
