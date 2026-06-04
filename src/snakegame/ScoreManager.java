package snakegame;

import java.io.*;
import java.nio.file.*;

public class ScoreManager {
    private static final String SCORE_FILE = "highscore.dat";
    private int highScore = 0;

    public ScoreManager() {
        loadHighScore();
    }

    public int getHighScore() { return highScore; }

    public void submitScore(int score) {
        if (score > highScore) {
            highScore = score;
            saveHighScore();
        }
    }

    private void loadHighScore() {
        try {
            String data = Files.readString(Path.of(SCORE_FILE)).trim();
            highScore = Integer.parseInt(data);
        } catch (Exception ignored) {}
    }

    private void saveHighScore() {
        try {
            Files.writeString(Path.of(SCORE_FILE), String.valueOf(highScore));
        } catch (Exception ignored) {}
    }
}
