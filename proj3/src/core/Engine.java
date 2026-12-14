package core;

import edu.princeton.cs.algs4.StdDraw;
import tileengine.TERenderer;

import java.awt.Color;
import java.awt.Font;

import tileengine.TETile;

public class Engine {
    private static final int HUD_HEIGHT = 2;
    private final TERenderer ter = new TERenderer();
    private World world;

    private long currentSeed;
    private StringBuilder moveHistory = new StringBuilder();


    public void start() {
        ter.initialize(World.WIDTH, World.HEIGHT + HUD_HEIGHT);
        runMenuLoop();
    }

    private void runMenuLoop() {
        drawMainMenu();
        while (true) {
            if (StdDraw.hasNextKeyTyped()) {
                char key = Character.toUpperCase(StdDraw.nextKeyTyped());
                if (key == 'N') {
                    currentSeed = promptForSeed();
                    moveHistory = new StringBuilder();
                    world = new World(currentSeed);
                    runGameLoop();
                    drawMainMenu();
                } else if (key == 'L') {
                    if (SaveManager.hasSave()) {
                        SaveManager.SaveData data = SaveManager.load();
                        currentSeed = data.seed;
                        moveHistory = new StringBuilder(data.moves);
                        world = new World(currentSeed);
                        for (int i = 0; i < data.moves.length(); i += 1) {
                            applyMove(data.moves.charAt(i));
                        }
                        runGameLoop();
                        drawMainMenu();
                    }
                } else if (key == 'Q') {
                    System.exit(0);
                }
            }
            StdDraw.pause(16);
        }
    }

    private void drawMainMenu() {
        int totalHeight = World.HEIGHT + HUD_HEIGHT;
        double centerX = World.WIDTH / 2.0;
        StdDraw.clear(Color.BLACK);
        StdDraw.setPenColor(Color.WHITE);
        StdDraw.setFont(new Font("Monaco", Font.BOLD, 36));
        StdDraw.text(centerX, totalHeight * 0.75, "CS61B: Project 3");
        StdDraw.setFont(new Font("Monaco", Font.PLAIN, 20));
        StdDraw.text(centerX, totalHeight * 0.50, "(N) New Game");
        StdDraw.text(centerX, totalHeight * 0.42, "(L) Load Game");
        StdDraw.text(centerX, totalHeight * 0.34, "(Q) Quit");
        StdDraw.show();
    }

    private long promptForSeed() {
        StringBuilder sb = new StringBuilder();
        drawSeedPrompt(sb.toString());

        while (true) {
            if (StdDraw.hasNextKeyTyped()) {
                char key = Character.toUpperCase(StdDraw.nextKeyTyped());
                if (Character.isDigit(key)) {
                    sb.append(key);
                    drawSeedPrompt(sb.toString());
                } else if (key == 'S' && sb.length() > 0) {
                    return Long.parseLong(sb.toString());
                }
            }
            StdDraw.pause(16);
        }
    }

    private void drawSeedPrompt(String seedInput) {
        int totalHeight = World.HEIGHT + HUD_HEIGHT;
        double centerX = World.WIDTH / 2.0;

        StdDraw.clear(Color.BLACK);
        StdDraw.setPenColor(Color.WHITE);

        StdDraw.setFont(new Font("Monaco", Font.BOLD, 30));
        StdDraw.text(centerX, totalHeight * 0.65, "Enter Seed (Press S to Start):");

        StdDraw.setFont(new Font("Monaco", Font.PLAIN, 24));
        StdDraw.text(centerX, totalHeight * 0.50, seedInput);

        StdDraw.show();
    }

    private void runGameLoop() {
        String lastDescription = getMouseTileDescription();
        renderWorldWithHUD(lastDescription);

        boolean colonPressed = false;
        while (true) {
            boolean needRender = false;
            if (StdDraw.hasNextKeyTyped()) {
                char key = Character.toUpperCase(StdDraw.nextKeyTyped());
                if (colonPressed) {
                    if (key == 'Q') {
                        SaveManager.save(currentSeed, moveHistory.toString());
                        System.exit(0);
                    }
                    colonPressed = (key == ':');
                } else if (key == ':') {
                    colonPressed = true;
                } else if (key == 'P') {
                    world.toggleShowPath();
                    needRender = true;
                } else {
                    boolean moved = applyMove(key);
                    if (moved) {
                        moveHistory.append(key);
                        needRender = true;
                        if (world.allCoinsCollected() || world.isCaught()) {
                            renderWorldWithHUD(getMouseTileDescription());
                            StdDraw.pause(3000);
                            while (StdDraw.hasNextKeyTyped()) {
                                StdDraw.nextKeyTyped();
                            }
                            return;
                        }
                    }
                }
            }

            String currentDescription = getMouseTileDescription();
            if (!currentDescription.equals(lastDescription)) {
                needRender = true;
                lastDescription = currentDescription;
            }

            if (needRender) {
                renderWorldWithHUD(currentDescription);
            }
            StdDraw.pause(16);
        }
    }

    private String getMouseTileDescription() {
        int mouseX = (int) Math.floor(StdDraw.mouseX());
        int mouseY = (int) Math.floor(StdDraw.mouseY());
        TETile tile = world.getTile(mouseX, mouseY);
        if (tile == null) {
            return "";
        }
        return tile.description();
    }

    private void drawHUD(String tileDescription) {
        StdDraw.setPenColor(Color.DARK_GRAY);
        StdDraw.line(0, World.HEIGHT, World.WIDTH, World.HEIGHT);
        StdDraw.setFont(new Font("Monaco", Font.PLAIN, 16));

        if (world.isCaught()) {
            StdDraw.setPenColor(Color.RED);
            StdDraw.text(World.WIDTH / 2.0, World.HEIGHT + HUD_HEIGHT / 2.0,
                    "Caught by enemies! Return in 3 seconds.");
            return;
        }

        if (world.allCoinsCollected()) {
            StdDraw.setPenColor(Color.YELLOW);
            StdDraw.text(World.WIDTH / 2.0, World.HEIGHT + HUD_HEIGHT / 2.0,
                    "Collected all coins! Return in 3 seconds.");
            return;
        }

        StdDraw.setPenColor(Color.WHITE);
        StdDraw.textLeft(1, World.HEIGHT + HUD_HEIGHT / 2.0, "Tile: " + tileDescription);
        StdDraw.textRight(World.WIDTH - 1, World.HEIGHT + HUD_HEIGHT / 2.0, "WASD: Move | P: Path | :Q: Save & Quit");

        String coinText = "Coins: " + world.getCollectedCoins() + " / " + world.getTotalCoins();
        StdDraw.text(World.WIDTH / 2.0, World.HEIGHT + HUD_HEIGHT / 2.0, coinText);
    }

    private void renderWorldWithHUD(String tileDescription) {
        StdDraw.clear(Color.BLACK);
        ter.resetFont();
        ter.drawTiles(world.getTiles());
        drawHUD(tileDescription);
        StdDraw.show();
    }

    private boolean applyMove(char key) {
        if (key == 'W') {
            return world.moveAvatar(0, 1);
        } else if (key == 'S') {
            return world.moveAvatar(0, -1);
        } else if (key == 'A') {
            return world.moveAvatar(-1, 0);
        } else if (key == 'D') {
            return world.moveAvatar(1, 0);
        }
        return false;
    }


}
