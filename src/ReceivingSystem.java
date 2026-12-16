import java.util.ArrayList;
import java.util.HashMap;
import java.util.Scanner;



import java.io.File;
import java.io.FileReader;
import java.io.BufferedReader;
import java.io.IOException;

/**
 * Manages the receiving of boxes and trucks into warehouses.
 * Handles importing data, creating objects, and assigning boxes and trucks to their respective warehouses.
 */
public class ReceivingSystem {
    private ArrayList<Box> boxes;
    private ArrayList<Truck> trucks;
    private ArrayList<Warehouse> warehouses;
    private HashMap<String, BoxType> types;
    /**
     * Constructs a ReceivingSystem and initializes empty collections for boxes, trucks, warehouses, and box types.
     */
    public ReceivingSystem() {
        this.boxes = new ArrayList<>();
        this.trucks = new ArrayList<>();
        this.warehouses = new ArrayList<>();
        this.types = new HashMap<>();
    }
    private boolean loaded = false;

    /**
     * Runs the receiving system menu. Loads the required data files when the system is first accessed and allows the user to input custom boxes or return to the main menu.
     * @param kb the Scanner used to receive user input
     */
    public void runMenu(Scanner kb) {
        if (!loaded) {
            // Read into a temporary system so a failed import can be retried.
            ReceivingSystem data = new ReceivingSystem();
            String[] labels = {"box types", "warehouses", "boxes", "trucks"};
            String[] keys = {"boxtype", "warehouse", "box", "truck"};
            try {
                for (int i = 0; i < keys.length; i++) {
                    System.out.println("Enter file name for " + labels[i] + ":");
                    if (!kb.hasNextLine()) return;
                    data.loadFile(new File(kb.nextLine().trim()), keys[i]);
                }
            } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException e) {
                System.out.println("Import failed: " + e.getMessage());
                return;
            }
            types.putAll(data.types);
            boxes.addAll(data.boxes);
            trucks.addAll(data.trucks);
            warehouses.addAll(data.warehouses);
            loaded = true;
            System.out.println("Loaded " + boxes.size() + " boxes, " + trucks.size()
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
            String name = kb.nextLine().trim();
            System.out.println("Enter box weight:");
            if (!kb.hasNextLine()) return;
            try {
                int weight = Integer.parseInt(kb.nextLine().trim());
                if (inputBox(id, name, weight)) {
                    System.out.println("Box added successfully.");
                    boolean validWarehouse = false;
                    while (!validWarehouse) {
                        System.out.println("Enter the warehouse ID for this box:");
                        if (!kb.hasNextLine()) return;
                        try {
                            int warehouseID = Integer.parseInt(kb.nextLine().trim());
                            for (Warehouse warehouse : warehouses) {
                                if (warehouse.getWarehouseID() == warehouseID) {
                                    addBox(boxes.get(boxes.size() - 1), warehouseID);
                                    validWarehouse = true;
                                }
                            }
                            if (!validWarehouse) {
                                System.out.println("Warehouse not found. Please try again.");
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("Please enter a valid integer warehouse ID.");
                        }
                    }
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer weight.");
            }
        }
    }

    /**
     * Reads a file and creates the corresponding objects based on the specified file type. Assigns boxes and trucks to warehouses according to the separator lines in their respective files.
     * @param file the file containing the data to import
     * @param fileType the type of data being imported
     * @throws IOException if an error occurs while reading the file
     * @throws IllegalArgumentException if the file type or its data is invalid
     */
    public void loadFile(File file, String fileType) throws IOException {
        if (!fileType.equals("boxtype") && !fileType.equals("warehouse") && !fileType.equals("box") && !fileType.equals("truck")) {
            throw new IllegalArgumentException("Unknown file type: " + fileType);
        }
        int warehouseIndex = 0;
        int separatorCount = 0;
        //reads the files and for each line calls the method to make an object
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            //sort boxes and trucks into warehouses based on the separator lines
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                if (line.equals("-")) {
                    if (fileType.equals("box") || fileType.equals("truck")) {
                        warehouseIndex++;
                        separatorCount++;
                        if (warehouseIndex >= warehouses.size()) {
                            throw new IllegalArgumentException("More warehouse groups than available warehouses in " + file.getName());
                        }
                        continue;
                    } else {
                        throw new IllegalArgumentException("Unexpected warehouse separator in " + file.getName());
                    }
                }
                //parse the line and create the appropriate object (box, truck, warehouse, or boxtype)
                int firstComma = line.indexOf(",");
                int secondComma = line.indexOf(",", firstComma + 1);
                if (fileType.equals("boxtype")) {
                    int thirdComma = line.indexOf(",", secondComma + 1);
                    if (firstComma == -1 || secondComma == -1 || thirdComma == -1) {
                        throw new IllegalArgumentException("Invalid box type record: " + line);
                    }
                    int typeLength = Integer.parseInt(line.substring(0, firstComma));
                    int typeWidth = Integer.parseInt(line.substring(firstComma + 1, secondComma));
                    int typeHeight = Integer.parseInt(line.substring(secondComma + 1, thirdComma));
                    String typeName = line.substring(thirdComma + 1);
                    //typeLength, typeWidth, typeHeight, typeName
                    inputType(typeLength, typeWidth, typeHeight, typeName);
                } else if (fileType.equals("box")) {
                    if (firstComma == -1 || secondComma == -1) {
                        throw new IllegalArgumentException("Invalid box record: " + line);
                    }
                    //boxID, type, boxWeight
                    String boxID = line.substring(0, firstComma);
                    String typeName = line.substring(firstComma + 1, secondComma);
                    int boxWeight = Integer.parseInt(line.substring(secondComma + 1));
                    if (!inputBox(boxID, typeName, boxWeight)) {
                        throw new IllegalArgumentException("Invalid box record: " + line);
                    }

                    Box box = boxes.get(boxes.size() - 1);
                    int warehouseID = warehouses.get(warehouseIndex).getWarehouseID();
                    addBox(box, warehouseID);
                } else if (fileType.equals("truck")) {
                    int thirdComma = line.indexOf(",", secondComma + 1);
                    int fourthComma = line.indexOf(",", thirdComma + 1);
                    if (firstComma == -1 || secondComma == -1 || thirdComma == -1 || fourthComma == -1) {
                        throw new IllegalArgumentException("Invalid truck record: " + line);
                    }
                    //width,length,height,maxWeight,truckID
                    int truckWidth = Integer.parseInt(line.substring(0, firstComma));
                    int truckLength = Integer.parseInt(line.substring(firstComma + 1, secondComma));
                    int truckHeight = Integer.parseInt(line.substring(secondComma + 1, thirdComma));
                    int maxWeight = Integer.parseInt(line.substring(thirdComma + 1, fourthComma));
                    String truckID = line.substring(fourthComma + 1);
                    if (!inputTruck(truckLength, truckWidth, maxWeight, truckHeight, truckID)) {
                        throw new IllegalArgumentException("Invalid truck record: " + line);
                    }
                    Truck truck = trucks.get(trucks.size() - 1);
                    int warehouseID = warehouses.get(warehouseIndex).getWarehouseID();
                    addTruck(truck, warehouseID);
                } else if (fileType.equals("warehouse")) {
                    if (firstComma == -1 || secondComma == -1) {
                        throw new IllegalArgumentException("Invalid warehouse record: " + line);
                    }
                    //width,length,warehouseID
                    int warehouseWidth = Integer.parseInt(line.substring(0, firstComma));
                    int warehouseLength = Integer.parseInt(line.substring(firstComma + 1, secondComma));
                    int warehouseID = Integer.parseInt(line.substring(secondComma + 1));
                    if (!inputWarehouse(warehouseLength, warehouseWidth, warehouseID)) {
                        throw new IllegalArgumentException("Invalid warehouse record: " + line);
                    }
                }
            }
        }
        if (fileType.equals("box") || fileType.equals("truck")) {
            if (separatorCount != warehouses.size() - 1) {
                throw new IllegalArgumentException(
                    "The number of warehouse groups in " + file.getName()
                    + " does not match the number of warehouses."
                );
            }
        }
    }

