import java.awt.*;
import java.util.ArrayList;
import javax.swing.*;
import java.awt.Graphics;
import java.awt.RenderingHints;


public class DisplaySystem extends JPanel {
    private ArrayList<Warehouse> warehouses;
    private Warehouse selectedWarehouse;
    private Truck selectedTruck;
    private String displayMode = "";
//    private final double scale;
    private int frameWidth = 800;
    private int frameHeight = 600;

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
        int scaledLength = truck.getLength();
        int scaledWidth = truck.getWidth();

        g.drawRect(x, y, scaledWidth, scaledLength);
    }

    private void drawBox(Graphics g, Box box) {
        int scaledLength = box.getLength();
        int scaledWidth = box.getWidth();
        char type = box.getBoxType();
        int x = box.getXPos();
        int y = box.getYPos();

        g.setColor(DisplayConst.boxColors.get(type));
        g.fillRect(x, y, scaledWidth, scaledLength);
        g.drawString(String.valueOf(type), x, y);
    }

    private void drawWarehouse(Graphics g, Warehouse warehouse, int x, int y) {
        int scaledLength = warehouse.getLength();
        int scaledWidth = warehouse.getWidth();
        g.setColor(DisplayConst.warehouseColor);
        g.fillRect(x, y, scaledWidth, scaledLength);
    }

//    private void drawCross(Graphics2D g2) {
//        int centerX = (getWidth() / 2) + (int) Math.round(offsetX);
//        int centerY = (getHeight() / 2) + (int) Math.round(offsetY);
//        int size = 30;
//
//        g2.setColor(Color.WHITE);
//        g2.setStroke(new BasicStroke(2f));
//
//        // Horizontal line
//        g2.drawLine(centerX - size, centerY, centerX + size, centerY);
//        // Vertical line
//        g2.drawLine(centerX, centerY - size, centerX, centerY + size);
//    }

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
        Truck truck = null;
        for (Warehouse warehouse : warehouses){
            truck = warehouse.findTruck(truckId);
        }

        if (truck == null){
            return;
        }

        selectedTruck = truck;
        displayMode = "DisplaySingleTruck";
    }

    public void displayTrucksInWarehouse(int warehouseId) {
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
        displayMode = "displayTrucksInWarehouse";
    }

    public void displaySummary() {
        displayMode = "displaySummary";
    }


    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        //drawCross(g2);

        if (displayMode.equals("DisplayWarehouse")){
            int x = (frameWidth - selectedWarehouse.getWidth()) / 2;
            int y = (frameHeight - selectedWarehouse.getLength()) / 2;
            drawWarehouse(g2, selectedWarehouse,x,y);
            for (Box box : selectedWarehouse.getBoxes()){
                drawBox(g, box);
            }
        }
        else if (displayMode.equals("DisplayTruck")){
            int x = (frameWidth - selectedTruck.getWidth()) / 2;
            int y = (frameHeight - selectedTruck.getLength()) / 2;
            drawTruck(g2, selectedTruck,x,y);
            for (Box box : selectedTruck.getBoxesOnTruck()){
                drawBox(g2, box);
            }
        }
        else if (displayMode.equals("DisplayTrucksInWarehouse")){
            int x = (frameWidth - selectedWarehouse.getWidth()) / 2;
            int y = (frameHeight - selectedWarehouse.getLength()) / 2;
            drawWarehouse(g2, selectedWarehouse, x,y);
            for (Truck truck : selectedWarehouse.getTrucks()){
                int truckX = (frameWidth - truck.getWidth()) / 2;
                int truckY = (frameHeight - truck.getLength()) / 2;
                drawTruck(g2, truck,truckX, truckY);
            }
        }
        else if (displayMode.equals("DisplaySummary")){
            for (Warehouse warehouse : warehouses){
                int whX = (frameWidth - warehouse.getWidth())/2;
                int whY = (frameHeight - warehouse.getLength()) / 2;
                drawWarehouse(g2, warehouse, whX, whY);
                for (Truck truck : warehouse.getTrucks()){
                    int truckX = (frameWidth - truck.getWidth()) / 2;
                    int truckY = (frameHeight - truck.getLength()) / 2;
                    drawTruck(g2, truck, truckX, truckY);
                }
            }
        }
        g2.dispose();
    }
}
