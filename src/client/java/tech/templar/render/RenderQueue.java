package tech.templar.render;
import tech.templar.util.world.Queue;

import java.util.concurrent.ConcurrentLinkedQueue;

public record RenderQueue(ConcurrentLinkedQueue<? extends Queue> queue, Runnable renderer) {
}