    /**
     * Creates a new BoxType using the specified dimensions and name, then stores it in the system's collection of box types.
     * @param typeLength the length of the box type
     * @param typeWidth the width of the box type
     * @param typeHeight the height of the box type
     * @param typeName the name of the box type
     */
    public void inputType(int typeLength, int typeWidth, int typeHeight, String typeName) {
        BoxType type = new BoxType(typeLength, typeWidth, typeHeight);
        types.put(typeName.trim(), type);
    }

    /**
     * Finds a box type using its name. If the name represents dimensions in the format length x width x height, a new BoxType is created and stored in the system.
     * @param name the name or dimension-based identifier of the box type
     * @return the matching BoxType, or null if the type cannot be resolved
     */
    public BoxType resolveBoxType(String name) {
        name = name.trim();
        if (types.containsKey(name)) 
            return types.get(name);
        if (!name.matches("[0-9]+[xX][0-9]+[xX][0-9]+")) 
            return null;
        String[] parts = name.split("[xX]");
        try {
            int length = Integer.parseInt(parts[0]);
            int width = Integer.parseInt(parts[1]);
            int height = Integer.parseInt(parts[2]);
            if (length <= 0 || width <= 0 || height <= 0) return null;
            inputType(length, width, height, name);
            return types.get(name);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Creates a warehouse with the specified dimensions and ID, then adds it to the system if its dimensions are valid and its ID is not already in use.
     * @param warehouseLength the length of the warehouse
     * @param warehouseWidth the width of the warehouse
     * @param warehouseID the unique identifier of the warehouse
     * @return true if the warehouse was successfully created, false otherwise
     */
    public boolean inputWarehouse(int warehouseLength, int warehouseWidth, int warehouseID) {
        if (warehouseLength <= 0 || warehouseWidth <= 0) {
            System.out.println("Invalid warehouse dimensions.");
            return false;
        }

        for (Warehouse existing : warehouses) {
            if (existing.getWarehouseID() == warehouseID) {
                System.out.println("Duplicate warehouse ID: " + warehouseID);
                return false;
            }
        }

        Warehouse warehouse = new Warehouse(warehouseLength, warehouseWidth, warehouseID);
        warehouses.add(warehouse);
        return true;
        
    }

    /**
     * Creates a box using the specified ID, type, and weight.
     * Rejects boxes with invalid information, duplicate IDs, or unknown box types. 
     * Updates the corresponding box type count.
     * @param boxID the unique identifier of the box
     * @param typeName the name of the box type
     * @param boxWeight the weight of the box
     * @return true if the box was successfully created, false otherwise
     */
    public boolean inputBox(String boxID, String typeName, int boxWeight) {
        boxID = boxID.trim();
        if (boxID.isEmpty() || boxWeight <= 0) {
            System.out.println("Invalid ID or weight: " + boxID);
            return false;
        }
        for (Box existing : boxes) {
            if (existing.getBoxID().equals(boxID)) {
                System.out.println("Duplicate box ID: " + boxID);
                return false;
            }
        }
        BoxType type = resolveBoxType(typeName);
        if (type == null) {
            System.out.println("Skipped " + boxID + ": unknown type " + typeName);
            return false;
        }
        Box box = new Box(boxID, type, boxWeight);
        boxes.add(box);
        type.incrementTypeCount();
        return true;
    }

    /**
     * Creates a truck with the specified dimensions, weight capacity, and ID.
     * Rejects trucks with invalid information or duplicate IDs.
     * @param truckLength the length of the truck
     * @param truckWidth the width of the truck
     * @param maxWeight the maximum weight capacity of the truck
     * @param truckHeight the height of the truck
     * @param truckID the unique identifier of the truck
     * @return true if the truck was successfully created, false otherwise
     */
    public boolean inputTruck(int truckLength, int truckWidth, int maxWeight, int truckHeight, String truckID) {
        //creates a new truck with the given attributes and adds it to the list of trucks
        truckID = truckID.trim();
        if (truckID.isEmpty() || truckLength <= 0 || truckWidth <= 0
                || truckHeight <= 0 || maxWeight <= 0) {
            System.out.println("Invalid truck ID, dimensions, or maximum weight.");
            return false;
        }
        for (Truck existing : trucks) {
            if (existing.getTruckID().equals(truckID)) {
                System.out.println("Duplicate truck ID: " + truckID);
                return false;
            }
        }
        Truck truck = new Truck(truckLength, truckWidth, maxWeight, truckHeight, truckID);
        trucks.add(truck);
        return true;
    }
    
    public ArrayList<Box> getBoxes() {
        return this.boxes;
    }

    public ArrayList<Truck> getTrucks() {
        return this.trucks;
    }

    public ArrayList<Warehouse> getWarehouses() {
        return this.warehouses;
    }

    public HashMap<String, BoxType> getTypes() {
        return this.types;
    }

    /**
     * Assigns an existing box in the receiving system to the warehouse with the specified ID. 
     * Prevents boxes from being assigned to multiple warehouses.
     * @param box the box to assign
     * @param warehouseID the ID of the destination warehouse
     */
    public void addBox(Box box, int warehouseID) {
        //check if the box exists
        if (!boxes.contains(box)) {
            System.out.println("This box does not belong to this Receiving System.");
            return;
        }

        //check whether the box is already assigned
        for (Warehouse warehouse : warehouses) {
            if (warehouse.boxes.contains(box)) {
                System.out.println("This box has already been assigned to a warehouse.");
                return;
            }
        }

        //find the warehouse with the given ID and add the box to it
        for (Warehouse warehouse : warehouses) {
            if (warehouse.getWarehouseID() == warehouseID) {
                warehouse.boxes.add(box);
                return;
            }
        }

        System.out.println("Warehouse not found: " + warehouseID);
    }

    /**
     * Assigns an existing truck in the receiving system to the warehouse with the specified ID. 
     * Prevents trucks from being assigned tomultiple warehouses.
     * @param truck the truck to assign
     * @param warehouseID the ID of the destination warehouse
     */
    public void addTruck(Truck truck, int warehouseID) {
        //check if the truck exists
        if (!trucks.contains(truck)) {
            System.out.println("This truck does not belong to this Receiving System.");
            return;
        }

        //check whether the truck is already assigned
        for (Warehouse warehouse : warehouses) {
            if (warehouse.trucks.contains(truck)) {
                System.out.println("This truck has already been assigned to a warehouse.");
                return;
            }
        }

        //find the warehouse with the given ID and add the truck to it
        for (Warehouse warehouse : warehouses) {
            if (warehouse.getWarehouseID() == warehouseID) {
                warehouse.trucks.add(truck);
                return;
            }
        }

        System.out.println("Warehouse not found: " + warehouseID);
    }

    /**
     * Removes a box from the receiving system and its assigned warehouse.
     * If the box is currently assigned to a truck, it is also removed from that truck. 
     * Updates the corresponding box type count.
     * @param box the box to remove
     */
    public void removeBox(Box box) {
        //find the warehouse that contains the box and remove it from the warehouse
        for (Warehouse warehouse : warehouses) {
            if (warehouse.boxes.contains(box)) {
                warehouse.boxes.remove(box);
            }
        }
        //remove from list
        if (boxes.remove(box)) {
            if (box.getInTruck() != null) box.getInTruck().removeBox(box);
            box.getType().decrementTypeCount();
        }
    }

    /**
     * Removes a truck from the receiving system and its assigned warehouse.
     * A truck cannot be removed while it still contains boxes.
     *
     * @param truck the truck to remove
     */
    public void removeTruck(Truck truck) {
        if (!trucks.contains(truck)) {
            System.out.println("This truck does not belong to this Receiving System.");
            return;
        }
        if (!truck.getBoxes().isEmpty()) {
            System.out.println("Unload the truck first.");
            return;
        }
        //find the warehouse that contains the truck and remove it from the warehouse
        for (Warehouse warehouse : warehouses) {
            if (warehouse.trucks.contains(truck)) {
                warehouse.trucks.remove(truck);
            }
        }
        //remove from list
        trucks.remove(truck);
    }
}
