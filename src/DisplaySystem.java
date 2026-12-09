import java.awt.Graphics;
import java.util.ArrayList;
import javax.swing.JFrame;

public class DisplaySystem {
    private ArrayList<Warehouse> warehouses;
    private Warehouse selectedWarehouse;
    private Truck selectedTruck;
    private String displayMode = "";

    public DisplaySystem() {
        this.warehouses = new ArrayList<>();
    }

    public DisplaySystem(ArrayList<Warehouse> warehouses) {
        this.warehouses = warehouses;
    }

    public void start() {
        JFrame frame = new JFrame("Warehouse View");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(800, 600);
        frame.setLocationRelativeTo(null);

        ViewPanel viewPanel = new ViewPanel();
        frame.add(viewPanel);
        frame.setVisible(true);
        viewPanel.requestFocusInWindow();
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
        int x = box.getXPos();
        int y = box.getYPos();

        g.setColor(DisplayConst.boxColors.get(type));
        g.fillRect(x, y, width, length);
        g.drawString(String.valueOf(type), x, y);
    }

    private void drawWarehouse(Graphics g, Warehouse warehouse, int x, int y) {
        int length = warehouse.getLength();
        int width = warehouse.getWidth();
        g.setColor(DisplayConst.warehouseColor);
        g.fillRect(x, y, width, length);
    }

    // Public display methods
    public void displayWarehouse(int warehouseId) {
        Warehouse warehouse = null;
        for (Warehouse wh : warehouses) {
            if (wh.getId() == warehouseId) {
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
