import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.HashSet;
import java.util.Set;

import javax.swing.JPanel;
import javax.swing.Timer;

public class ViewPanel extends JPanel implements KeyListener, ActionListener {
    private double offsetX;
    private double offsetY;
    private double velocityX;
    private double velocityY;
    private final Set<Integer> pressedKeys;
    private final Timer animationTimer;

    private static final double MOVE_SPEED = 2.0;
    private static final double SMOOTHING = 0.10;
    private static final int TIMER_DELAY_MS = 15;

    public ViewPanel() {
        this.offsetX = 0;
        this.offsetY = 0;
        this.velocityX = 0;
        this.velocityY = 0;
        this.pressedKeys = new HashSet<Integer>();

        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);

        this.animationTimer = new Timer(TIMER_DELAY_MS, this);
        this.animationTimer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawCross(g2);

        g2.dispose();
    }

    private void drawCross(Graphics2D g2) {
        int centerX = (getWidth() / 2) + (int) Math.round(offsetX);
        int centerY = (getHeight() / 2) + (int) Math.round(offsetY);
        int size = 30;

        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2f));

        // Horizontal line
        g2.drawLine(centerX - size, centerY, centerX + size, centerY);
        // Vertical line
        g2.drawLine(centerX, centerY - size, centerX, centerY + size);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        double targetVelocityX = 0;
        double targetVelocityY = 0;

        if (pressedKeys.contains(KeyEvent.VK_LEFT)) {
            targetVelocityX -= MOVE_SPEED;
        }
        if (pressedKeys.contains(KeyEvent.VK_RIGHT)) {
            targetVelocityX += MOVE_SPEED;
        }
        if (pressedKeys.contains(KeyEvent.VK_UP)) {
            targetVelocityY -= MOVE_SPEED;
        }
        if (pressedKeys.contains(KeyEvent.VK_DOWN)) {
            targetVelocityY += MOVE_SPEED;
        }

        velocityX += (targetVelocityX - velocityX) * SMOOTHING;
        velocityY += (targetVelocityY - velocityY) * SMOOTHING;

        if (Math.abs(velocityX) < 0.01 && targetVelocityX == 0) {
            velocityX = 0;
        }
        if (Math.abs(velocityY) < 0.01 && targetVelocityY == 0) {
            velocityY = 0;
        }

        offsetX += velocityX;
        offsetY += velocityY;

        repaint();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        pressedKeys.add(e.getKeyCode());
    }

    @Override
    public void keyReleased(KeyEvent e) {
        pressedKeys.remove(e.getKeyCode());
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }
}
