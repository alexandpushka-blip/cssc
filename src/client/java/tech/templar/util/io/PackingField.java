package tech.templar.util.io;
import tech.templar.util.misc.Member;

public record PackingField(Member member, int components, boolean matrix, boolean integer) {
}
