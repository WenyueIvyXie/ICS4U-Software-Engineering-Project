import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Main {
    public static void main(String[] args) throws IOException {
        if (args.length > 1 || (args.length == 1 && args[0].isBlank())) {
            throw new IllegalArgumentException("Usage: java Main [data-file]");
        }
        DisplaySystem displaySystem = new DisplaySystem();
        String dataPath = args.length == 0 ? "data.txt" : args[0];
        loadFrom(dataPath, displaySystem);
        displaySystem.start();
    }

    // Later replace by receiving and placement system
    static void loadFrom(String path, DisplaySystem display) throws IOException {
        Map<Character, BoxType> types = new HashMap<>();
        Map<Integer, Warehouse> whs = new HashMap<>();
        Map<String, Truck> trks = new HashMap<>();
        Set<String> boxIds = new HashSet<>();

        int lineNumber = 0;
        for (String raw : Files.readAllLines(Path.of(path))) {
            lineNumber++;
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] t = line.split("\\s+");
            try {
                switch (t[0]) {
                    case "BOXTYPE" -> {
                        requireFields(t, 5);
                        char typeId = requireSingleCharacter(t[1]);
                        BoxType boxType = new BoxType(typeId, i(t[2]), i(t[3]), i(t[4]));
                        if (types.putIfAbsent(typeId, boxType) != null) {
                            throw new IllegalArgumentException("Duplicate box type " + typeId + ".");
                        }
                    }
                    case "WAREHOUSE" -> {
                        requireFields(t, 4);
                        Warehouse warehouse = new Warehouse(i(t[1]), i(t[2]), i(t[3]));
                        if (whs.putIfAbsent(warehouse.getId(), warehouse) != null) {
                            throw new IllegalArgumentException("Duplicate warehouse ID " + warehouse.getId() + ".");
                        }
                    }
                    case "TRUCK" -> {
                        requireFields(t, 7);
                        String truckId = requireNonBlank(t[1], "Truck ID");
                        Warehouse warehouse = requireWarehouse(whs, i(t[2]));
                        Truck truck = new Truck(truckId, i(t[3]), i(t[4]), i(t[5]), i(t[6]));
                        if (trks.putIfAbsent(truckId, truck) != null) {
                            throw new IllegalArgumentException("Duplicate truck ID " + truckId + ".");
                        }
                        warehouse.addTruck(truck);
                    }
                    case "BOX" -> {
                        requireFields(t, 5);
                        String boxId = requireUniqueBoxId(boxIds, t[1]);
                        Warehouse warehouse = requireWarehouse(whs, i(t[4]));
                        Box box = new Box(requireType(types, t[2]), boxId, i(t[3]));
                        int[] position = warehouse.findFirstFit(box);
                        if (position == null || position.length < 2) {
                            throw new IllegalArgumentException("Box " + boxId + " does not fit in warehouse.");
                        }
                        box.setPosition(position[0], position[1]);
                        if (!warehouse.addBox(box)) {
                            throw new IllegalArgumentException("Could not place box " + boxId + " in warehouse.");
                        }
                        boxIds.add(boxId);
                    }
                    case "LOAD" -> {
                        requireFields(t, 7);
                        String boxId = requireUniqueBoxId(boxIds, t[1]);
                        Box box = new Box(requireType(types, t[2]), boxId, i(t[3]));
                        Truck truck = trks.get(t[4]);
                        if (truck == null) {
                            throw new IllegalArgumentException("Truck " + t[4] + " was not found.");
                        }
                        if (!truck.addBox(box, i(t[5]), i(t[6]))) {
                            throw new IllegalArgumentException("Box " + boxId + " does not fit on truck " + t[4] + ".");
                        }
                        boxIds.add(boxId);
                    }
                    default -> throw new IllegalArgumentException("Unknown record type " + t[0] + ".");
                }
            } catch (IllegalArgumentException ex) {
                throw new IOException("Invalid data at line " + lineNumber + ": " + ex.getMessage(), ex);
            }
        }

        ArrayList<Warehouse> orderedWarehouses = new ArrayList<>(whs.values());
        orderedWarehouses.sort(Comparator.comparingInt(Warehouse::getId));
        display.setBoxTypes(types);
        display.setWarehouse(orderedWarehouses);
    }

    private static void requireFields(String[] fields, int expectedCount) {
        if (fields.length != expectedCount) {
            throw new IllegalArgumentException(
                    "Expected " + expectedCount + " fields, found " + fields.length + ".");
        }
    }

    private static String requireNonBlank(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank.");
        }
        return value;
    }

    private static char requireSingleCharacter(String value) {
        if (value == null || value.length() != 1 || Character.isWhitespace(value.charAt(0))) {
            throw new IllegalArgumentException("Box type ID must be one non-whitespace character.");
        }
        return value.charAt(0);
    }

    private static BoxType requireType(Map<Character, BoxType> types, String typeId) {
        char id = requireSingleCharacter(typeId);
        BoxType type = types.get(id);
        if (type == null) {
            throw new IllegalArgumentException("Box type " + id + " was not found.");
        }
        return type;
    }

    private static Warehouse requireWarehouse(Map<Integer, Warehouse> warehouses, int id) {
        Warehouse warehouse = warehouses.get(id);
        if (warehouse == null) {
            throw new IllegalArgumentException("Warehouse " + id + " was not found.");
        }
        return warehouse;
    }

    private static String requireUniqueBoxId(Set<String> boxIds, String boxId) {
        if (boxId == null || boxId.isBlank() || boxIds.contains(boxId)) {
            throw new IllegalArgumentException("Box ID is empty or duplicated: " + boxId + ".");
        }
        return boxId;
    }

    private static int i(String s) {
        return Integer.parseInt(s);
    }
}
