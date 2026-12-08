package tech.templar.auth;
import tech.templar.util.auth.Code;

public record AuthFeedbackState(boolean busy, String message, Code code) {
}
