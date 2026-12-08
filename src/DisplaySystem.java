import java.awt.Color;
import java.awt.Graphics;
import java.util.ArrayList;

public class DisplaySystem {
    private ArrayList<Warehouse> warehouses;

    public DisplaySystem(ArrayList<Warehouse> warehouses) {
        this.warehouses = warehouses;
    }

    // Private drawing methods
    private void drawTruck(Graphics g, Truck truck, int x, int y) {
    }

    private void drawBox(Graphics g, Box box) {
    }

    private Color getBoxColor(Box box) {

    }

    // Public display methods
    public void displayWarehouse(int warehouseId) {
    }

    public void displayTruck(String truckId) {
    }

    public void displayAllTrucks(int warehouseId) {
    }

    public void displaySummary() {
    }
}
