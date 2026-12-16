import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class Main {
    public static void main(String[] args) throws IOException {
        ArrayList<BoxType> types = loadTypes("types.txt");
        List<Warehouse> warehouses = loadWarehouses("data.txt", types);
        PlacementSystem placement = new PlacementSystem(warehouses, types);
        DisplaySystem display = new DisplaySystem(placement);
        display.start();
    }

    static ArrayList<BoxType> loadTypes(String path) throws IOException {
        ArrayList<BoxType> types = new ArrayList<>();
        for (String[] f : readRecords(path)) {
            types.add(new BoxType(f[0].charAt(0), Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3])));
        }
        return types;
    }

    static List<Warehouse> loadWarehouses(String path, ArrayList<BoxType> types) throws IOException {
        Map<Integer, Warehouse> warehouses = new TreeMap<>();
        Map<String, Truck> trucks = new HashMap<>();
        for (String[] f : readRecords(path)) {
            if (f[0].equals("WAREHOUSE")) {
                int id = Integer.parseInt(f[1]);
                warehouses.put(id, new Warehouse(id, Integer.parseInt(f[2]), Integer.parseInt(f[3])));
            } else if (f[0].equals("TRUCK")) {
                int warehouseId = Integer.parseInt(f[2]);
                Truck truck = new Truck(f[1], Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                        Integer.parseInt(f[5]), Double.parseDouble(f[6]));
                trucks.put(truck.getTruckId(), truck);
                warehouses.get(warehouseId).addTruck(truck);
            } else if (f[0].equals("BOX")) {
                int warehouseId = Integer.parseInt(f[4]);
                warehouses.get(warehouseId).addBox(parseBox(f, types));
            } else if (f[0].equals("LOAD")) {
                trucks.get(f[4]).addBox(parseBox(f, types), Integer.parseInt(f[5]), Integer.parseInt(f[6]));
            }
        }
        return new ArrayList<>(warehouses.values());
    }

    private static Box parseBox(String[] f, ArrayList<BoxType> types) {
        char typeId = f[2].charAt(0);
        for (BoxType type : types) {
            if (type.id() == typeId) {
                return new Box(type, f[1], Double.parseDouble(f[3]));
            }
        }
        throw new IllegalArgumentException("Unknown box type: " + typeId);
    }

    private static List<String[]> readRecords(String path) throws IOException {
        List<String[]> records = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of(path))) {
            line = line.strip();
            if (!line.isEmpty() && !line.startsWith("#")) {
                records.add(line.split("\\s+"));
            }
        }
        return records;
    }
}
