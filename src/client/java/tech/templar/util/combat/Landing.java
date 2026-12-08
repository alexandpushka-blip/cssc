package tech.templar.util.combat;

import java.util.UUID;

public record Landing(int id, UUID owner, Impact impact, int spawnTick, int expires) {
}
