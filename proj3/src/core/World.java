package core;

import tileengine.TETile;
import tileengine.Tileset;
import utils.RandomUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 负责保存二维瓦片网格并根据种子生成伪随机世界。
 */
public class World {
    public static final int WIDTH = 80;
    public static final int HEIGHT = 40;

    private static final int MIN_ROOM_WIDTH = 5;
    private static final int MAX_ROOM_WIDTH = 13;
    private static final int MIN_ROOM_HEIGHT = 4;
    private static final int MAX_ROOM_HEIGHT = 9;
    private static final int MIN_ROOMS = 19;
    private static final int MAX_ROOMS = 28;
    private static final int MAX_ROOM_ATTEMPTS = 500;
    // 两房间之间保留至少 2 格空隙，避免走廊紧贴或穿过相邻房间导致视觉粘连
    private static final int ROOM_PADDING = 2;

    private final TETile[][] tiles;
    private final Random random;
    private final List<Room> rooms;


    private int avatarX;
    private int avatarY;

    private static final int NUM_COINS = 8; // 想放几个都可以，比如 6~10 个
    private final boolean[][] hasCoin;
    private int totalCoins;
    private int collectedCoins;

    private static final int MIN_ENEMIES = 2;
    private static final int MAX_ENEMIES = 5;
    private static final int MIN_ENEMY_SPAWN_DIST = 15;
    private final List<Enemy> enemies;
    private int moveCount;
    private boolean showPath;

    public World(long seed) {
        this.tiles = new TETile[WIDTH][HEIGHT];
        this.random = new Random(seed);
        this.rooms = new ArrayList<>();
        this.hasCoin = new boolean[WIDTH][HEIGHT];
        this.enemies = new ArrayList<>();
        this.showPath = true;

        initEmptyWorld();
        generateRooms();
        connectRooms();
        buildWalls();
        placeAvatar();
        placeCoins();
        placeEnemies();
        updateEnemyPaths();
    }

    public TETile[][] getTiles() {
        TETile[][] frame = new TETile[WIDTH][HEIGHT];
        for (int x = 0; x < WIDTH; x += 1) {
            for (int y = 0; y < HEIGHT; y += 1) {
                frame[x][y] = tiles[x][y];
            }
        }
        if (showPath) {
            for (Enemy e : enemies) {
                for (int[] pos : e.getPath()) {
                    frame[pos[0]][pos[1]] = Tileset.PATH;
                }
            }
        }
        for (int x = 0; x < WIDTH; x += 1) {
            for (int y = 0; y < HEIGHT; y += 1) {
                if (hasCoin[x][y]) {
                    frame[x][y] = Tileset.COIN;
                }
            }
        }
        for (Enemy e : enemies) {
            frame[e.getX()][e.getY()] = e.getTile();
        }
        if (!isCaught()) {
            frame[avatarX][avatarY] = Tileset.AVATAR;
        }
        return frame;
    }

    /**
     * 将整个二维网格初始化为 Tileset.NOTHING，避免渲染时出现 NullPointerException。
     */
    private void initEmptyWorld() {
        for (int x = 0; x < WIDTH; x += 1) {
            for (int y = 0; y < HEIGHT; y += 1) {
                tiles[x][y] = Tileset.NOTHING;
            }
        }
    }

    /**
     * 将指定房间的内部区域填充为地板（Tileset.FLOOR）。
     */
    private void drawRoom(Room room) {
        for (int x = room.getX(); x < room.getX() + room.getWidth(); x += 1) {
            for (int y = room.getY(); y < room.getY() + room.getHeight(); y += 1) {
                tiles[x][y] = Tileset.FLOOR;
            }
        }
    }

    /**
     * 在四周保留至少 1 格边界的前提下，随机生成若干互不重叠的矩形房间。
     */
    private void generateRooms() {
        int targetRooms = RandomUtils.uniform(random, MIN_ROOMS, MAX_ROOMS + 1);
        for (int attempt = 0; attempt < MAX_ROOM_ATTEMPTS && rooms.size() < targetRooms; attempt += 1) {
            int width = RandomUtils.uniform(random, MIN_ROOM_WIDTH, MAX_ROOM_WIDTH + 1);
            int height = RandomUtils.uniform(random, MIN_ROOM_HEIGHT, MAX_ROOM_HEIGHT + 1);
            int x = RandomUtils.uniform(random, 1, WIDTH - width);
            int y = RandomUtils.uniform(random, 1, HEIGHT - height);

            Room candidate = new Room(x, y, width, height);
            if (!overlapsExisting(candidate)) {
                rooms.add(candidate);
                drawRoom(candidate);
            }
        }
    }

