package tech.templar.util.cache;

import java.util.List;

public record BrandTokensCache(String realBrand, String serverIp, List<String> tokens) {
}
