package snakegame;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Random;

public class GamePanel extends JPanel implements ActionListener, KeyListener {
    // Grid
    private static final int GRID_WIDTH = 30;
    private static final int GRID_HEIGHT = 22;
    private static final int CELL_SIZE = 28;
    private static final int PANEL_W = GRID_WIDTH * CELL_SIZE;
    private static final int PANEL_H = GRID_HEIGHT * CELL_SIZE + 50; // extra for status bar

    // Game state
    private enum State { MENU, PLAYING, PAUSED, GAME_OVER }
    private State state = State.MENU;

    // Core
    private Snake snake;
    private Food food;
    private final ParticleEngine particles = new ParticleEngine();
    private final ScoreManager scoreManager = new ScoreManager();
    private final Random rand = new Random();

    // Game data
    private int score = 0;
    private int level = 1;
    private int foodsEaten = 0;
    private int timerTicks = 0;
    private long startTime;

    // Timer
    private Timer timer;

    // Animation frame for pulsing effects
    private int animFrame = 0;

    // Theme
    private enum Theme {
        CLASSIC(new Color(20, 20, 30), new Color(30, 30, 45), new Color(40, 40, 60),
                new Color(255, 255, 255), new Color(200, 200, 200)),
        DARK(new Color(5, 5, 15), new Color(15, 15, 30), new Color(25, 25, 40),
             Color.CYAN, new Color(100, 200, 255)),
        NEON(new Color(10, 5, 20), new Color(20, 10, 35), new Color(30, 15, 50),
             new Color(0, 255, 200), new Color(255, 100, 255));

        final Color bg1, bg2, gridColor, textColor, accent;

        Theme(Color bg1, Color bg2, Color grid, Color text, Color accent) {
            this.bg1 = bg1;
            this.bg2 = bg2;
            this.gridColor = grid;
            this.textColor = text;
            this.accent = accent;
        }
    }
    private Theme theme = Theme.CLASSIC;

    // Menu selection
    private int menuSelection = 0;
    private static final String[] MENU_ITEMS = {"▶ START GAME", "🎨 THEME: CLASSIC", "🔄 MODE: CLASSIC", "⏹ EXIT"};
    private boolean wrapWalls = false;

    // Score popup
    private int popupScore = 0;
    private int popupTimer = 0;
    private Point popupPos;

    // Screen shake
    private int shakeTimer = 0;
    private int shakeIntensity = 0;

    public GamePanel() {
        setPreferredSize(new Dimension(PANEL_W, PANEL_H));
        setFocusable(true);
        addKeyListener(this);

        // Start menu animation timer
        Timer animTimer = new Timer(30, e -> {
            animFrame++;
            if (state == State.MENU || state == State.GAME_OVER) repaint();
        });
        animTimer.start();
    }

    private void startGame() {
        snake = new Snake(GRID_WIDTH / 2, GRID_HEIGHT / 2);
        food = new Food();
        food.spawn(GRID_WIDTH, GRID_HEIGHT, snake);
        particles.clear();
        score = 0;
        level = 1;
        foodsEaten = 0;
        timerTicks = 0;
        startTime = System.currentTimeMillis();
        state = State.PLAYING;

        int delay = Math.max(40, 160 - (level - 1) * 10);
        if (timer != null) timer.stop();
        timer = new Timer(delay, this);
        timer.start();
    }

    private void gameOver() {
        state = State.GAME_OVER;
        timer.stop();

        // Death particles
        Point head = snake.getHead();
        particles.emitDeath(head.x, head.y, CELL_SIZE, theme.accent);

        // Shake
        shakeTimer = 15;
        shakeIntensity = 6;

        scoreManager.submitScore(score);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (state != State.PLAYING) return;

        timerTicks++;
        animFrame++;

        // Move snake
        snake.move(GRID_WIDTH, GRID_HEIGHT, wrapWalls);

        if (!snake.isAlive()) {
            gameOver();
            repaint();
            return;
        }

        // Check food collision
        if (snake.getHead().equals(food.getPosition())) {
            eatFood();
        }

        // Update particles
        particles.update();

        // Update popup
        if (popupTimer > 0) popupTimer--;

        // Update shake
        if (shakeTimer > 0) shakeTimer--;

        repaint();
    }

