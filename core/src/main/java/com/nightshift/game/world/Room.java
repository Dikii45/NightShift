package com.nightshift.game.world;

import com.nightshift.game.Shop;
import com.nightshift.game.res.Art;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;

import java.util.Arrays;

/** One map of the shop: its tiles, the furniture on it and how to walk around it. Who walks here is up to {@link Shop}. */
public abstract class Room {
    //размер одной клетки 16 на 16 пикселей
    public static final int T = 16;

    // все комнаты одного размера: камера в NightShiftGame одна на все комнаты
    public static final int COLS = 24, ROWS = 15;

    // переворот Y: в MAP ряды считаются сверху вниз, а на экране (и в tx/ty) — снизу вверх
    public static int ty(int row) {
        return ROWS - 1 - row;
    }

    private static final int[] DX = {1, -1, 0, 0}, DY = {0, 0, 1, -1};

    //что и где рисовать
    public static final class Decal {
        private final TextureRegion region;
        private final float x, y;

        Decal(TextureRegion region, float x, float y) {
            this.region = region;
            this.x = x;
            this.y = y;
        }

        public TextureRegion getRegion() {
            return region;
        }

        public float getX() {
            return x;
        }

        public float getY() {
            return y;
        }
    }

    /**
     * A doorway into another room. Stepping onto one of its tiles takes you through: you come out on the
     * same spot of the arrival area on the other side (a doorway two tiles wide has a two-tile arrival area).
     */
    public static final class Door {
        private final int tx, ty, w, h;        // клетки проёма в этой комнате (tx, ty — левая нижняя)
        private final Room to;                 // куда ведёт
        private final int toTx, toTy;          // левая нижняя клетка, где оказываешься в той комнате

        Door(int tx, int ty, int w, int h, Room to, int toTx, int toTy) {
            this.tx = tx;
            this.ty = ty;
            this.w = w;
            this.h = h;
            this.to = to;
            this.toTx = toTx;
            this.toTy = toTy;
        }

        boolean contains(int x, int y) {
            return x >= tx && x < tx + w && y >= ty && y < ty + h;
        }

        public Room getTo() {
            return to;
        }

        public int getTx() {
            return tx;
        }

        public int getTy() {
            return ty;
        }

        public int getToTx() {
            return toTx;
        }

        public int getToTy() {
            return toTy;
        }
    }

    /** The passage between the sales floor and the cold room is two tiles tall, in the same rows in both rooms. */
    public static final int PASSAGE_TOP_ROW = 9, PASSAGE_BOTTOM_ROW = 10;

    protected final Art art;                                         //картинка
    /*Карта
     * # — стена (тёмное дерево);
     *  w — стена с обоями (то, что видно у верхней стены);
     * . — пол;
     * D — входная дверь;
     * C — закрытая дверь в другую комнату (сплошная, как стена);
     * P — открытый проход со шторкой из полосок (по нему можно ходить);
     * W — открытый дверной проём (на склад и обратно);
     * o — улица за стеной (асфальт, туда не пройти).
     * */
    // карта хранится как char[][], а не String[], потому что строки в Java менять нельзя, а дверь должна открываться
    private final char[][] tiles = new char[COLS][ROWS];
    private final Array<Door> doors = new Array<>();                 //двери в другие комнаты
    private final Array<Fixture> fixtures = new Array<>();           //вся мебель
    private final Array<Decal> decals = new Array<>();               //украшения
    public final Array<Upgrade> upgrades = new Array<>();           //Улучшения
    private final Fixture[][] fixtureAt = new Fixture[COLS][ROWS];
    private final Upgrade[][] upgradeAt = new Upgrade[COLS][ROWS];   //поле с улучшениями

