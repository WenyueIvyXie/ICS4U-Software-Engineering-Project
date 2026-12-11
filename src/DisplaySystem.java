import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import javax.swing.*;

public class DisplaySystem {

    public enum Mode { SUMMARY, WAREHOUSE, TRUCK }
    public record HitTarget(Warehouse warehouse, Truck truck) {
        public boolean isTruck() { return truck != null; }
    }
    private record Hit(Rectangle2D bounds, Object target) {}

    private static final double PADDING       = 40.0;
    private static final double TRUCK_GAP     = 20.0;
    private static final double WAREHOUSE_GAP = 50.0;

    private ArrayList<Warehouse> warehouses;
    private Warehouse selectedWarehouse;
    private Truck     selectedTruck;
    private Mode      mode = Mode.SUMMARY;
    private ViewPanel viewPanel;
    private final ArrayList<Hit> hits = new ArrayList<>();

    public DisplaySystem()                              { this.warehouses = new ArrayList<>(); }
    public DisplaySystem(ArrayList<Warehouse> whs)      { this.warehouses = whs; }
    public void setWarehouse(ArrayList<Warehouse> whs) {this.warehouses = whs;}

    public void start() {
        JFrame frame = new JFrame("Warehouse View");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(800, 600);
        frame.setLocationRelativeTo(null);
        viewPanel = new ViewPanel(this);
        frame.add(viewPanel);
        frame.setVisible(true);
        viewPanel.requestFocusInWindow();
    }

    // --- State ---
    public Mode getMode() { return mode; }
    public int  getSelectedWarehouseId() {
        return selectedWarehouse == null ? -1 : selectedWarehouse.getId();
    }

    public void displaySummary() {
        mode = Mode.SUMMARY;
        refresh();
    }

    public void displayWarehouse(int warehouseId) {
        Warehouse wh = findWarehouse(warehouseId);
        if (wh == null) return;
        selectedWarehouse = wh;
        mode = Mode.WAREHOUSE;
        refresh();
    }

    public void displayTruck(String truckId) {
        for (Warehouse wh : warehouses) {
            Truck t = wh.findTruck(truckId);
            if (t != null) {
                selectedTruck = t;
                mode = Mode.TRUCK;
                refresh();
                return;
            }
        }
    }

    private Warehouse findWarehouse(int id) {
        for (Warehouse wh : warehouses) if (wh.getId() == id) return wh;
        return null;
    }
    private void refresh() { if (viewPanel != null) viewPanel.repaint(); }