    private boolean overlapsExisting(Room candidate) {
        for (Room room : rooms) {
            if (room.overlaps(candidate, ROOM_PADDING)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 采用 Prim 最小生成树思路，每次将距离已连通集合最近的未连通房间用 L 形走廊连接。
     */
    private void connectRooms() {
        if (rooms.size() < 2) {
            return;
        }

        List<Room> connected = new ArrayList<>();
        List<Room> unconnected = new ArrayList<>(rooms);
        connected.add(unconnected.remove(0));

        while (!unconnected.isEmpty()) {
            Room bestConnected = null;
            Room bestUnconnected = null;
            int bestIndex = -1;
            int minDist = Integer.MAX_VALUE;

            for (Room a : connected) {
                for (int i = 0; i < unconnected.size(); i += 1) {
                    Room b = unconnected.get(i);
                    int dist = Math.abs(a.centerX() - b.centerX())
                            + Math.abs(a.centerY() - b.centerY());
                    if (dist < minDist) {
                        minDist = dist;
                        bestConnected = a;
                        bestUnconnected = b;
                        bestIndex = i;
                    }
                }
            }

            connectTwoRooms(bestConnected, bestUnconnected);
            connected.add(unconnected.remove(bestIndex));
        }
    }

    /**
     * 在两个房间的中心之间挖一条宽度为 1 的 L 形走廊。
     */
    private void connectTwoRooms(Room r1, Room r2) {
        int x1 = r1.centerX();
        int y1 = r1.centerY();
        int x2 = r2.centerX();
        int y2 = r2.centerY();

        if (random.nextBoolean()) {
            drawHorizontalHallway(x1, x2, y1);
            drawVerticalHallway(y1, y2, x2);
        } else {
            drawVerticalHallway(y1, y2, x1);
            drawHorizontalHallway(x1, x2, y2);
        }
    }

    private void drawHorizontalHallway(int xStart, int xEnd, int y) {
        int minX = Math.min(xStart, xEnd);
        int maxX = Math.max(xStart, xEnd);
        for (int x = minX; x <= maxX; x += 1) {
            tiles[x][y] = Tileset.FLOOR;
        }
    }

    private void drawVerticalHallway(int yStart, int yEnd, int x) {
        int minY = Math.min(yStart, yEnd);
        int maxY = Math.max(yStart, yEnd);
        for (int y = minY; y <= maxY; y += 1) {
            tiles[x][y] = Tileset.FLOOR;
        }
    }

    /**
     * 在房间和走廊地板全部铺设完成后，统一在所有紧邻地板的空白处放置墙壁。
     */
    private void buildWalls() {
        for (int x = 0; x < WIDTH; x += 1) {
            for (int y = 0; y < HEIGHT; y += 1) {
                if (Tileset.NOTHING.equals(tiles[x][y]) && hasAdjacentFloor(x, y)) {
                    tiles[x][y] = Tileset.WALL;
                }
            }
        }
    }

    private boolean hasAdjacentFloor(int x, int y) {
        for (int dx = -1; dx <= 1; dx += 1) {
            for (int dy = -1; dy <= 1; dy += 1) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                int nx = x + dx;
                int ny = y + dy;
                if (nx >= 0 && nx < WIDTH && ny >= 0 && ny < HEIGHT
                        && Tileset.FLOOR.equals(tiles[nx][ny])) {
                    return true;
                }
            }
        }
        return false;
    }

    private void placeAvatar() {
        Room startRoom = rooms.get(0);
        avatarX = startRoom.centerX();
        avatarY = startRoom.centerY();
        //tiles[avatarX][avatarY] = Tileset.AVATAR;
    }

    public boolean moveAvatar(int dx, int dy) {
        int nextX = avatarX + dx;
        int nextY = avatarY + dy;
        if (!isWalkable(nextX, nextY)) {
            return false;
        }
        avatarX = nextX;
        avatarY = nextY;
        if (!isCaught() && hasCoin[avatarX][avatarY]) {
            hasCoin[avatarX][avatarY] = false;
            collectedCoins += 1;
        }
        moveCount += 1;
        if (!isCaught() && !allCoinsCollected()) {
            for (Enemy e : enemies) {
                if (moveCount % e.getMovePeriod() == 0) {
                    List<int[]> path = PathFinder.findPath(tiles, e.getX(), e.getY(), avatarX, avatarY);
                    if (!path.isEmpty()) {
                        int[] nextStep = path.get(0);
                        if (!hasEnemyAt(nextStep[0], nextStep[1])) {
                            e.setPosition(nextStep[0], nextStep[1]);
                        }
                    }
                }
                if (isCaught()) {
                    break;
                }
            }
        }
        updateEnemyPaths();
        return true;
    }

    private boolean isWalkable(int x, int y) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT) {
            return false;
        }
        TETile target = tiles[x][y];
        return !Tileset.WALL.equals(target) && !Tileset.NOTHING.equals(target);
    }

