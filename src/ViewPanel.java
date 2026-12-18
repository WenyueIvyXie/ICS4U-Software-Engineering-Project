import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;
/**
 * The main Swing panel: a zoomable / pannable canvas that draws the scene
 * via {@link DisplaySystem}, plus an overlay menu for adding, moving, and
 * removing boxes and trucks and running the box placement.
 *
 * Keyboard controls: WASD or arrow keys pan, I / O zoom in / out,
 * Shift speeds up panning.
 *
 * The panel is composed of a {@link JLayeredPane} that holds the canvas
 * (rendered by {@link DisplaySystem}) on the default layer and the menu /
 * "Menu" reopen button on the palette layer.
 * */
public class ViewPanel extends JPanel {
    private static final Color MENU_COLOR = new Color(0x3A3A3A);
    private static final Color FIELD_COLOR = new Color(0x4A4A4A);
    private static final Color LINE_COLOR = new Color(0x666666);
    private static final Color TEXT_COLOR = new Color(0xE6E6E6);
    private static final Color MUTED_COLOR = new Color(0xA8A8A8);
    private static final Color ERROR_COLOR = new Color(0xFF7B7B);
    private static final Color SUCCESS_COLOR = new Color(0x7BDC7B);
    private static final Color HOVER_TEXT_COLOR = new Color(0x1766FF);
    private static final Font HOVER_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    private static final int MENU_WIDTH = 225;

    private final DisplaySystem display;
    private final CanvasPanel canvas = new CanvasPanel();
    private final JLayeredPane layers;
    private final JPanel menu;
    private final JButton openButton = button("Menu");
    int returnWarehouseId = -1; // Warehouse to return to when leaving truck view, or -1 if none.


    // ---- Menu fields ----
    private JComboBox<String> addEntityCombo;
    private JPanel boxFields, truckFields;
    private JComboBox<Integer> addBoxWarehouse, addTruckWarehouse;
    private JComboBox<String> addBoxType;
    private JTextField addBoxId, addBoxWeight, addTruckId, addTruckLength, addTruckWidth, addTruckHeight, addTruckMaxWeight;
    private JTextField moveBoxId, moveDestId;
    private JComboBox<String> moveDestType, removeEntityCombo;
    private JTextField removeId;
    private JLabel statusLabel;

    /**
     * Constructs a new view panel bound to the given display system.
     * Builds the menu, wires up the layered pane layout, and installs the
     * canvas and overlay components.
     *
     * @param display the display system that renders the scene
     */
    public ViewPanel(DisplaySystem display) {
        this.display = display;
        this.menu = buildMenu();
        openButton.setVisible(false);
        openButton.addActionListener(e -> setMenuOpen(true));

        layers = new JLayeredPane() {
            @Override
            public void doLayout() {
                canvas.setBounds(0, 0, getWidth(), getHeight());
                int h = Math.max(20, menu.getPreferredSize().height);
                menu.setBounds(6, 6, MENU_WIDTH, h);
                openButton.setBounds(6, 6, 58, 22);
            }
        };
        layers.add(canvas, JLayeredPane.DEFAULT_LAYER);
        layers.add(menu, JLayeredPane.PALETTE_LAYER);
        layers.add(openButton, JLayeredPane.PALETTE_LAYER);

        setLayout(new BorderLayout());
        add(layers, BorderLayout.CENTER);
    }

    @Override
    public boolean requestFocusInWindow() { return canvas.requestFocusInWindow(); }

    /** Refreshes the warehouse dropdowns with the current warehouse list. */
    public void refreshWarehouseCombo() {
        addBoxWarehouse.removeAllItems();
        addTruckWarehouse.removeAllItems();
        for (Warehouse w : display.getReceiving().getWarehouses()) {
            addBoxWarehouse.addItem(w.getId());
            addTruckWarehouse.addItem(w.getId());
        }
    }

    /** Refreshes the box type dropdown with the current box type list. */
    public void refreshBoxTypeCombo() {
        addBoxType.removeAllItems();
        display.getReceiving().getTypes().keySet().stream().sorted()
                .map(String::valueOf).forEach(addBoxType::addItem);
    }

