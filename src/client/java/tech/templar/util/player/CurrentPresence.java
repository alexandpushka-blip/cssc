package tech.templar.util.player;
import tech.templar.util.world.Identity;

public record CurrentPresence(String status, String serverIcon, String largeImageKey, Identity identity) {
}
