import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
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
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;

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

    private final DisplaySystem display;
    private final CanvasPanel canvas = new CanvasPanel();
    private final JPanel menu;
    private final JButton openButton = button("Menu");
    private int returnWarehouseId = -1;

    private JComboBox<Integer> addWarehouseCombo;
    private JTextField addBoxIdField;
    private JComboBox<Character> addTypeCombo;
    private JTextField addWeightField;
    private JTextField moveBoxIdField;
    private JComboBox<String> moveDestinationType;
    private JTextField moveDestinationField;
    private JLabel statusLabel;

    public ViewPanel(DisplaySystem display) {
        this.display = display;
        this.menu = buildMenu();
        openButton.setVisible(false);
        openButton.addActionListener(e -> setMenuOpen(true));

        JLayeredPane layers = new JLayeredPane() {
            @Override
            public void doLayout() {
                canvas.setBounds(0, 0, getWidth(), getHeight());
                menu.setBounds(10, 10, menu.getPreferredSize().width, menu.getPreferredSize().height);
                openButton.setBounds(10, 10, 70, 28);
            }
        };
        layers.add(canvas, JLayeredPane.DEFAULT_LAYER);
        layers.add(menu, JLayeredPane.PALETTE_LAYER);
        layers.add(openButton, JLayeredPane.PALETTE_LAYER);

        setLayout(new BorderLayout());
        add(layers, BorderLayout.CENTER);
    }

    @Override
    public boolean requestFocusInWindow() {
        return canvas.requestFocusInWindow();
    }

    public void refreshWarehouseCombo() {
        addWarehouseCombo.removeAllItems();
        for (Warehouse w : display.getWarehouses()) {
            addWarehouseCombo.addItem(w.getId());
        }
    }

    public void refreshBoxTypeCombo() {
        addTypeCombo.removeAllItems();
        for (BoxType t : display.getBoxTypes()) {
            addTypeCombo.addItem(t.id());
        }
    }

    private static <T extends JComponent> T flat(T comp) {
        comp.setBackground(FIELD_COLOR);
        comp.setForeground(TEXT_COLOR);
        comp.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE_COLOR), BorderFactory.createEmptyBorder(2, 6, 2, 6)));
        return comp;
    }

    private static JButton button(String text) {
        JButton b = new JButton(text);
        b.setBackground(FIELD_COLOR);
        b.setForeground(TEXT_COLOR);
        b.setBorder(BorderFactory.createLineBorder(LINE_COLOR));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        return b;
    }

    private static JPanel row(String name, JComponent field) {
        JLabel l = new JLabel(name);
        l.setForeground(TEXT_COLOR);
        l.setPreferredSize(new Dimension(72, 24));
        JPanel p = new JPanel(new BorderLayout(6, 0));
        p.setOpaque(false);
        p.add(l, BorderLayout.WEST);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildMenu() {
        addWarehouseCombo = flat(new JComboBox<>());
        addBoxIdField = flat(new JTextField());
        addBoxIdField.setCaretColor(TEXT_COLOR);
        addTypeCombo = flat(new JComboBox<>());
        addWeightField = flat(new JTextField());
        addWeightField.setCaretColor(TEXT_COLOR);
        refreshWarehouseCombo();
        refreshBoxTypeCombo();

        moveBoxIdField = flat(new JTextField());
        moveBoxIdField.setCaretColor(TEXT_COLOR);
        moveDestinationType = flat(new JComboBox<>(new String[]{"Warehouse", "Truck"}));
        moveDestinationField = flat(new JTextField());
        moveDestinationField.setCaretColor(TEXT_COLOR);

        statusLabel = new JLabel(" ");
        statusLabel.setForeground(ERROR_COLOR);

        JButton closeButton = button("\u00d7");
        closeButton.setPreferredSize(new Dimension(28, 24));
        closeButton.addActionListener(e -> setMenuOpen(false));

        JLabel title = new JLabel("Controls");
        title.setForeground(TEXT_COLOR);
        title.setFont(title.getFont().deriveFont(Font.BOLD));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(closeButton, BorderLayout.EAST);

        JLabel addLabel = new JLabel("ADD BOX");
        addLabel.setForeground(MUTED_COLOR);
        addLabel.setFont(addLabel.getFont().deriveFont(Font.BOLD));

        JLabel moveLabel = new JLabel("MOVE BOX");
        moveLabel.setForeground(MUTED_COLOR);
        moveLabel.setFont(moveLabel.getFont().deriveFont(Font.BOLD));

        JButton addButton = button("Add");
        addButton.addActionListener(e -> submitAddBox());
        JButton moveButton = button("Move");
        moveButton.addActionListener(e -> submitMoveBox());

        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.setBackground(MENU_COLOR);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE_COLOR), BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        panel.add(header);
        panel.add(addLabel);
        panel.add(row("Warehouse", addWarehouseCombo));
        panel.add(row("Box ID", addBoxIdField));
        panel.add(row("Type", addTypeCombo));
        panel.add(row("Weight", addWeightField));
        panel.add(addButton);
        panel.add(moveLabel);
        panel.add(row("Box ID", moveBoxIdField));
        panel.add(row("Move to", moveDestinationType));
        panel.add(row("ID", moveDestinationField));
        panel.add(moveButton);
        panel.add(statusLabel);
        panel.setPreferredSize(new Dimension(240, panel.getPreferredSize().height));
        return panel;
    }

    private void setMenuOpen(boolean open) {
        menu.setVisible(open);
        openButton.setVisible(!open);
    }

    private void report(String error, String success) {
        statusLabel.setForeground(error == null ? SUCCESS_COLOR : ERROR_COLOR);
        statusLabel.setText(error == null ? success : error);
    }

    private void submitAddBox() {
        Integer wId = (Integer) addWarehouseCombo.getSelectedItem();
        Character tId = (Character) addTypeCombo.getSelectedItem();
        String boxId = addBoxIdField.getText().trim();
        String weightStr = addWeightField.getText().trim();
        if (wId == null || tId == null || boxId.isEmpty() || weightStr.isEmpty()) {
            report("Fill in all fields.", null);
            return;
        }
        try {
            String err = display.addBox(wId, boxId, tId, Double.parseDouble(weightStr));
            report(err, "Box added.");
            if (err == null) {
                addBoxIdField.setText("");
                addWeightField.setText("");
            }
        } catch (NumberFormatException e) {
            report("Weight must be a number.", null);
        }
    }

    private void submitMoveBox() {
        String boxId = moveBoxIdField.getText().trim();
        String destId = moveDestinationField.getText().trim();
        if (boxId.isEmpty() || destId.isEmpty()) {
            report("Fill in all fields.", null);
            return;
        }
        String err;
        if ("Warehouse".equals(moveDestinationType.getSelectedItem())) {
            try {
                err = display.moveBoxToWarehouse(boxId, Integer.parseInt(destId));
            } catch (NumberFormatException e) {
                report("Warehouse ID must be a number.", null);
                return;
            }
        } else {
            err = display.moveBoxToTruck(boxId, destId);
        }
        report(err, "Box moved.");
        if (err == null) {
            moveBoxIdField.setText("");
            moveDestinationField.setText("");
        }
    }

    private void handleClick(int x, int y) {
        Warehouse clicked = display.containerAt(x, y);
        DisplaySystem.Mode mode = display.getMode();
        if (clicked != null || mode != DisplaySystem.Mode.SUMMARY) {
            canvas.resetView();
        }
        if (mode == DisplaySystem.Mode.TRUCK) {
            if (returnWarehouseId >= 0) {
                display.displayWarehouse(returnWarehouseId);
            } else {
                display.displaySummary();
            }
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

    private final class CanvasPanel extends JPanel {
        private static final double VERTICAL_SPEED = 8;
        private static final double HORIZONTAL_SPEED = 12;
        private static final double FAST_MULTIPLIER = 60;
        private static final double SMOOTHING = 0.1;
        private static final double MIN_ZOOM = 0.1;
        private static final double MAX_ZOOM = 15;

        private final Set<Integer> pressedKeys = new HashSet<>();
        private double panX, panY, velocityX, velocityY;
        private double zoom = 1, targetZoom = 1;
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
                        if (e.getKeyCode() == KeyEvent.VK_I) {
                            targetZoom = Math.min(MAX_ZOOM, targetZoom * 1.1);
                        } else if (e.getKeyCode() == KeyEvent.VK_O) {
                            targetZoom = Math.max(MIN_ZOOM, targetZoom / 1.1);
                        }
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
            panX = 0;
            panY = 0;
            velocityX = 0;
            velocityY = 0;
            zoom = 1;
            targetZoom = 1;
            display.setZoom(1);
        }

        private int axis(int pos, int altPos, int neg, int altNeg) {
            boolean p = pressedKeys.contains(pos) || pressedKeys.contains(altPos);
            boolean n = pressedKeys.contains(neg) || pressedKeys.contains(altNeg);
            return (p ? 1 : 0) - (n ? 1 : 0);
        }

        private void step() {
            double speed = shiftDown ? FAST_MULTIPLIER * zoom : 1;
            double vx = axis(KeyEvent.VK_LEFT, KeyEvent.VK_A, KeyEvent.VK_RIGHT, KeyEvent.VK_D)
                    * HORIZONTAL_SPEED * speed;
            double vy = axis(KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_DOWN, KeyEvent.VK_S)
                    * VERTICAL_SPEED * speed;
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

        private void drawHoverInfo(Graphics2D g2, List<String> lines) {
            if (lines.isEmpty()) return;
            g2.setFont(HOVER_FONT);
            FontMetrics m = g2.getFontMetrics();
            int pad = 8;
            int w = 0;
            for (String line : lines) w = Math.max(w, m.stringWidth(line));
            int boxW = w + 2 * pad;
            int boxH = m.getHeight() * lines.size() + 2 * pad;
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