    // --- Hit testing (topmost drawn wins) ---
    public HitTarget hitTest(int x, int y) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.bounds().contains(x, y)) {
                return h.target() instanceof Truck tr
                        ? new HitTarget(null, tr)
                        : new HitTarget((Warehouse) h.target(), null);
            }
        }
        return null;
    }

    // --- Rendering entry ---
    public void drawScene(Graphics2D g2, int pw, int ph, double panX, double panY) {
        hits.clear();
        if (pw <= 0 || ph <= 0) return;
        switch (mode) {
            case SUMMARY   -> drawSummary(g2, pw, ph, panX, panY);
            case WAREHOUSE -> { if (selectedWarehouse != null) drawWarehouseView(g2, selectedWarehouse, pw, ph, panX, panY); }
            case TRUCK     -> { if (selectedTruck     != null) drawTruckView    (g2, selectedTruck,     pw, ph, panX, panY); }
        }
    }

    private void drawTruckView(Graphics2D g2, Truck truck, int pw, int ph, double px, double py) {
        AffineTransform saved = g2.getTransform();
        applyFitTransform(g2, pw, ph, px, py, truck.getLength(), truck.getWidth());
        drawTruck(g2, truck);
        registerHit(g2, truck.getLength(), truck.getWidth(), truck);
        g2.setTransform(saved);
    }

    private void drawWarehouseView(Graphics2D g2, Warehouse wh, int pw, int ph, double px, double py) {
        double[] tb = truckRowBounds(wh);
        AffineTransform saved = g2.getTransform();
        applyFitTransform(g2, pw, ph, px, py, Math.max(wh.getLength(), tb[0]), tb[1]);

        g2.setColor(DisplayConst.warehouseColor);
        g2.fill(new Rectangle2D.Double(0, 0, wh.getLength(), wh.getWidth()));
        for (Box b : wh.getBoxes()) drawBox(g2, b);

        double x = 0, y = wh.getWidth() + TRUCK_GAP;
        for (Truck t : wh.getTrucks()) {
            AffineTransform s = g2.getTransform();
            g2.translate(x, y);
            drawTruck(g2, t);
            registerHit(g2, t.getLength(), t.getWidth(), t);
            g2.setTransform(s);
            x += t.getLength() + TRUCK_GAP;
        }
        g2.setTransform(saved);
    }

    private void drawSummary(Graphics2D g2, int pw, int ph, double px, double py) {
        if (warehouses.isEmpty()) return;

        double totalW = 0, maxH = 0;
        for (Warehouse wh : warehouses) {
            double[] tb = truckRowBounds(wh);
            totalW += Math.max(wh.getLength(), tb[0]) + WAREHOUSE_GAP;
            maxH   = Math.max(maxH, tb[1]);
        }
        totalW -= WAREHOUSE_GAP;

        AffineTransform saved = g2.getTransform();
        applyFitTransform(g2, pw, ph, px, py, totalW, maxH);

        double cursorX = 0;
        for (Warehouse wh : warehouses) {
            AffineTransform sW = g2.getTransform();
            g2.translate(cursorX, 0);

            g2.setColor(DisplayConst.warehouseColor);
            g2.fill(new Rectangle2D.Double(0, 0, wh.getLength(), wh.getWidth()));
            registerHit(g2, wh.getLength(), wh.getWidth(), wh);
            for (Box b : wh.getBoxes()) drawBox(g2, b);

            double x = 0, y = wh.getWidth() + TRUCK_GAP;
            for (Truck t : wh.getTrucks()) {
                AffineTransform s = g2.getTransform();
                g2.translate(x, y);
                drawTruck(g2, t);
                registerHit(g2, t.getLength(), t.getWidth(), t);
                g2.setTransform(s);
                x += t.getLength() + TRUCK_GAP;
            }

            g2.setTransform(sW);
            cursorX += Math.max(wh.getLength(), truckRowBounds(wh)[0]) + WAREHOUSE_GAP;
        }
        g2.setTransform(saved);
    }

    // --- Primitives ---
    private double[] truckRowBounds(Warehouse wh) {
        double w = 0, h = wh.getWidth();
        for (Truck t : wh.getTrucks()) {
            w += t.getLength() + TRUCK_GAP;
            h = Math.max(h, wh.getWidth() + TRUCK_GAP + t.getWidth());
        }
        if (w > 0) w -= TRUCK_GAP;
        return new double[]{ w, h };
    }

    private void drawTruck(Graphics2D g2, Truck truck) {
        Rectangle2D r = new Rectangle2D.Double(0, 0, truck.getLength(), truck.getWidth());
        g2.setColor(DisplayConst.truckColor);
        g2.fill(r);
        g2.setColor(Color.DARK_GRAY);
        g2.draw(r);
        for (Box box : truck.getBoxesOnTruck()) drawBox(g2, box);
    }

    private void drawBox(Graphics2D g2, Box box) {
        double x = box.getXPos(), y = box.getYPos();
        double len = box.getLength(), wid = box.getWidth();
        Rectangle2D r = new Rectangle2D.Double(x, y, len, wid);
        g2.setColor(DisplayConst.boxColors.getOrDefault(box.getBoxType(), Color.PINK));
        g2.fill(r);
        g2.setColor(Color.BLACK);
        g2.draw(r);

        String s = String.valueOf(box.getBoxType());
        float fs = (float) Math.max(1.0, Math.min(len, wid) * 0.6);
        java.awt.Font old = g2.getFont();
        g2.setFont(old.deriveFont(java.awt.Font.BOLD, fs));
        java.awt.FontMetrics fm = g2.getFontMetrics();
        float tx = (float) (x + (len - fm.stringWidth(s)) / 2.0);
        float ty = (float) (y + (wid + fm.getAscent() - fm.getDescent()) / 2.0);
        g2.drawString(s, tx, ty);
        g2.setFont(old);
    }

    private void registerHit(Graphics2D g2, double modelW, double modelH, Object target) {
        Shape screen = g2.getTransform().createTransformedShape(
                new Rectangle2D.Double(0, 0, modelW, modelH));

        Rectangle2D b = screen.getBounds2D();
        hits.add(new Hit(b, target));
    }


    // --- Scale logic ---
    private void applyFitTransform(Graphics2D g2, int panelW, int panelH,
                                   double panX, double panY,
                                   double modelW, double modelH) {
        if (modelW <= 0 || modelH <= 0) return;
        double scale = Math.min(
                (panelW - 2 * PADDING) / modelW,
                (panelH - 2 * PADDING) / modelH);
        if (scale <= 0 || !Double.isFinite(scale)) scale = 0.001;

        g2.translate(panelW / 2.0 + panX, panelH / 2.0 + panY);
        g2.scale(scale, scale);
        g2.translate(-modelW / 2.0, -modelH / 2.0);
    }
}