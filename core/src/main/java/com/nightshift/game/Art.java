package com.nightshift.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

/**
 * All game graphics. They are painted pixel by pixel into pixmaps at startup,
 * so the prototype needs no image files. Pixmap coordinates start at the top-left corner.
 */
public final class Art implements Disposable {
    public static final int CHAR_W = 12, CHAR_H = 20;

    /** Colors of one character's sprite sheet. */
    private static final class Look {
        final Color skin, hair, shirt, pants, hat;
        final boolean longHair, apron;

        Look(String skin, String hair, String shirt, String pants, String hat, boolean longHair, boolean apron) {
            this.skin = c(skin);
            this.hair = c(hair);
            this.shirt = c(shirt);
            this.pants = c(pants);
            this.hat = hat == null ? null : c(hat);
            this.longHair = longHair;
            this.apron = apron;
        }
    }

    private interface Painter {
        void paint(Pixmap p);
    }

    private static final Look CASHIER = new Look("f1c9a5", "6b3e26", "e8e2d0", "3b4a6b", null, true, true);
    /** The hired second cashier: same uniform, different person. */
    private static final Look HELPER = new Look("c68642", "2b1d16", "e8e2d0", "3b4a6b", null, false, true);
    private static final String[] SKINS = {"f1c9a5", "e0ac69", "c68642", "8d5524", "ffdbac"};
    private static final String[] HAIRS = {"2b1d16", "6b3e26", "d9a441", "a33b2a", "9e9e9e", "1f2a44"};
    private static final String[] SHIRTS = {"4a7fc1", "7bb661", "e3a33b", "8e5aa8", "d06a8f", "3f9c97", "c0504d"};
    private static final String[] PANTS = {"3b4a6b", "5a4632", "2f2f3a", "6b6b7a"};
    private static final String[] HATS = {"3a6ea5", "b23a3a", "e0c060", "8b4a2b"};
    private static final String OUTLINE = "2b1d16";

    private final Array<Texture> textures = new Array<>();

    public final TextureRegion pixel, floor, wallUpper, wallLower, wallTop, door;
    public final TextureRegion shelf, counter, crate, box, bubble, shadow;
    public final TextureRegion rug, plant, flowers, calendar, clock;
    /** The cold room: tiled floor and walls, fridges, crates of chilled goods, the steel door and the strip curtain. */
    public final TextureRegion coldFloor, coldWallUpper, coldWallLower, fridge, coldCrate, coldDoor, strips;
    public final TextureRegion[] icons = new TextureRegion[Product.values().length];
    public final TextureRegion[][] cashier, helper;
    public final Array<TextureRegion[][]> customers = new Array<>();
    /** Glowing floor square, from dim (0) to bright (last). Cycle through the frames to make it pulse. */
    public final TextureRegion[] hireSpot = new TextureRegion[4];

