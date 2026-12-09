import java.awt.Color;
import java.awt.Graphics;
import java.util.ArrayList;

public class DisplaySystem {
    private ArrayList<Warehouse> warehouses;
    private Warehouse selectedWarehouse;
    private Truck selectedTruck;
    private String displayMode = "";

    public DisplaySystem(ArrayList<Warehouse> warehouses) {
        this.warehouses = warehouses;
    }

    // Private drawing methods
    private void drawTruck(Graphics g, Truck truck, int x, int y) {
        g.setColor(DisplayConst.truckColor);
        int length = truck.getLength();
        int width = truck.getWidth();

        g.drawRect(x, y, width, length);
    }

    private void drawBox(Graphics g, Box box) {
        int length = box.getLength();
        int width = box.getWidth();
        char type = box.getBoxType();
        int x = box.getYPos();
        int y = box.getYPos();

        g.setColor(DisplayConst.boxColors.get(type));
        g.fillRect(x, y, width, length);
        g.drawString(String.valueOf(type), x, y);
    }

    private void drawWarehouse(Graphics g, Warehouse warehouse, int x, int y) {
        int length = warehouse.getLength();
        int width = warehouse.getWidth();
        g.setColor(DisplayConst.warehouseColor);
        g.fillRect(x, y, length, width);
    }

    // Public display methods
    public void displayWarehouse(int warehouseId) {
        Warehouse warehouse = null;
        for (Warehouse wh : warehouses) {
            if (warehouse.getId() == warehouseId) {
                warehouse = wh;
                break;
            }
        }

        if (warehouse == null) {
            return;
        }

        selectedWarehouse = warehouse;
        displayMode = "DisplayWareHouse";
    }

    public void displayTruck(String truckId) {
    }

    public void displayAllTrucks(int warehouseId) {
    }

    public void displaySummary() {
    }
}
