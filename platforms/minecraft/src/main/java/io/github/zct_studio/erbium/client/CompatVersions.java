package io.github.zct_studio.erbium.client;

import java.util.Optional;

final class CompatVersions {
    private CompatVersions() {}

    static String installed(String id) {
        try {
            return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(id)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse(null);
        } catch (NoClassDefFoundError absent) {
            for (String loader : new String[] { "net.neoforged.fml.ModList", "net.minecraftforge.fml.ModList" }) {
                try {
                    var type = Class.forName(loader);
                    var list = type.getMethod("get").invoke(null);
                    var mod = (Optional<?>) type.getMethod("getModContainerById", String.class).invoke(list, id);
                    if (mod.isEmpty()) return null;
                    var container = mod.get();
                    var info = container.getClass().getMethod("getModInfo").invoke(container);
                    return info.getClass().getMethod("getVersion").invoke(info).toString();
                } catch (ReflectiveOperationException ignored) {
                    // Try the other FML implementation.
                }
            }
            return null;
        }
    }

    static boolean matches(String version, String selector) {
        for (String raw : selector.split(";")) {
            String part = raw.strip();
            if (part.startsWith("[") || part.startsWith("(")) {
                if (!part.endsWith("]") && !part.endsWith(")")) continue;
                String[] bounds = part.substring(1, part.length() - 1).split(",", -1);
                if (bounds.length == 1 && part.startsWith("[") && part.endsWith("]")
                    && version.equals(bounds[0].strip())) return true;
                if (bounds.length == 2 && within(version, bounds, part.startsWith("["), part.endsWith("]"))) return true;
            } else if (part.contains("~")) {
                String[] bounds = part.split("~", -1);
                if (bounds.length == 2 && within(version, bounds, true, true)) return true;
            } else if (version.equals(part)) return true;
        }
        return false;
    }

    private static boolean within(String version, String[] bounds, boolean lowerInclusive, boolean upperInclusive) {
        String lower = bounds[0].strip(), upper = bounds[1].strip();
        return (lower.isEmpty() || compare(version, lower) >= (lowerInclusive ? 0 : 1))
            && (upper.isEmpty() || compare(version, upper) <= (upperInclusive ? 0 : -1));
    }

    private static int compare(String first, String second) {
        String[] a = first.split("\\+", 2)[0].split("-", 2);
        String[] b = second.split("\\+", 2)[0].split("-", 2);
        int core = compareParts(a[0], b[0]);
        if (core != 0) return core;
        if (a.length != b.length) return Integer.compare(b.length, a.length);
        return a.length == 1 ? 0 : compareParts(a[1], b[1]);
    }

    private static int compareParts(String first, String second) {
        var a = first.split("[._]");
        var b = second.split("[._]");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            String x = i < a.length ? a[i] : "0", y = i < b.length ? b[i] : "0";
            int result = x.matches("[0-9]+") && y.matches("[0-9]+")
                ? new java.math.BigInteger(x).compareTo(new java.math.BigInteger(y)) : x.compareToIgnoreCase(y);
            if (result != 0) return Integer.signum(result);
        }
        return 0;
    }
}
