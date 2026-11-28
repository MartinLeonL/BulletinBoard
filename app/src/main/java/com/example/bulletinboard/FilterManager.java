package com.example.bulletinboard;

import java.util.HashSet;
import java.util.Set;

public class FilterManager {

    private static Set<String> activeCategories = new HashSet<>();

    static {
        resetToAll();
    }

    public static void resetToAll() {
        activeCategories.clear();
        activeCategories.add("CLUB");
        activeCategories.add("FOOD");
        activeCategories.add("SPORT");
        activeCategories.add("SOCIAL");
        activeCategories.add("STUDENT GOV");
        activeCategories.add("OTHER");
    }

    public static Set<String> getActiveCategories() {
        return new HashSet<>(activeCategories);
    }

    public static void setActiveCategories(Set<String> categories) {
        activeCategories = new HashSet<>(categories);
    }

    public static boolean isCategoryActive(String category) {
        if (category == null || category.trim().isEmpty()) {
            return activeCategories.contains("OTHER");
        }
        return activeCategories.contains(category.trim().toUpperCase());
    }
}