    public Art() {
        pixel = region(1, 1, p -> {
            p.setColor(Color.WHITE);
            p.fill();
        });
        floor = region(16, 16, Art::paintFloor);
        wallUpper = region(16, 16, p -> {
            paintWallpaper(p);
            rect(p, "9c6a42", 0, 0, 16, 2);
            rect(p, "7a4c2e", 0, 2, 16, 1);
        });
        wallLower = region(16, 16, p -> {
            paintWallpaper(p);
            rect(p, "b07a48", 0, 11, 16, 5);
            rect(p, "7a4c2e", 0, 11, 16, 1);
            rect(p, "5c3820", 0, 15, 16, 1);
        });
        wallTop = region(16, 16, p -> {
            rect(p, "7d5031", 0, 0, 16, 16);
            rect(p, "8f5e3a", 0, 0, 16, 1);
        });
        door = region(32, 16, p -> {
            rect(p, "8b5a36", 0, 0, 32, 16);
            rect(p, "4e8578", 2, 0, 28, 16);
            rect(p, "355f57", 4, 3, 24, 10);
            for (int y = 5; y < 12; y += 3) rect(p, "2b4e47", 5, y, 22, 1);
        });
        shelf = region(48, 16, p -> {
            rect(p, "4a2c1a", 0, 0, 48, 16);
            rect(p, "b07a48", 1, 1, 46, 14);
            rect(p, "7a4e2c", 3, 3, 42, 7);
            rect(p, "8b5a32", 1, 11, 46, 4);
            rect(p, "a86d3c", 1, 11, 46, 1);
        });
        counter = region(80, 16, p -> {
            rect(p, "4a2c1a", 0, 0, 80, 16);
            rect(p, "d8a066", 1, 1, 78, 9);
            rect(p, "e8b77d", 1, 1, 78, 1);
            rect(p, "9a6236", 1, 10, 78, 5);
            for (int x = 10; x < 80; x += 10) rect(p, "7f4f2a", x, 11, 1, 4);
            rect(p, "3a4148", 26, 2, 14, 7);   // cash register
            rect(p, "5d6b73", 27, 3, 12, 5);
            rect(p, "9fe0c9", 28, 3, 6, 2);
            rect(p, "c9c9c9", 35, 6, 3, 1);
            rect(p, "f4f0e8", 60, 3, 8, 5);    // paper bags
            rect(p, "c9b48f", 60, 3, 8, 1);
        });
        crate = region(16, 16, p -> {
            rect(p, "6b4a2a", 0, 0, 16, 16);
            rect(p, "c9a26b", 1, 1, 14, 14);
            rect(p, "b08850", 1, 5, 14, 1);
            rect(p, "e6cf9a", 7, 1, 2, 4);
        });
        box = region(12, 9, p -> {
            rect(p, "6b4a2a", 0, 0, 12, 9);
            rect(p, "c9a26b", 1, 1, 10, 7);
            rect(p, "b08850", 1, 3, 10, 1);
        });
        bubble = region(13, 13, p -> {
            rect(p, "3a2a20", 1, 0, 11, 12);
            rect(p, "3a2a20", 0, 1, 13, 10);
            rect(p, "fff8e8", 1, 1, 11, 10);
            rect(p, "3a2a20", 5, 12, 3, 1);
            rect(p, "fff8e8", 6, 11, 1, 1);
        });
        shadow = region(12, 5, p -> {
            p.setColor(0, 0, 0, 0.28f);
            for (int y = 0; y < 5; y++) {
                for (int x = 0; x < 12; x++) {
                    float dx = (x - 5.5f) / 6f, dy = (y - 2f) / 2.5f;
                    if (dx * dx + dy * dy <= 1) p.drawPixel(x, y);
                }
            }
        });
        rug = region(48, 32, p -> {
            rect(p, "2d5c55", 0, 0, 48, 32);
            rect(p, "3f7c70", 2, 2, 44, 28);
            p.setColor(c("56988a"));
            p.drawRectangle(4, 4, 40, 24);
            rect(p, "56988a", 20, 13, 8, 6);
        });
        plant = region(16, 16, p -> {
            circle(p, "3b7d3a", 8, 6, 5);
            circle(p, "4f9a4a", 5, 5, 3);
            circle(p, "4f9a4a", 11, 5, 3);
            circle(p, "62b05a", 8, 3, 2);
            rect(p, "c8784a", 3, 10, 10, 2);
            rect(p, "b5643c", 4, 12, 8, 4);
            rect(p, "8f4a2c", 4, 15, 8, 1);
        });
        flowers = region(16, 16, p -> {
            rect(p, "3e8a3e", 3, 5, 1, 6);
            rect(p, "3e8a3e", 8, 4, 1, 7);
            rect(p, "3e8a3e", 12, 5, 1, 6);
            circle(p, "e05050", 3, 4, 2);
            circle(p, "f4f0e8", 8, 3, 2);
            circle(p, "f2b134", 12, 4, 2);
            rect(p, "f5d76e", 3, 4, 1, 1);
            rect(p, "f5d76e", 8, 3, 1, 1);
            rect(p, "c0502e", 12, 4, 1, 1);
            rect(p, "a8703f", 1, 10, 14, 6);
            rect(p, "7a4c2e", 1, 10, 14, 1);
            rect(p, "5c3820", 1, 15, 14, 1);
        });
        calendar = region(12, 14, p -> {
            rect(p, "5c3820", 0, 0, 12, 14);
            rect(p, "fbf6ea", 1, 1, 10, 12);
            rect(p, "c94a3a", 1, 1, 10, 3);
            for (int row = 0; row < 4; row++)
                for (int col = 0; col < 4; col++) rect(p, "9a8a7a", 2 + col * 2, 5 + row * 2, 1, 1);
            p.setColor(c("d03030"));
            p.drawLine(5, 7, 8, 10);
            p.drawLine(8, 7, 5, 10);
        });
        clock = region(12, 12, p -> {
            circle(p, "5c3820", 6, 6, 5);
            circle(p, "f6eedb", 6, 6, 4);
            p.setColor(c(OUTLINE));
            p.drawLine(6, 6, 6, 3);
            p.drawLine(6, 6, 8, 7);
        });
        coldFloor = region(16, 16, p -> {
            rect(p, "cfe0e6", 0, 0, 16, 16);
            rect(p, "bcd2da", 0, 0, 8, 8);
            rect(p, "bcd2da", 8, 8, 8, 8);
            rect(p, "a3bcc6", 0, 15, 16, 1);
            rect(p, "a3bcc6", 15, 0, 1, 16);
        });
        coldWallUpper = region(16, 16, p -> {
            paintWallTiles(p);
            rect(p, "8fa6b0", 0, 0, 16, 2);
            rect(p, "6f8790", 0, 2, 16, 1);
        });
        coldWallLower = region(16, 16, p -> {
            paintWallTiles(p);
            rect(p, "a9c2cc", 0, 11, 16, 5);
            rect(p, "7d96a0", 0, 11, 16, 1);
            rect(p, "5e7680", 0, 15, 16, 1);
        });
        fridge = region(48, 16, p -> {
            rect(p, "3d4b55", 0, 0, 48, 16);
            rect(p, "e3ecef", 1, 1, 46, 14);     // white body
            rect(p, "8fcbe0", 2, 2, 44, 9);      // glass doors with cold light inside
            rect(p, "c4ecf8", 2, 2, 44, 1);
            rect(p, "6fa9bf", 16, 2, 1, 9);      // door frames
            rect(p, "6fa9bf", 32, 2, 1, 9);
            rect(p, "c3cfd4", 1, 12, 46, 3);     // base
            rect(p, "9aa9b0", 1, 12, 46, 1);
        });
        coldCrate = region(16, 16, p -> {
            rect(p, "3d4b55", 0, 0, 16, 16);
            rect(p, "a9cfdc", 1, 1, 14, 14);
            rect(p, "86b3c3", 1, 5, 14, 1);
            rect(p, "e6f6fb", 7, 1, 2, 4);
        });
        coldDoor = region(16, 16, p -> {
            rect(p, "3d4b55", 0, 0, 16, 16);
            rect(p, "a7b4ba", 2, 0, 12, 16);     // steel door seen from above, in the side wall
            rect(p, "c5d0d4", 3, 0, 2, 16);
            rect(p, "6f7d84", 10, 6, 2, 4);      // handle
        });
        strips = region(16, 16, p -> {
            p.setColor(0.8f, 0.93f, 1f, 0.45f);  // see-through plastic strips of a cold room door
            for (int x = 0; x < 16; x += 3) p.fillRectangle(x, 0, 2, 16);
        });
        for (Product product : Product.values()) {
            icons[product.ordinal()] = region(9, 9, p -> {
                paintIcon(p, product);
                outline(p, c("3a2a20"));
            });
        }
        for (int i = 0; i < hireSpot.length; i++) {
            float glow = 0.35f + 0.65f * i / (hireSpot.length - 1);
            hireSpot[i] = region(16, 16, p -> paintHireSpot(p, glow));
        }
        cashier = character(CASHIER);
        helper = character(HELPER);
        for (int i = 0; i < 10; i++) customers.add(character(randomLook()));
    }

