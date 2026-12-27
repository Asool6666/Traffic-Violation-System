package op.otv;

import java.util.*;

public class OUTILITY {
    record Driver(String licence, String name, int age, String type, int previous) {}
    private final List<Driver> drivers = new ArrayList<>();
    private final Scanner keys = new Scanner(System.in);

    private String read(String field) {
        System.out.print(field + " > ");
        return keys.nextLine().trim();
    }

    private void add() {
        String id = read("Licence").toUpperCase(Locale.ROOT);
        if (!id.matches("L[0-9]{3}")) {
            System.out.println("Invalid licence.");
            return;
        }
        for (Driver d : drivers) {
            if (d.licence().equals(id)) {
                System.out.println("Licence already saved.");
                return;
            }
        }
        try {
            String name = read("Name");
            int age = Integer.parseInt(read("Age"));
            String type = read("Type");
            int count = Integer.parseInt(read("Previous"));
            if (name.isBlank() || type.isBlank() || age <= 0 || count < 0) {
                System.out.println("Check name, type, age and history.");
                return;
            }
            drivers.add(new Driver(id, name, age, type, count));
            System.out.println("Saved " + id);
        } catch (NumberFormatException ex) {
            System.out.println("Enter whole numbers for age and history.");
        }
    }

    private void display() {
        if (drivers.isEmpty()) System.out.println("No drivers.");
        for (Driver d : drivers) {
            System.out.println(d.licence() + " | " + d.name() + " | age "
                + d.age() + " | " + d.type() + " | previous " + d.previous());
        }
    }

    private void remove() {
        // Names can repeat. Only the licence identifies a record.
        String id = read("Remove licence").toUpperCase(Locale.ROOT);
        boolean found = drivers.removeIf(d -> d.licence().equals(id));
        System.out.println(found ? "Removed " + id : "Licence not found.");
    }

    public static void main(String[] args) {
        OUTILITY app = new OUTILITY();
        while (true) {
            switch (app.read("1 Add   2 Display   3 Remove   4 Exit")) {
                case "1" -> app.add();
                case "2" -> app.display();
                case "3" -> app.remove();
                case "4" -> { return; }
                default -> System.out.println("Choose 1 to 4.");
            }
        }
    }
}