    public TETile getTile(int x, int y) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT) {
            return null;
        }
        Enemy enemyAt = getEnemyAt(x, y);
        if (enemyAt != null) {
            return enemyAt.getTile();
        }
        if (x == avatarX && y == avatarY) {
            return Tileset.AVATAR;
        }
        if (hasCoin[x][y]) {
            return Tileset.COIN;
        }
        if (showPath && isOnAnyEnemyPath(x, y)) {
            return Tileset.PATH;
        }
        return tiles[x][y];
    }

    private void placeCoins() {
        if (rooms.size() < 2) {
            return;
        }
        int target = Math.min(NUM_COINS, rooms.size() - 1);
        while (totalCoins < target) {
            Room room = rooms.get(RandomUtils.uniform(random, 1, rooms.size()));
            int cx = RandomUtils.uniform(random, room.getX(), room.getX() + room.getWidth());
            int cy = RandomUtils.uniform(random, room.getY(), room.getY() + room.getHeight());
            if (!hasCoin[cx][cy]) {
                hasCoin[cx][cy] = true;
                totalCoins += 1;
            }
        }
    }

    public int getCollectedCoins() {
        return collectedCoins;
    }

    public int getTotalCoins() {
        return totalCoins;
    }

    public boolean allCoinsCollected() {
        return totalCoins > 0 && collectedCoins >= totalCoins;
    }

    private void placeEnemies() {
        if (rooms.size() < 2) {
            return;
        }
        int targetCount = RandomUtils.uniform(random, MIN_ENEMIES, MAX_ENEMIES + 1);
        int count = Math.min(targetCount, rooms.size() - 1);

        List<Room> candidates = new ArrayList<>();
        for (int i = 1; i < rooms.size(); i += 1) {
            Room room = rooms.get(i);
            int dist = Math.abs(room.centerX() - avatarX)
                    + Math.abs(room.centerY() - avatarY);
            if (dist >= MIN_ENEMY_SPAWN_DIST) {
                candidates.add(room);
            }
        }
        if (candidates.size() < count) {
            candidates.clear();
            for (int i = 1; i < rooms.size(); i += 1) {
                candidates.add(rooms.get(i));
            }
        }

        for (int i = 0; i < count; i += 1) {
            int idx = RandomUtils.uniform(random, candidates.size());
            Room chosen = candidates.remove(idx);
            int period = (i == 0) ? 2 : 3;
            TETile tile = (i == 0) ? Tileset.ENEMY : Tileset.SLOW_ENEMY;
            enemies.add(new Enemy(chosen.centerX(), chosen.centerY(), period, tile));
        }
    }

    private void updateEnemyPaths() {
        for (Enemy e : enemies) {
            e.setPath(PathFinder.findPath(tiles, e.getX(), e.getY(), avatarX, avatarY));
        }
    }

    public boolean isCaught() {
        return hasEnemyAt(avatarX, avatarY);
    }

    public void toggleShowPath() {
        showPath = !showPath;
    }

    private Enemy getEnemyAt(int x, int y) {
        for (Enemy e : enemies) {
            if (e.isAt(x, y)) {
                return e;
            }
        }
        return null;
    }

    private boolean hasEnemyAt(int x, int y) {
        return getEnemyAt(x, y) != null;
    }

    private boolean isOnAnyEnemyPath(int x, int y) {
        for (Enemy e : enemies) {
            if (e.isOnPath(x, y)) {
                return true;
            }
        }
        return false;
    }
}