    /**
     * Applies the flat dark theme to a Swing component and returns it.
     *
     * @param c   component to style
     * @param <T> component type
     * @return the same component, styled
     */
    private static <T extends JComponent> T flat(T c) {
        c.setBackground(FIELD_COLOR);
        c.setForeground(TEXT_COLOR);
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE_COLOR), BorderFactory.createEmptyBorder(1, 3, 1, 3)));
        if (c instanceof JTextField tf) tf.setCaretColor(TEXT_COLOR);
        return c;
    }

    private static JButton button(String text) {
        JButton b = new JButton(text);
        b.setBackground(FIELD_COLOR);
        b.setForeground(TEXT_COLOR);
        b.setBorder(BorderFactory.createLineBorder(LINE_COLOR));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        return b;
    }

    private static JLabel label(String text, boolean section) {
        JLabel l = new JLabel(text);
        l.setForeground(section ? MUTED_COLOR : TEXT_COLOR);
        if (section) l.setFont(l.getFont().deriveFont(Font.BOLD, 10f));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static JPanel row(String name, JComponent field) {
        JLabel l = new JLabel(name);
        l.setForeground(TEXT_COLOR);
        l.setPreferredSize(new Dimension(68, 19));
        JPanel p = new JPanel(new BorderLayout(3, 0));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l, BorderLayout.WEST);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private static JPanel column(JComponent... items) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (int i = 0; i < items.length; i++) {
            if (i > 0) p.add(Box.createVerticalStrut(2));
            p.add(items[i]);
        }
        return p;
    }

    /**
     * Builds the full overlay menu containing Add / Move / Remove / Place
     * sections and a status label. Also initializes the input fields used
     * by the submit handlers.
     *
     * @return the constructed menu panel
     */
    private JPanel buildMenu() {
        addEntityCombo = flat(new JComboBox<>(new String[]{"Box", "Truck"}));
        addBoxWarehouse = flat(new JComboBox<>());
        addBoxId = flat(new JTextField());
        addBoxType = flat(new JComboBox<>());
        addBoxWeight = flat(new JTextField());

        addTruckWarehouse = flat(new JComboBox<>());
        addTruckId = flat(new JTextField());
        addTruckLength = flat(new JTextField());
        addTruckWidth = flat(new JTextField());
        addTruckHeight = flat(new JTextField());
        addTruckMaxWeight = flat(new JTextField());
        refreshWarehouseCombo();
        refreshBoxTypeCombo();

        boxFields = column(
                row("Warehouse", addBoxWarehouse),
                row("ID", addBoxId),
                row("Type", addBoxType),
                row("Weight", addBoxWeight));
        truckFields = column(
                row("Warehouse", addTruckWarehouse),
                row("ID", addTruckId),
                row("Length", addTruckLength),
                row("Width", addTruckWidth),
                row("Height", addTruckHeight),
                row("MaxWt", addTruckMaxWeight));
        truckFields.setVisible(false);

        addEntityCombo.addActionListener(e -> {
            boolean isTruck = "Truck".equals(addEntityCombo.getSelectedItem());
            boxFields.setVisible(!isTruck);
            truckFields.setVisible(isTruck);
            menu.revalidate();
            if (layers != null) layers.revalidate();
            menu.repaint();
        });

        moveBoxId = flat(new JTextField());
        moveDestType = flat(new JComboBox<>(new String[]{"Warehouse", "Truck"}));
        moveDestId = flat(new JTextField());
        removeEntityCombo = flat(new JComboBox<>(new String[]{"Box", "Truck"}));
        removeId = flat(new JTextField());

        statusLabel = new JLabel(" ");
        statusLabel.setForeground(ERROR_COLOR);
        statusLabel.setFont(statusLabel.getFont().deriveFont(11f));
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton closeBtn = button("\u00d7");
        closeBtn.setPreferredSize(new Dimension(20, 18));
        closeBtn.setMaximumSize(new Dimension(20, 18));
        closeBtn.addActionListener(e -> setMenuOpen(false));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel title = new JLabel("Controls");
        title.setForeground(TEXT_COLOR);
        title.setFont(title.getFont().deriveFont(Font.BOLD));
        header.add(title, BorderLayout.WEST);
        header.add(closeBtn, BorderLayout.EAST);

        JButton addBtn = button("Add");
        addBtn.addActionListener(e -> submitAdd());
        JButton moveBtn = button("Move");
        moveBtn.addActionListener(e -> submitMoveBox());
        JButton removeBtn = button("Remove");
        removeBtn.addActionListener(e -> submitRemove());
        JButton placeBtn = button("Place Boxes");
        placeBtn.addActionListener(e -> submitPlace());

        JPanel panel = column(
                header,
                label("ADD", true), row("Entity", addEntityCombo), boxFields, truckFields, addBtn,
                label("MOVE BOX", true), row("Box ID", moveBoxId), row("To", moveDestType), row("ID", moveDestId), moveBtn,
                label("REMOVE", true), row("Entity", removeEntityCombo), row("ID", removeId), removeBtn,
                label("PLACE", true), placeBtn,
                statusLabel);
        panel.setOpaque(true);
        panel.setBackground(MENU_COLOR);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE_COLOR), BorderFactory.createEmptyBorder(4, 5, 4, 5)));
        return panel;
    }

    private void setMenuOpen(boolean open) {
        menu.setVisible(open);
        openButton.setVisible(!open);
    }

    /**
     * Updates the status label with an error or success message. If
     * {@code error} is non-null it is displayed in red; otherwise
     * {@code success} is displayed in green.
     *
     * @param error the error message, or {@code null} on success
     * @param success the success message
     */
    private void report(String error, String success) {
        statusLabel.setForeground(error == null ? SUCCESS_COLOR : ERROR_COLOR);
        statusLabel.setText(error == null ? success : error);
    }

    /**
     * Handles the "Add" button: validates the form, creates the entity in
     * the model via {@link ReceivingSystem}, and reports the result.
     */
    private void submitAdd() {
        if ("Truck".equals(addEntityCombo.getSelectedItem())) {
            Integer wId = (Integer) addTruckWarehouse.getSelectedItem();
            String id = addTruckId.getText().trim();
            String l = addTruckLength.getText().trim(), w = addTruckWidth.getText().trim(),
                    h = addTruckHeight.getText().trim(), wt = addTruckMaxWeight.getText().trim();
            if (wId == null || id.isEmpty() || l.isEmpty() || w.isEmpty() || h.isEmpty() || wt.isEmpty()) {
                report("Fill in all fields.", null);
                return;
            }
            try {
                String err = display.getReceiving().inputTruck(
                        id, wId, Integer.parseInt(l), Integer.parseInt(w), Integer.parseInt(h), Integer.parseInt(wt));
                report(err, "Truck added.");
                if (err == null) {
                    addTruckId.setText(""); addTruckLength.setText(""); addTruckWidth.setText("");
                    addTruckHeight.setText(""); addTruckMaxWeight.setText("");
                    display.refresh();
                }
            } catch (NumberFormatException e) {
                report("Truck dimensions and maximum weight must be integers.", null);
            }
            return;
        }
        Integer wId = (Integer) addBoxWarehouse.getSelectedItem();
        String tId = (String) addBoxType.getSelectedItem();
        String id = addBoxId.getText().trim(), wt = addBoxWeight.getText().trim();
        if (wId == null || tId == null || id.isEmpty() || wt.isEmpty()) {
            report("Fill in all fields.", null);
            return;
        }
        try {
            String err = display.getReceiving().inputBox(id, tId.charAt(0), Integer.parseInt(wt), wId);
            report(err, "Box added.");
            if (err == null) {
                addBoxId.setText(""); addBoxWeight.setText("");
                display.refresh();
            }
        } catch (NumberFormatException e) {
            report("Weight must be an integer.", null);
        }
    }

    /**
     * Handles the "Move" button: moves a box to either a warehouse or a
     * truck depending on the selected destination type.
     */
    private void submitMoveBox() {
        String boxId = moveBoxId.getText().trim(), destId = moveDestId.getText().trim();
        if (boxId.isEmpty() || destId.isEmpty()) {
            report("Fill in all fields.", null);
            return;
        }
        String err;
        if ("Warehouse".equals(moveDestType.getSelectedItem())) {
            try {
                err = display.getPlacement().moveBoxToWarehouse(boxId, Integer.parseInt(destId));
            } catch (NumberFormatException e) {
                report("Warehouse ID must be a number.", null);
                return;
            }
        } else {
            err = display.getPlacement().moveBoxToTruck(boxId, destId);
        }
        report(err, "Box moved.");
        if (err == null) {
            moveBoxId.setText(""); moveDestId.setText("");
            display.refresh();
        }
    }

    /**
     * Handles the "Remove" button: removes a box or truck by ID.
     */
    private void submitRemove() {
        String id = removeId.getText().trim();
        if (id.isEmpty()) {
            report("Enter an ID.", null);
            return;
        }
        boolean isTruck = "Truck".equals(removeEntityCombo.getSelectedItem());
        String err = isTruck ? display.getReceiving().removeTruck(id) : display.getReceiving().removeBox(id);
        report(err, isTruck ? "Truck removed." : "Box removed.");
        if (err == null) {
            removeId.setText("");
            display.refresh();
        }
    }

    /**
     * Handles the "Place Boxes" button: runs the placement algorithm and
     * reports how many boxes could not be placed.
     */
    private void submitPlace() {
        display.getPlacement().placeBoxes();
        report(null, "Placed. " + display.getPlacement().getUnplaceableCount() + " box(es) unplaceable.");
        display.refresh();
    }

    /**
     * Handles a mouse click on the canvas: switches mode based on what was
     * clicked. Clicking a truck enters truck view; clicking a warehouse
     * enters warehouse view; clicking empty space returns to summary.
     * A single "return warehouse" is remembered so that leaving a truck
     * view returns the user where they came from.
     *
     * @param x the click x coordinate in panel pixels
     * @param y the click y coordinate in panel pixels
     */
    private void handleClick(int x, int y) {
        Object clicked = display.containerAt(x, y);
        DisplaySystem.Mode mode = display.getMode();
        if (clicked != null || mode != DisplaySystem.Mode.SUMMARY) canvas.resetView();

        if (mode == DisplaySystem.Mode.TRUCK) {
            if (returnWarehouseId >= 0) display.displayWarehouse(returnWarehouseId);
            else display.displaySummary();
            returnWarehouseId = -1;
        } else if (clicked instanceof Truck truck) {
            returnWarehouseId = mode == DisplaySystem.Mode.WAREHOUSE ? display.getSelectedWarehouseId() : -1;
            display.displayTruck(truck.getTruckId());
        } else if (clicked instanceof Warehouse warehouse) {
            returnWarehouseId = -1;
            display.displayWarehouse(warehouse.getId());
        } else {
            returnWarehouseId = -1;
            display.displaySummary();
        }
    }

    /**
     * The scene canvas. Handles pan/zoom input, drives a 15 ms animation
     * timer to smoothly interpolate zoom and pan, and paints the scene via
     * {@link DisplaySystem}. Also draws hover tooltips for the entity under
     * the cursor.
     */
    private final class CanvasPanel extends JPanel {
        private static final double VERTICAL_SPEED = 8, HORIZONTAL_SPEED = 12, FAST_MULTIPLIER = 60;
        private static final double SMOOTHING = 0.1, MIN_ZOOM = 0.1, MAX_ZOOM = 15;

        private final Set<Integer> pressedKeys = new HashSet<>();
        private double panX, panY, velocityX, velocityY, zoom = 1, targetZoom = 1;
        private boolean shiftDown;
        private int mouseX = Integer.MIN_VALUE, mouseY = Integer.MIN_VALUE;

        CanvasPanel() {
            setBackground(DisplaySystem.BACKGROUND_COLOR);
            setFocusable(true);
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    shiftDown = e.isShiftDown();
                    if (pressedKeys.add(e.getKeyCode())) {
                        // Single-press zoom-in/zoom-out steps (holding I/O still
                        // zooms continuously in step()).
                        if (e.getKeyCode() == KeyEvent.VK_I) targetZoom = Math.min(MAX_ZOOM, targetZoom * 1.1);
                        else if (e.getKeyCode() == KeyEvent.VK_O) targetZoom = Math.max(MIN_ZOOM, targetZoom / 1.1);
                    }
                }

                @Override
                public void keyReleased(KeyEvent e) {
                    pressedKeys.remove(e.getKeyCode());
                    shiftDown = e.isShiftDown();
                }
            });
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent e) {
                    pressedKeys.clear();
                    shiftDown = false;
                    velocityX = 0;
                    velocityY = 0;
                }
            });
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    requestFocusInWindow();
                    handleClick(e.getX(), e.getY());
                }

                @Override
                public void mouseMoved(MouseEvent e) {
                    mouseX = e.getX();
                    mouseY = e.getY();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    mouseX = Integer.MIN_VALUE;
                    mouseY = Integer.MIN_VALUE;
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
            new Timer(15, e -> step()).start();
        }

        void resetView() {
            panX = 0; panY = 0; velocityX = 0; velocityY = 0;
            zoom = 1; targetZoom = 1;
            display.setZoom(1);
        }

        /**
         * Computes the signed axis contribution for a pair of primary and
         * alternate key codes.
         *
         * @param pos key code for the positive direction
         * @param altPos alternate key code for the positive direction
         * @param neg key code for the negative direction
         * @param altNeg alternate key code for the negative direction
         * @return -1, 0, or +1 depending on which keys are pressed
         */
        private int axis(int pos, int altPos, int neg, int altNeg) {
            boolean p = pressedKeys.contains(pos) || pressedKeys.contains(altPos);
            boolean n = pressedKeys.contains(neg) || pressedKeys.contains(altNeg);
            return (p ? 1 : 0) - (n ? 1 : 0);
        }

        /**
         * Timer tick handler: advances pan velocity, applies panning, and
         * interpolates zoom toward its target. Scales the pan offset to keep
         * the point under the cursor fixed while zooming.
         */
        private void step() {
            double speed = shiftDown ? FAST_MULTIPLIER * zoom : 1;
            double vx = axis(KeyEvent.VK_LEFT, KeyEvent.VK_A, KeyEvent.VK_RIGHT, KeyEvent.VK_D) * HORIZONTAL_SPEED * speed;
            double vy = axis(KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_DOWN, KeyEvent.VK_S) * VERTICAL_SPEED * speed;
            double s = shiftDown ? 1 : SMOOTHING;
            velocityX += (vx - velocityX) * s;
            velocityY += (vy - velocityY) * s;
            if (Math.abs(velocityX) < 0.01) velocityX = 0;
            if (Math.abs(velocityY) < 0.01) velocityY = 0;
            panX += velocityX;
            panY += velocityY;

            if (pressedKeys.contains(KeyEvent.VK_I)) targetZoom = Math.min(MAX_ZOOM, targetZoom * 1.02);
            if (pressedKeys.contains(KeyEvent.VK_O)) targetZoom = Math.max(MIN_ZOOM, targetZoom / 1.02);

            double prevZoom = zoom;
            zoom += (targetZoom - zoom) * 0.2;
            if (Math.abs(targetZoom - zoom) < 0.001) zoom = targetZoom;
            panX *= zoom / prevZoom;
            panY *= zoom / prevZoom;
            display.setZoom(zoom);
            repaint();
        }

        /**
         * Paints the scene and, if the cursor is over an entity, the hover
         * tooltip.
         */
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            display.drawScene(g2, getWidth(), getHeight(), panX, panY);
            drawHoverInfo(g2, display.hoverLines(mouseX, mouseY));
            g2.dispose();
        }

        /**
         * Draws a rectangular hover tooltip containing the given lines near
         * the cursor, clamped so it stays inside the panel.
         *
         * @param g2 the graphics context
         * @param lines the tooltip text lines
         */
        private void drawHoverInfo(Graphics2D g2, List<String> lines) {
            if (lines.isEmpty()) return;
            g2.setFont(HOVER_FONT);
            FontMetrics m = g2.getFontMetrics();
            int pad = 8, w = 0;
            for (String line : lines) w = Math.max(w, m.stringWidth(line));
            int boxW = w + 2 * pad, boxH = m.getHeight() * lines.size() + 2 * pad;
            int x = Math.min(mouseX + 14, getWidth() - boxW - 4);
            int y = Math.min(mouseY + 14, getHeight() - boxH - 4);

            g2.setColor(new Color(255, 255, 255, 235));
            g2.fillRect(x, y, boxW, boxH);
            g2.setColor(HOVER_TEXT_COLOR);
            g2.drawRect(x, y, boxW, boxH);
            for (int i = 0; i < lines.size(); i++) {
                g2.drawString(lines.get(i), x + pad, y + pad + m.getAscent() + i * m.getHeight());
            }
        }
    }
}
