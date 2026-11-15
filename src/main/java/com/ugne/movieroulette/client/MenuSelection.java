package com.ugne.movieroulette.client;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MenuSelection {

    private MenuSelection() {
    }

    public static <T> List<T> select(String text, List<T> options) {
        Set<Integer> numbers = new LinkedHashSet<>();

        for (String part : text.split(",", -1)) {
            int number;

            try {
                number = Integer.parseInt(part.trim());
            } catch (NumberFormatException e) {
                return List.of();
            }

            if (number < 1 || number > options.size()) {
                return List.of();
            }

            numbers.add(number);
        }

        List<T> selected = new ArrayList<>();

        for (int number : numbers) {
            selected.add(options.get(number - 1));
        }

        return selected;
    }
}