    private void eatFood() {
        Food.Type type = food.getType();
        Point pos = food.getPosition();

        // Apply effects based on food type
        int addScore = type.score;

        switch (type) {
            case NORMAL:
                snake.grow();
                particles.emitScorePopup(pos.x, pos.y, CELL_SIZE, type.color, type.score);
                break;

            case GOLDEN:
                // +3 segments but no growth, just bonus score
                addScore = 30;
                particles.emitScorePopup(pos.x, pos.y, CELL_SIZE, type.color, 30);
                break;

            case SPEED:
                snake.grow();
                snake.applySpeedBoost();
                particles.emitScorePopup(pos.x, pos.y, CELL_SIZE, type.color, type.score);
                break;

            case SLOW:
                snake.grow();
                // Slow effect: briefly reduce speed multiplier (inverse of speed boost)
                particles.emit(pos.x, pos.y, CELL_SIZE, type.color, 15);
                break;

            case SHIELD:
                snake.grow();
                snake.applyShield();
                particles.emit(pos.x, pos.y, CELL_SIZE, type.color, 20);
                addScore = 20;
                break;

            case GHOST:
                snake.grow();
                snake.applyGhost();
                particles.emit(pos.x, pos.y, CELL_SIZE, type.color, 20);
                addScore = 20;
                break;

            case BOMB:
                particles.emitExplosion(pos.x, pos.y, CELL_SIZE, type.color, 30);
                shakeTimer = 10;
                shakeIntensity = 8;
                addScore = -3; // penalty
                break;
        }

        // If bomb didn't cause negative growth, grow normally
        if (type.growth > 0) {
            for (int i = 0; i < type.growth; i++) snake.grow();
        }

        score += addScore;
        foodsEaten++;

        // Show popup
        popupScore = addScore;
        popupPos = pos;
        popupTimer = 30;

        // Level up every 8 foods
        int newLevel = 1 + foodsEaten / 8;
        if (newLevel > level) {
            level = newLevel;
            int newDelay = Math.max(40, 160 - (level - 1) * 10);
            timer.setDelay(newDelay);
        }

        // Spawn new food
        food.spawn(GRID_WIDTH, GRID_HEIGHT, snake);
    }

    // ============ PAINTING ============

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Screen shake offset
        int shakeX = 0, shakeY = 0;
        if (shakeTimer > 0) {
            shakeX = (rand.nextInt(shakeIntensity * 2) - shakeIntensity);
            shakeY = (rand.nextInt(shakeIntensity * 2) - shakeIntensity);
        }
        g2d.translate(shakeX, shakeY);

        if (state == State.MENU) {
            drawMenu(g2d);
        } else if (state == State.GAME_OVER) {
            drawGame(g2d);
            drawParticles(g2d);
            drawGameOver(g2d);
        } else {
            drawGame(g2d);
            drawHUD(g2d);
            drawParticles(g2d);
            if (state == State.PAUSED) drawPause(g2d);
            drawPopup(g2d);
        }

