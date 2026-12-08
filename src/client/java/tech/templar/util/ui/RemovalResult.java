package tech.templar.util.ui;

import java.util.List;

public record RemovalResult(List<String> removed, List<String> failed) {
}