    protected Room(Art art, String[] map) {
        if (map.length != ROWS || map[0].length() != COLS) {
            throw new IllegalArgumentException("A room map must be " + COLS + "x" + ROWS + " tiles");
        }
        this.art = art;
        for (int row = 0; row < ROWS; row++) {
            for (int tx = 0; tx < COLS; tx++) tiles[tx][ty(row)] = map[row].charAt(tx);
        }
    }

    // ---------------------------------------------------------------- read-only access for drawing

    public Array<Fixture> getFixtures() {
        return fixtures;
    }

    public Array<Decal> getDecals() {
        return decals;
    }

    public TextureRegion getFloor() {
        return art.floor;
    }

    public TextureRegion getWallUpper() {
        return art.wallUpper;
    }

    public TextureRegion getWallLower() {
        return art.wallLower;
    }

    //прорисовка карты
    public char tile(int tx, int ty) {
        if (tx < 0 || ty < 0 || tx >= COLS || ty >= ROWS) return '#';
        return tiles[tx][ty];
    }

    // ---------------------------------------------------------------- doors to other rooms

    /**
     * Adds a doorway {@code w} by {@code h} tiles with its top-left tile at (col, row), counted like in the map,
     * leading to {@code to}; you come out in the area of the same size whose top-left tile is (toCol, toRow).
     * Where a door is, the map already says with C, P or W, so a door anywhere else is a mistake and fails at once.
     */
    public void addDoor(int col, int row, int w, int h, Room to, int toCol, int toRow) {
        for (int x = col; x < col + w; x++) {
            for (int r = row; r < row + h; r++) {
                char tile = tile(x, ty(r));
                if (tile != 'C' && tile != 'P' && tile != 'W') {
                    throw new IllegalArgumentException("No doorway in the map at column " + x + ", row " + r);
                }
            }
        }
        doors.add(new Door(col, ty(row + h - 1), w, h, to, toCol, ty(toRow + h - 1)));
    }

    /** The door on a tile, or null if the tile is not a doorway. */
    public Door doorAt(int tx, int ty) {
        for (Door door : doors) if (door.contains(tx, ty)) return door;
        return null;
    }

    /** The door that leads straight into the given room, or null if there is none. */
    public Door doorTo(Room room) {
        for (Door door : doors) if (door.getTo() == room) return door;
        return null;
    }

    /** Turns the closed door ('C') into an open passage ('P'). */
    public void openPassage() {
        for (int tx = 0; tx < COLS; tx++) {
            for (int ty = 0; ty < ROWS; ty++) if (tiles[tx][ty] == 'C') tiles[tx][ty] = 'P';
        }
    }

    /** The furniture on a tile, or null if there is none (or the tile is off the map). */
    public Fixture fixtureAt(int tx, int ty) {
        if (tx < 0 || ty < 0 || tx >= COLS || ty >= ROWS) return null;
        Fixture f = fixtureAt[tx][ty];
        return f != null && f.isHidden() ? null : f;        // спрятанной мебели как будто нет
    }

    // ---------------------------------------------------------------- layout

    //ставим героя на поле
    public static float tileX(int tx) {
        return tx * T + T / 2f;
    }

    public static float tileY(int ty) {
        return ty * T + 4;
    }

    //ставим полку
    void shelf(Product product, int col, int row) {
        shelf(product, col, row, 4);        // при создании полки добавляем 4 товара
    }

    public void shelf(Product product, int col, int row, int stock) {
        Fixture f = new Fixture(Fixture.Kind.SHELF, col, ty(row), 3, 1, product, art.shelf);
        f.addStock(stock);
        add(f);
    }

    //ставим холодильник: для игры это та же полка, только с другой картинкой
    public void fridge(Product product, int col, int row, int stock) {
        Fixture f = new Fixture(Fixture.Kind.SHELF, col, ty(row), 3, 1, product, art.fridge);
        f.addStock(stock);
        add(f);
    }

