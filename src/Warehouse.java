import java.util.ArrayList;

public class Warehouse {
    private final int id;
    private ArrayList<Box> boxes;
    private ArrayList<Truck> trucks;
    private final int length;
    private final int width;

    public Warehouse(int id, int length, int width){
        this.id = id;
        this.length = length;
        this.width = width;
        this.boxes = new ArrayList<>();
        this.trucks = new ArrayList<>();
    }


    // Add a box to the warehouse
    public void addBox(Box box) {
        if (box != null && findBox(box.getBoxId()) == null) {
            boxes.add(box);
        }
    }

    // Add a truck to the warehouse
    public void addTruck(Truck truck) {
        if (truck != null && findTruck(truck.getTruckId()) == null) {
            trucks.add(truck);
        }
    }

    // Remove a box from the warehouse
    public void removeBox(Box box) {
        if (box != null) {
            boxes.remove(box);
        }
    }

    // Remove a truck from the warehouse
    public void removeTruck(Truck truck) {
        if (truck != null) {
            trucks.remove(truck);
        }
    }
    // Find a box using its ID
    public Box findBox(String boxId) {
        for (Box box : boxes) {
            if (box.getBoxId().equals(boxId)) {
                return box;
            }
        }
        return null;
    }
    // Find a truck using its ID
    public Truck findTruck(String truckId) {
        for (Truck truck : trucks) {
            if (truck.getTruckId().equals(truckId)) {
                return truck;
            }
        }
        return null;
    }

    public int getLength(){return this.length;}
    public int getWidth(){return this.width;}
    public int getId(){return this.id;}
    public ArrayList<Box> getBoxes(){return this.boxes;}
    public ArrayList<Truck> getTrucks(){return this.trucks;}
}
