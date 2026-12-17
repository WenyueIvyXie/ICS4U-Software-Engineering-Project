import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Scanner;

/**
 * Manages the receiving of boxes and trucks into warehouses.
 * Handles importing data, creating objects, and assigning boxes and trucks to their respective warehouses.
 */
public class ReceivingSystem {
    private final ArrayList<Warehouse> warehouses = new ArrayList<>();
    private final HashMap<Character, BoxType> types = new HashMap<>();
    private boolean loaded = false;

    /**
     * Runs the receiving system menu. Loads the required data files when the system is first accessed and allows the user to input custom boxes or return to the main menu.
     * @param kb the Scanner used to receive user input
     */
    public void runMenu(Scanner kb) {
        if (!loaded) {
            // Read into a temporary system so a failed import can be retried.
            ReceivingSystem data = new ReceivingSystem();
            try {
                System.out.println("Enter file name for box types:");
                if (!kb.hasNextLine()) return;
                data.loadTypes(new File(kb.nextLine().trim()));
                System.out.println("Enter file name for warehouses, trucks and boxes:");
                if (!kb.hasNextLine()) return;
                data.loadData(new File(kb.nextLine().trim()));
            } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException e) {
                System.out.println("Import failed: " + e.getMessage());
                return;
            }
            types.putAll(data.types);
            warehouses.addAll(data.warehouses);
            loaded = true;
            int boxCount = 0, truckCount = 0;
            for (Warehouse warehouse : warehouses) {
                boxCount += warehouse.getBoxes().size();
                truckCount += warehouse.getTrucks().size();
                for (Truck truck : warehouse.getTrucks()) boxCount += truck.getBoxes().size();
            }
            System.out.println("Loaded " + boxCount + " boxes, " + truckCount
                    + " trucks, " + warehouses.size() + " warehouses.");
        }
        while (true) {
            System.out.println("Would you like to input custom boxes? (y/n)");
            if (!kb.hasNextLine()) return;
            String choice = kb.nextLine().trim();
            if (choice.equalsIgnoreCase("n")) {
                System.out.println("Returning to main menu...");
                return;
            }
            if (!choice.equalsIgnoreCase("y")) continue;
            System.out.println("Enter box ID:");
            if (!kb.hasNextLine()) return;
            String id = kb.nextLine().trim();
            System.out.println("Enter box type:");
            if (!kb.hasNextLine()) return;
            String typeName = kb.nextLine().trim();
            System.out.println("Enter box weight:");
            if (!kb.hasNextLine()) return;
            try {
                double weight = Double.parseDouble(kb.nextLine().trim());
                System.out.println("Enter the warehouse ID for this box:");
                if (!kb.hasNextLine()) return;
                int warehouseID = Integer.parseInt(kb.nextLine().trim());
                String error = inputBox(id, typeName.isEmpty() ? ' ' : typeName.charAt(0), weight, warehouseID);
                System.out.println(error == null ? "Box added successfully." : error);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number for the weight and an integer warehouse ID.");
            }
        }
    }

    public void loadTypes(File file) throws IOException {
        for (String[] f : readRecords(file)) {
            //id, length, width, height
            throwIfInvalid(inputType(f[0].charAt(0), Integer.parseInt(f[1]), Integer.parseInt(f[2]),
                    Integer.parseInt(f[3])), f);
        }
    }

    public void loadData(File file) throws IOException {
        for (String[] f : readRecords(file)) {
            String error = null;
            if (f[0].equals("WAREHOUSE")) {
                //id, length, width
                error = inputWarehouse(Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3]));
            } else if (f[0].equals("TRUCK")) {
                //truckID, warehouseID, length, width, height, maxWeight
                error = inputTruck(f[1], Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                        Integer.parseInt(f[5]), Double.parseDouble(f[6]));
            } else if (f[0].equals("BOX")) {
                //boxID, type, boxWeight, warehouseID
                error = inputBox(f[1], f[2].charAt(0), Double.parseDouble(f[3]), Integer.parseInt(f[4]));
            } else if (f[0].equals("LOAD")) {
                //boxID, type, boxWeight, truckID, x, y
                error = inputLoadedBox(f[1], f[2].charAt(0), Double.parseDouble(f[3]), f[4],
                        Integer.parseInt(f[5]), Integer.parseInt(f[6]));
            }
            throwIfInvalid(error, f);
        }
        warehouses.sort(Comparator.comparingInt(Warehouse::getId));
    }

    private static List<String[]> readRecords(File file) throws IOException {
        List<String[]> records = new ArrayList<>();
        for (String line : Files.readAllLines(file.toPath())) {
            line = line.strip();
            if (!line.isEmpty() && !line.startsWith("#")) {
                records.add(line.split("\\s+"));
            }
        }
        return records;
    }

    private static void throwIfInvalid(String error, String[] record) {
        if (error != null) {
            throw new IllegalArgumentException(error + " Record: " + String.join(" ", record));
        }
    }

    /**
     * Creates a new BoxType using the specified dimensions and identifier, then stores it in the system's collection of box types.
     * @param typeId the single-character identifier of the box type
     * @param typeLength the length of the box type
     * @param typeWidth the width of the box type
     * @param typeHeight the height of the box type
     * @return null if the type was created, otherwise the reason it was rejected
     */
    public String inputType(char typeId, int typeLength, int typeWidth, int typeHeight) {
        if (Character.isWhitespace(typeId) || typeLength <= 0 || typeWidth <= 0 || typeHeight <= 0) {
            return "Invalid box type ID or dimensions.";
        }
        if (types.containsKey(typeId)) {
            return "Duplicate box type: " + typeId;
        }
        types.put(typeId, new BoxType(typeId, typeLength, typeWidth, typeHeight));
        return null;
    }

    /**
     * Creates a warehouse with the specified dimensions and ID, then adds it to the system if its dimensions are valid and its ID is not already in use.
     * @param warehouseID the unique identifier of the warehouse
     * @param warehouseLength the length of the warehouse
     * @param warehouseWidth the width of the warehouse
     * @return null if the warehouse was created, otherwise the reason it was rejected
     */
    public String inputWarehouse(int warehouseID, int warehouseLength, int warehouseWidth) {
        if (warehouseLength <= 0 || warehouseWidth <= 0) {
            return "Invalid warehouse dimensions.";
        }
        if (getWarehouse(warehouseID) != null) {
            return "Duplicate warehouse ID: " + warehouseID;
        }
        warehouses.add(new Warehouse(warehouseID, warehouseLength, warehouseWidth));
        return null;
    }

    /**
     * Creates a box using the specified ID, type, and weight and stores it in the specified warehouse.
     * Rejects boxes with invalid information, duplicate IDs, unknown box types, or no room in the warehouse.
     * @param boxID the unique identifier of the box
     * @param typeId the identifier of the box type
     * @param boxWeight the weight of the box
     * @param warehouseID the ID of the destination warehouse
     * @return null if the box was successfully stored, otherwise the reason it was rejected
     */
    public String inputBox(String boxID, char typeId, double boxWeight, int warehouseID) {
        boxID = boxID.trim();
        if (boxID.isEmpty() || boxWeight <= 0) {
            return "Invalid ID or weight: " + boxID;
        }
        if (findBoxOwner(boxID) != null) {
            return "Duplicate box ID: " + boxID;
        }
        BoxType type = types.get(typeId);
        if (type == null) {
            return "Unknown box type: " + typeId;
        }
        Warehouse warehouse = getWarehouse(warehouseID);
        if (warehouse == null) {
            return "Warehouse not found: " + warehouseID;
        }
        return warehouse.addBox(new Box(type, boxID, boxWeight)) ? null : "No room in the warehouse.";
    }

    public String inputLoadedBox(String boxID, char typeId, double boxWeight, String truckID, int x, int y) {
        boxID = boxID.trim();
        if (boxID.isEmpty() || boxWeight <= 0) {
            return "Invalid ID or weight: " + boxID;
        }
        if (findBoxOwner(boxID) != null) {
            return "Duplicate box ID: " + boxID;
        }
        BoxType type = types.get(typeId);
        if (type == null) {
            return "Unknown box type: " + typeId;
        }
        Truck truck = findTruck(truckID);
        if (truck == null) {
            return "Truck not found: " + truckID;
        }
        return truck.addBox(new Box(type, boxID, boxWeight), x, y) ? null : "Box does not fit on truck " + truckID + ".";
    }

    /**
     * Creates a truck with the specified dimensions, weight capacity, and ID and assigns it to a warehouse.
     * Rejects trucks with invalid information or duplicate IDs.
     * @param truckID the unique identifier of the truck
     * @param warehouseID the ID of the warehouse the truck belongs to
     * @param truckLength the length of the truck
     * @param truckWidth the width of the truck
     * @param truckHeight the height of the truck
     * @param maxWeight the maximum weight capacity of the truck
     * @return null if the truck was successfully created, otherwise the reason it was rejected
     */
    public String inputTruck(String truckID, int warehouseID, int truckLength, int truckWidth, int truckHeight,
                             double maxWeight) {
        truckID = truckID.trim();
        if (truckID.isEmpty() || truckLength <= 0 || truckWidth <= 0
                || truckHeight <= 0 || maxWeight <= 0) {
            return "Invalid truck ID, dimensions, or maximum weight.";
        }
        if (findTruck(truckID) != null) {
            return "Duplicate truck ID: " + truckID;
        }
        Warehouse warehouse = getWarehouse(warehouseID);
        if (warehouse == null) {
            return "Warehouse not found: " + warehouseID;
        }
        warehouse.addTruck(new Truck(truckID, truckLength, truckWidth, truckHeight, maxWeight));
        return null;
    }

    public ArrayList<Warehouse> getWarehouses() {
        return this.warehouses;
    }

    public HashMap<Character, BoxType> getTypes() {
        return this.types;
    }

    public Warehouse getWarehouse(int id) {
        for (Warehouse warehouse : warehouses) {
            if (warehouse.getId() == id) {
                return warehouse;
            }
        }
        return null;
    }

    public Truck findTruck(String id) {
        for (Warehouse warehouse : warehouses) {
            Truck truck = warehouse.findTruck(id);
            if (truck != null) {
                return truck;
            }
        }
        return null;
    }

    public Warehouse findBoxOwner(String boxID) {
        for (Warehouse warehouse : warehouses) {
            if (warehouse.findBox(boxID) != null) {
                return warehouse;
            }
            for (Truck truck : warehouse.getTrucks()) {
                if (truck.findBox(boxID) != null) {
                    return truck;
                }
            }
        }
        return null;
    }

    /**
     * Removes a box from whichever warehouse or truck holds it.
     * @param boxID the ID of the box to remove
     * @return null if the box was removed, otherwise the reason it was not
     */
    public String removeBox(String boxID) {
        Warehouse owner = findBoxOwner(boxID);
        if (owner == null) {
            return "Box " + boxID + " not found.";
        }
        owner.removeBox(owner.findBox(boxID));
        return null;
    }

    /**
     * Removes a truck from the receiving system and its assigned warehouse.
     * A truck cannot be removed while it still contains boxes.
     *
     * @param truckID the ID of the truck to remove
     * @return null if the truck was removed, otherwise the reason it was not
     */
    public String removeTruck(String truckID) {
        for (Warehouse warehouse : warehouses) {
            Truck truck = warehouse.findTruck(truckID);
            if (truck != null) {
                if (!truck.getBoxes().isEmpty()) {
                    return "Unload the truck first.";
                }
                warehouse.removeTruck(truck);
                return null;
            }
        }
        return "Truck " + truckID + " not found.";
    }
}