    //ставим стеллаж склада: на нём хранятся целые коробки одного товара
    void rack(Product product, int col, int row, int boxes) {
        TextureRegion texture = product.isChilled() ? art.coldRack : art.rack;
        Fixture f = new Fixture(Fixture.Kind.RACK, col, ty(row), 3, 1, product, texture);
        f.addStock(boxes);
        add(f);
    }

    //добавляем декор
    void decor(TextureRegion region, int col, int row) {
        add(new Fixture(Fixture.Kind.DECOR, col, ty(row), 1, 1, null, region));
    }

    void decal(TextureRegion region, float x, float y) {
        decals.add(new Decal(region, x, y));
    }

    //добавляем мебель
    public void add(Fixture f) {
        fixtures.add(f);
        for (int x = f.getTx(); x < f.getTx() + f.getW(); x++){
            for (int y = f.getTy(); y < f.getTy() + f.getH(); y++){
                fixtureAt[x][y] = f;                        // заполняем место на карте
            }
        }
    }

    public void add(Upgrade u){
        upgrades.add(u);
        if (u.getTx() >= 0 && u.getTy() >= 0 && u.getTx() < COLS && u.getTy() < ROWS) upgradeAt[u.getTx()][u.getTy()] = u;   // заполняем место на карте
    }

    /** Finds where customers stand to use each piece of furniture. Call again after furniture is added. */
    public void findAccessTiles() {
        for (Fixture f : fixtures) findAccessTile(f);
    }

    private void findAccessTile(Fixture f) {
        int tx = f.getTx(), ty = f.getTy(), w = f.getW(), h = f.getH();
        int mid = tx + w / 2;
        int[][] candidates = {{mid, ty - 1}, {mid, ty + h}, {tx - 1, ty}, {tx + w, ty}};
        for (int[] c : candidates) {
            //проверка стоит ли там что то
            if (walkable(c[0], c[1])) {
                f.setAccess(c[0], c[1]);
                return;
            }
        }
    }

    //Проверка стоит что-то на месте или нет
    public boolean walkable(int tx, int ty) {
        char tile = tile(tx, ty);
        return (tile == '.' || tile == 'P' || tile == 'W') && fixtureAt(tx, ty) == null;
    }

    public Fixture shelfFor(Product product) {
        int stock = 0;
        Fixture bestFixture = null;

        // в случае если все полки пустые
        Fixture sF = null;

        for (Fixture f : fixtures) {
            if (f.isHidden()) continue;
            if (f.getKind() == Fixture.Kind.SHELF && f.getProduct() == product && f.getStock() > stock) {
                bestFixture = f;
                stock = f.getStock();
            }
            if (f.getKind() == Fixture.Kind.SHELF && f.getProduct() == product) sF = f;
        }

        if (stock == 0) return sF ; else return bestFixture;

    }

    /** Breadth-first search over floor tiles. Returns the tile centers to walk through, excluding the start. */
    public Array<Vector2> findPath(float fromX, float fromY, int toX, int toY) {
        Array<Vector2> path = new Array<>();
        int start = (int) (fromY / T) * COLS + (int) (fromX / T), goal = toY * COLS + toX;
        if (start == goal) {
            path.add(new Vector2(tileX(toX), tileY(toY)));
            return path;
        }
        int[] previous = new int[COLS * ROWS];
        Arrays.fill(previous, -1);
        previous[start] = start;
        IntArray open = new IntArray();
        open.add(start);
        for (int i = 0; i < open.size && previous[goal] == -1; i++) {
            int current = open.get(i);
            for (int d = 0; d < 4; d++) {
                int nx = current % COLS + DX[d], ny = current / COLS + DY[d];
                if (!walkable(nx, ny)) continue;
                int next = ny * COLS + nx;
                if (previous[next] != -1) continue;
                previous[next] = current;
                open.add(next);
            }
        }
        if (previous[goal] == -1) return path;
        for (int n = goal; n != start; n = previous[n]) path.insert(0, new Vector2(tileX(n % COLS), tileY(n / COLS)));
        return path;
    }
}
