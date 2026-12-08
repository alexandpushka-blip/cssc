package tech.templar.util.auth;

public record Code(String code, long expiresAt) {
}
