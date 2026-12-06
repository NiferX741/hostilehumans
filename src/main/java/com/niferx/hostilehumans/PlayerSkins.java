package com.niferx.hostilehumans;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerSkins {
    public static final int FALLBACKS = 12;
    private static final Set<String> EXTRA = ConcurrentHashMap.newKeySet();

    private PlayerSkins() {}

    public static boolean valid(String name) {
        if (name == null || name.isEmpty() || name.length() > 16) {
            return false;
        }
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_';
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    public static void note(String name) {
        if (valid(name)) {
            EXTRA.add(name);
        }
    }

    public static String pick(Random random, Set<String> used) {
        List<String> pool = pool();
        if (pool.isEmpty()) {
            String builtin = "builtin:" + random.nextInt(FALLBACKS);
            used.add(builtin);
            return builtin;
        }
        for (int attempt = 0; attempt < 8; attempt++) {
            String name = pool.get(random.nextInt(pool.size()));
            if (used.add(name.toLowerCase(Locale.ROOT))) {
                return name;
            }
        }
        return pool.get(random.nextInt(pool.size()));
    }

    private static List<String> pool() {
        List<String> pool = new ArrayList<String>();
        for (String name : Config.PLAYERS.get()) {
            if (valid(name)) {
                pool.add(name);
            }
        }
        pool.addAll(EXTRA);
        return pool;
    }
}
