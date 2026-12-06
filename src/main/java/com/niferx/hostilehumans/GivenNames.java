package com.niferx.hostilehumans;

import java.util.Random;
import java.util.Set;

public final class GivenNames {
    private static final String[] NAMES = {
            "Lucas", "Emma", "Léa", "Hugo", "Chloé", "Louis", "Jade", "Gabriel",
            "Manon", "Adam", "Inès", "Raphaël", "Lina", "Noah", "Camille", "Nathan",
            "Zoé", "Tom", "Sarah", "Ethan", "Mia", "Paul", "Anna", "Jules",
            "Rose", "Arthur", "Lola", "Théo", "Alice", "Enzo", "Clara", "Maël",
            "Eva", "Sacha", "Nina", "Axel", "Léna", "Timéo", "Juliette", "Nolan",
            "Louise", "Léonie", "Mathis", "Agathe", "Noé", "Louna", "Aaron", "Iris",
            "Eliott", "Capucine", "Malo", "Jeanne", "Oscar", "Margot", "Sacha", "Eden"
    };

    private GivenNames() {}

    public static String pick(Random random, Set<String> used) {
        for (int attempt = 0; attempt < 8; attempt++) {
            String name = NAMES[random.nextInt(NAMES.length)];
            if (used.add(name)) {
                return name;
            }
        }
        return NAMES[random.nextInt(NAMES.length)];
    }
}