        g2d.translate(-shakeX, -shakeY);
    }

    private void drawBackground(Graphics2D g) {
        // Gradient background
        GradientPaint gp = new GradientPaint(0, 0, theme.bg1, 0, PANEL_H, theme.bg2);
        g.setPaint(gp);
        g.fillRect(0, 0, PANEL_W, PANEL_H);

        // Grid lines
        g.setColor(theme.gridColor);
        g.setStroke(new BasicStroke(0.5f));
        for (int x = 0; x <= GRID_WIDTH; x++) {
            g.drawLine(x * CELL_SIZE, 0, x * CELL_SIZE, GRID_HEIGHT * CELL_SIZE);
        }
        for (int y = 0; y <= GRID_HEIGHT; y++) {
            g.drawLine(0, y * CELL_SIZE, GRID_WIDTH * CELL_SIZE, y * CELL_SIZE);
        }
    }

    private void drawGame(Graphics2D g) {
        drawBackground(g);

        // Draw food
        if (food != null) food.draw(g, CELL_SIZE, animFrame);

        // Draw snake
        if (snake != null) snake.draw(g, CELL_SIZE);
    }

    private void drawHUD(Graphics2D g) {
        g.setFont(new Font("Monospaced", Font.BOLD, 16));
        g.setColor(theme.textColor);

        int y = GRID_HEIGHT * CELL_SIZE + 14;

        // Left: score + level
        String scoreStr = String.format("SCORE: %05d  LV: %d  🍎: %d", score, level, foodsEaten);
        g.drawString(scoreStr, 10, y + 18);

        // Center: power-up indicators
        if (snake != null) {
            StringBuilder powers = new StringBuilder();
            if (snake.hasShield()) powers.append(" 🛡SHIELD");
            if (snake.hasGhost()) powers.append(" 👻GHOST");
            if (snake.getSpeedMultiplier() > 1) powers.append(" ⚡FAST");

            if (powers.length() > 0) {
                g.setColor(theme.accent);
                g.drawString(powers.toString().trim(), PANEL_W / 2 - 60, y + 18);
            }
        }

        // Right: high score + time
        long elapsed = (System.currentTimeMillis() - startTime) / 1000;
        String timeStr = String.format("%02d:%02d", elapsed / 60, elapsed % 60);
        String rightStr = String.format("HI: %05d  ⏱%s", scoreManager.getHighScore(), timeStr);
        FontMetrics fm = g.getFontMetrics();
        g.setColor(theme.textColor);
        g.drawString(rightStr, PANEL_W - fm.stringWidth(rightStr) - 10, y + 18);

        // Bottom accent line
        g.setColor(theme.accent);
        g.fillRect(0, GRID_HEIGHT * CELL_SIZE, PANEL_W, 2);
    }

    private void drawParticles(Graphics2D g) {
        particles.draw(g);
    }

    private void drawPause(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, PANEL_W, GRID_HEIGHT * CELL_SIZE);

        g.setFont(new Font("SansSerif", Font.BOLD, 48));
        g.setColor(Color.WHITE);
        String text = "⏸ PAUSED";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (PANEL_W - fm.stringWidth(text)) / 2, GRID_HEIGHT * CELL_SIZE / 2 - 10);

        g.setFont(new Font("SansSerif", Font.PLAIN, 18));
        g.setColor(new Color(200, 200, 200));
        String sub = "Press SPACE or P to continue";
        fm = g.getFontMetrics();
        g.drawString(sub, (PANEL_W - fm.stringWidth(sub)) / 2, GRID_HEIGHT * CELL_SIZE / 2 + 30);
    }

    private void drawMenu(Graphics2D g) {
        drawBackground(g);

        // Animated decorative elements
        g.setColor(new Color(60, 220, 90, 30));
        for (int i = 0; i < 8; i++) {
            double angle = (animFrame * 0.02) + i * Math.PI / 4;
            int cx = (int)(PANEL_W / 2 + Math.cos(angle) * 150);
            int cy = (int)(GRID_HEIGHT * CELL_SIZE / 2 + Math.sin(angle * 0.7) * 100);
            g.fillOval(cx - 30, cy - 30, 60, 60);
        }

        // Title
        g.setFont(new Font("Monospaced", Font.BOLD, 52));
        g.setColor(theme.textColor);

        // Glow effect on title
        g.setColor(new Color(50, 200, 80, 40));
        g.drawString("🐍 POWERSNAKE", PANEL_W / 2 - 210 + 3, 110 + 3);
        g.setColor(theme.textColor);
        g.drawString("🐍 POWERSNAKE", PANEL_W / 2 - 210, 110);

        // Subtitle
        g.setFont(new Font("SansSerif", Font.ITALIC, 14));
        g.setColor(new Color(150, 150, 150));
        String sub = "eat. evolve. survive.";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(sub, (PANEL_W - fm.stringWidth(sub)) / 2, 140);

        // Menu items
        g.setFont(new Font("Monospaced", Font.BOLD, 22));
        int menuY = GRID_HEIGHT * CELL_SIZE / 2 - 30;

        for (int i = 0; i < MENU_ITEMS.length; i++) {
            int itemY = menuY + i * 50;
            boolean selected = (i == menuSelection);

            if (selected) {
                // Selection glow
                g.setColor(new Color(50, 200, 80, 60));
                g.fillRoundRect(PANEL_W / 2 - 140, itemY - 16, 280, 38, 12, 12);

                // Selection border
                g.setColor(new Color(50, 200, 80, 120));
                g.setStroke(new BasicStroke(1.5f));
                g.drawRoundRect(PANEL_W / 2 - 140, itemY - 16, 280, 38, 12, 12);
                g.setStroke(new BasicStroke(1));
            }

            String itemText = MENU_ITEMS[i];

            // Replace mode/theme display text
            if (i == 1) itemText = "🎨 THEME: " + theme.name();
            if (i == 2) itemText = "🔄 MODE: " + (wrapWalls ? "WRAP" : "CLASSIC");

            g.setColor(selected ? new Color(50, 220, 90) : new Color(180, 180, 180));
            fm = g.getFontMetrics();
            g.drawString(itemText, (PANEL_W - fm.stringWidth(itemText)) / 2, itemY + 10);
        }

        // Controls hint at bottom
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g.setColor(new Color(120, 120, 120));
        String hint = "↑↓  navigate  •  ENTER  select  •  WASD/arrows  play";
        fm = g.getFontMetrics();
        g.drawString(hint, (PANEL_W - fm.stringWidth(hint)) / 2, PANEL_H - 20);

        // Animated snake decoration
        drawDecorativeSnake(g);
    }

    private void drawDecorativeSnake(Graphics2D g) {
        // Simple animated dot that moves along a sine path
        g.setColor(new Color(50, 200, 80, 60));
        int sx = (int)((animFrame * 3) % (PANEL_W + 40)) - 20;
        int sy = (int)(GRID_HEIGHT * CELL_SIZE - 40 + Math.sin(animFrame * 0.05) * 15);
        g.fillOval(sx, sy, 12, 12);
    }

    private void drawGameOver(Graphics2D g) {
        // Overlay
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 0, PANEL_W, GRID_HEIGHT * CELL_SIZE);

        // Game Over panel
        int pw = 360, ph = 280;
        int px = (PANEL_W - pw) / 2, py = (GRID_HEIGHT * CELL_SIZE - ph) / 2;

        g.setColor(new Color(20, 20, 40, 220));
        g.fillRoundRect(px, py, pw, ph, 20, 20);
        g.setColor(theme.accent);
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(px, py, pw, ph, 20, 20);
        g.setStroke(new BasicStroke(1));

        // Title
        g.setFont(new Font("Monospaced", Font.BOLD, 36));
        g.setColor(new Color(255, 80, 80));
        String title = "💀 GAME OVER";
        FontMetrics fm = g.getFontMetrics();
        g.drawString(title, (PANEL_W - fm.stringWidth(title)) / 2, py + 55);

        // Stats
        g.setFont(new Font("Monospaced", Font.PLAIN, 18));
        g.setColor(theme.textColor);

        long elapsed = (System.currentTimeMillis() - startTime) / 1000;
        String[] stats = {
            String.format("SCORE     %05d", score),
            String.format("HIGH      %05d", scoreManager.getHighScore()),
            String.format("LENGTH    %d", snake != null ? snake.length() : 0),
            String.format("FOODS     %d", foodsEaten),
            String.format("LEVEL     %d", level),
            String.format("TIME      %02d:%02d", elapsed / 60, elapsed % 60)
        };

        int statY = py + 90;
        for (String stat : stats) {
            g.drawString(stat, px + 50, statY);
            statY += 28;
        }

        // New high score indicator
        if (score > 0 && score >= scoreManager.getHighScore()) {
            g.setFont(new Font("SansSerif", Font.BOLD, 20));
            g.setColor(new Color(255, 215, 0));
            String newHigh = "🏆 NEW HIGH SCORE!";
            fm = g.getFontMetrics();
            g.drawString(newHigh, (PANEL_W - fm.stringWidth(newHigh)) / 2, py + ph - 30);
        }

        // Hint
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(new Color(150, 150, 150));
        String hint = "Press ENTER or SPACE to restart  •  ESC for menu";
        fm = g.getFontMetrics();
        g.drawString(hint, (PANEL_W - fm.stringWidth(hint)) / 2, PANEL_H - 20);
    }

    private void drawPopup(Graphics2D g) {
        if (popupTimer <= 0 || popupPos == null) return;

        float t = (float) popupTimer / 30f;
        int yOff = (int) ((1 - t) * 40);

        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        Color popColor = popupScore >= 0 ? new Color(255, 215, 0) : new Color(255, 50, 50);
        int alpha = (int) (t * 255);
        g.setColor(new Color(popColor.getRed(), popColor.getGreen(), popColor.getBlue(), alpha));

        String text = (popupScore >= 0 ? "+" : "") + popupScore;
        int px = popupPos.x * CELL_SIZE + CELL_SIZE / 2;
        int py = popupPos.y * CELL_SIZE + CELL_SIZE / 2 - yOff;
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, px - fm.stringWidth(text) / 2, py);
    }

    // ============ INPUT ============

    @Override
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();

        switch (state) {
            case MENU:      handleMenuInput(key);      break;
            case PLAYING:   handleGameInput(key);      break;
            case PAUSED:    handlePauseInput(key);      break;
            case GAME_OVER: handleGameOverInput(key);   break;
        }
    }

    private void handleMenuInput(int key) {
        if (key == KeyEvent.VK_UP || key == KeyEvent.VK_W) {
            menuSelection = (menuSelection - 1 + MENU_ITEMS.length) % MENU_ITEMS.length;
            repaint();
        } else if (key == KeyEvent.VK_DOWN || key == KeyEvent.VK_S) {
            menuSelection = (menuSelection + 1) % MENU_ITEMS.length;
            repaint();
        } else if (key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE) {
            switch (menuSelection) {
                case 0: startGame(); break;
                case 1:
                    Theme[] themes = Theme.values();
                    theme = themes[(theme.ordinal() + 1) % themes.length];
                    MENU_ITEMS[1] = "🎨 THEME: " + theme.name();
                    break;
                case 2:
                    wrapWalls = !wrapWalls;
                    MENU_ITEMS[2] = "🔄 MODE: " + (wrapWalls ? "WRAP" : "CLASSIC");
                    break;
                case 3: System.exit(0); break;
            }
            repaint();
        }
    }

    private void handleGameInput(int key) {
        switch (key) {
            case KeyEvent.VK_UP:
            case KeyEvent.VK_W:     snake.setDirection(Snake.Direction.UP);    break;
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_S:     snake.setDirection(Snake.Direction.DOWN);  break;
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_A:     snake.setDirection(Snake.Direction.LEFT);  break;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_D:     snake.setDirection(Snake.Direction.RIGHT); break;
            case KeyEvent.VK_SPACE:
            case KeyEvent.VK_P:
                state = State.PAUSED;
                if (timer != null) timer.stop();
                repaint();
                break;
            case KeyEvent.VK_ESCAPE:
                if (timer != null) timer.stop();
                state = State.MENU;
                repaint();
                break;
        }
    }

    private void handlePauseInput(int key) {
        if (key == KeyEvent.VK_SPACE || key == KeyEvent.VK_P) {
            state = State.PLAYING;
            if (timer != null) timer.start();
            repaint();
        } else if (key == KeyEvent.VK_ESCAPE) {
            if (timer != null) timer.stop();
            state = State.MENU;
            repaint();
        }
    }

    private void handleGameOverInput(int key) {
        if (key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE) {
            startGame();
        } else if (key == KeyEvent.VK_ESCAPE) {
            state = State.MENU;
            repaint();
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {}

    @Override
    public void keyTyped(KeyEvent e) {}
}