    // ---------------------------------------------------------------- tiles and items

    private static void paintFloor(Pixmap p) {
        // Each tile is a diamond in the middle and quarter-diamonds in the corners,
        // so neighbouring tiles join into the checkered diamond pattern of a shop floor.
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                float d = Math.abs(x - 7.5f) + Math.abs(y - 7.5f);
                p.setColor(c(d <= 6 ? "86c0ae" : d < 8 ? "5f9a8a" : "74ae9d"));
                p.drawPixel(x, y);
            }
        }
    }

    /** A glowing golden square, empty in the middle for an upgrade icon; {@code glow} from 0 to 1 sets how bright it is. */
    private static void paintHireSpot(Pixmap p, float glow) {
        Color gold = c("f5d76e");
        p.setColor(gold.r, gold.g, gold.b, 0.15f * glow);
        p.fillRectangle(1, 1, 14, 14);
        p.setColor(gold.r, gold.g, gold.b, 0.5f * glow);
        p.drawRectangle(1, 1, 14, 14);
        p.setColor(gold.r, gold.g, gold.b, 0.95f * glow);
        p.drawRectangle(0, 0, 16, 16);
        p.setColor(1f, 1f, 0.85f, glow);
        p.drawPixel(0, 0);
        p.drawPixel(15, 0);
        p.drawPixel(0, 15);
        p.drawPixel(15, 15);
    }

    private static void paintWallpaper(Pixmap p) {
        for (int x = 0; x < 16; x++) rect(p, x % 4 == 1 ? "e2cfa6" : "f3e7cc", x, 0, 1, 16);
    }

    private static void paintWallTiles(Pixmap p) {
        rect(p, "eef5f7", 0, 0, 16, 16);
        for (int y = 3; y < 16; y += 4) rect(p, "cbdbe1", 0, y, 16, 1);
        for (int y = 0; y < 16; y += 4) rect(p, "cbdbe1", y % 8 == 0 ? 7 : 15, y, 1, 3);
    }

    private static void paintIcon(Pixmap p, Product product) {
        switch (product) {
            case CARROT:
                p.setColor(c("f08a24"));
                p.fillTriangle(1, 7, 3, 2, 6, 5);
                rect(p, "4caf50", 5, 1, 2, 1);
                rect(p, "4caf50", 6, 2, 1, 1);
                break;
            case TOMATO:
                circle(p, "e04a3a", 4, 4, 3);
                rect(p, "ff9a8a", 3, 3, 1, 1);
                rect(p, "3e9b45", 3, 1, 3, 1);
                break;
            case CABBAGE:
                circle(p, "7cc35a", 4, 4, 3);
                circle(p, "a9de86", 4, 4, 1);
                rect(p, "5aa040", 2, 4, 1, 1);
                rect(p, "5aa040", 6, 4, 1, 1);
                break;
            case PUMPKIN:
                rect(p, "e8892b", 1, 3, 7, 4);
                rect(p, "e8892b", 2, 2, 5, 6);
                rect(p, "c66a1a", 3, 3, 1, 4);
                rect(p, "c66a1a", 5, 3, 1, 4);
                rect(p, "6b4a2a", 4, 1, 1, 2);
                break;
            case APPLE:
                circle(p, "d93a3a", 4, 4, 3);
                rect(p, "f08080", 3, 3, 1, 1);
                rect(p, "6b4a2a", 4, 1, 1, 1);
                rect(p, "4caf50", 5, 1, 1, 1);
                break;
            case MILK:
                rect(p, "f7f7f2", 2, 3, 5, 5);   // carton
                p.setColor(c("f7f7f2"));
                p.fillTriangle(2, 3, 6, 3, 4, 1);
                rect(p, "4a90d9", 2, 5, 5, 2);   // blue label
                break;
            case CHEESE:
                p.setColor(c("f2c94c"));
                p.fillTriangle(1, 7, 7, 7, 7, 2);
                rect(p, "f2c94c", 1, 6, 7, 2);
                rect(p, "c99a2e", 5, 5, 1, 1);   // holes
                rect(p, "c99a2e", 3, 6, 1, 1);
                break;
            case ICE_CREAM:
                p.setColor(c("d9a066"));
                p.fillTriangle(2, 4, 6, 4, 4, 7);  // cone
                circle(p, "f7a8c4", 4, 3, 2);      // scoop
                rect(p, "ffffff", 3, 2, 1, 1);
                break;
        }
    }

    // ---------------------------------------------------------------- characters

    private static Look randomLook() {
        String hat = MathUtils.randomBoolean(0.3f) ? random(HATS) : null;
        return new Look(random(SKINS), random(HAIRS), random(SHIRTS), random(PANTS), hat,
            MathUtils.randomBoolean(), false);
    }

    /** A sheet of 4 directions (rows: down, up, left, right) by 3 frames (stand, step, other step). */
    private TextureRegion[][] character(Look look) {
        Texture texture = texture(CHAR_W * 3, CHAR_H * 4, p -> {
            for (int dir = 0; dir < 4; dir++)
                for (int frame = 0; frame < 3; frame++)
                    paintCharacter(p, frame * CHAR_W, dir * CHAR_H, dir, frame, look);
            outline(p, c(OUTLINE));
        });
        return TextureRegion.split(texture, CHAR_W, CHAR_H);
    }

    /**
     * Paints one frame. Shapes are given for a character facing left; the right-facing row is mirrored.
     * Everything is shifted one pixel down so the outline pass has room on every side.
     */
    private static void paintCharacter(Pixmap p, int ox, int oy, int dir, int frame, Look look) {
        boolean side = dir == Walker.LEFT || dir == Walker.RIGHT;
        boolean mirror = dir == Walker.RIGHT;
        Color shirtShade = look.shirt.cpy().mul(0.8f, 0.8f, 0.8f, 1f);
        Color shoes = c("3a2a20"), eyes = c(OUTLINE);

        // Legs
        if (!side) {
            int left = frame == 1 ? 1 : 0, right = frame == 2 ? 1 : 0;
            part(p, ox, oy, mirror, 3, 14, 2, 3 - left, look.pants);
            part(p, ox, oy, mirror, 3, 17 - left, 2, 1, shoes);
            part(p, ox, oy, mirror, 7, 14, 2, 3 - right, look.pants);
            part(p, ox, oy, mirror, 7, 17 - right, 2, 1, shoes);
        } else if (frame == 0) {
            part(p, ox, oy, mirror, 4, 14, 4, 3, look.pants);
            part(p, ox, oy, mirror, 3, 17, 4, 1, shoes);
        } else {
            int back = frame == 1 ? 3 : 4, front = frame == 1 ? 7 : 6;
            part(p, ox, oy, mirror, back, 14, 2, 3, look.pants);
            part(p, ox, oy, mirror, back - 1, 17, 3, 1, shoes);
            part(p, ox, oy, mirror, front, 14, 2, 3, look.pants);
            part(p, ox, oy, mirror, front - 1, 17, 3, 1, shoes);
        }

        // Body and arms
        part(p, ox, oy, mirror, 2, 9, 8, 5, look.shirt);
        part(p, ox, oy, mirror, 2, 13, 8, 1, look.pants);
        if (!side) {
            part(p, ox, oy, mirror, 1, 9, 1, 4, shirtShade);
            part(p, ox, oy, mirror, 10, 9, 1, 4, shirtShade);
            part(p, ox, oy, mirror, 1, 13, 1, 1, look.skin);
            part(p, ox, oy, mirror, 10, 13, 1, 1, look.skin);
        }
        if (look.apron && dir == Walker.DOWN) {
            part(p, ox, oy, mirror, 3, 10, 6, 5, c("3f8f6b"));   // green shop apron
            part(p, ox, oy, mirror, 4, 9, 4, 1, c("3f8f6b"));
            part(p, ox, oy, mirror, 7, 11, 1, 1, c("f5d76e"));   // name badge
        } else if (look.apron && side) {
            part(p, ox, oy, mirror, 2, 10, 2, 5, c("3f8f6b"));
        }
        if (side) {
            int swing = frame == 1 ? -1 : frame == 2 ? 1 : 0;
            part(p, ox, oy, mirror, 5 + swing, 10, 2, 3, shirtShade);
            part(p, ox, oy, mirror, 5 + swing, 13, 2, 1, look.skin);
        }

        // Head
        if (dir == Walker.DOWN) {
            part(p, ox, oy, mirror, 2, 2, 8, 7, look.skin);
            part(p, ox, oy, mirror, 2, 1, 8, 3, look.hair);
            part(p, ox, oy, mirror, 2, 4, 1, 2, look.hair);
            part(p, ox, oy, mirror, 9, 4, 1, 2, look.hair);
            if (look.longHair) {
                part(p, ox, oy, mirror, 1, 3, 1, 7, look.hair);
                part(p, ox, oy, mirror, 10, 3, 1, 7, look.hair);
            }
            part(p, ox, oy, mirror, 4, 6, 1, 2, eyes);
            part(p, ox, oy, mirror, 7, 6, 1, 2, eyes);
        } else if (dir == Walker.UP) {
            part(p, ox, oy, mirror, 2, 1, 8, 8, look.hair);
            if (look.longHair) part(p, ox, oy, mirror, 2, 9, 8, 2, look.hair);
            if (look.apron) part(p, ox, oy, mirror, 3, 11, 6, 1, c("3f8f6b"));   // apron strings
        } else {
            part(p, ox, oy, mirror, 2, 2, 8, 7, look.skin);
            part(p, ox, oy, mirror, 2, 1, 8, 3, look.hair);
            part(p, ox, oy, mirror, 6, 3, 4, 5, look.hair);
            if (look.longHair) part(p, ox, oy, mirror, 7, 3, 3, 8, look.hair);
            part(p, ox, oy, mirror, 3, 6, 1, 2, eyes);
        }
        if (look.hat != null) {
            part(p, ox, oy, mirror, 1, 3, 10, 1, look.hat.cpy().mul(0.75f, 0.75f, 0.75f, 1f));
            part(p, ox, oy, mirror, 2, 0, 8, 3, look.hat);
        }
    }

    private static void part(Pixmap p, int ox, int oy, boolean mirror, int x, int y, int w, int h, Color color) {
        if (w <= 0 || h <= 0) return;
        p.setColor(color);
        p.fillRectangle(mirror ? ox + CHAR_W - x - w : ox + x, oy + y + 1, w, h);
    }

    /** Draws a dark outline around everything opaque, which makes small sprites read clearly. */
    private static void outline(Pixmap p, Color color) {
        int w = p.getWidth(), h = p.getHeight();
        boolean[] edge = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                edge[y * w + x] = !opaque(p, x, y) && (opaque(p, x - 1, y) || opaque(p, x + 1, y)
                    || opaque(p, x, y - 1) || opaque(p, x, y + 1));
            }
        }
        p.setColor(color);
        for (int i = 0; i < edge.length; i++) if (edge[i]) p.drawPixel(i % w, i / w);
    }

    private static boolean opaque(Pixmap p, int x, int y) {
        return x >= 0 && y >= 0 && x < p.getWidth() && y < p.getHeight() && (p.getPixel(x, y) & 0xff) != 0;
    }

    // ---------------------------------------------------------------- helpers

    private Texture texture(int w, int h, Painter painter) {
        Pixmap p = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        p.setBlending(Pixmap.Blending.None);
        p.setColor(0, 0, 0, 0);
        p.fill();
        painter.paint(p);
        Texture texture = new Texture(p);
        p.dispose();
        textures.add(texture);
        return texture;
    }

    private TextureRegion region(int w, int h, Painter painter) {
        return new TextureRegion(texture(w, h, painter));
    }

    private static void rect(Pixmap p, String hex, int x, int y, int w, int h) {
        p.setColor(c(hex));
        p.fillRectangle(x, y, w, h);
    }

    private static void circle(Pixmap p, String hex, int x, int y, int r) {
        p.setColor(c(hex));
        p.fillCircle(x, y, r);
    }

    private static String random(String[] options) {
        return options[MathUtils.random(options.length - 1)];
    }

    private static Color c(String hex) {
        return Color.valueOf(hex);
    }

    @Override
    public void dispose() {
        for (Texture texture : textures) texture.dispose();
    }
}
