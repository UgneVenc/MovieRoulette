package com.ugne.movieroulette.client;

import java.util.Scanner;

public class ConsoleInput {

    private final Scanner scanner = new Scanner(System.in);

    public int readInt(String message, int min, int max) {

        while (true) {
            System.out.print(message);

            try {
                int number = Integer.parseInt(scanner.nextLine().trim());

                if (number >= min && number <= max) {
                    return number;
                }

            } catch (NumberFormatException e) {

            }

            System.out.println("Neteisingas pasirinkimas. Bandykite dar kartą.");
        }
    }

    public String readText(String message) {

        while (true) {
            System.out.print(message);
            String text = scanner.nextLine().trim();

            if (!text.isEmpty()) {
                return text;
            }

            System.out.println("Laukas negali būti tuščias.");
        }
    }
}
