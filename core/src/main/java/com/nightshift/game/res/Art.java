package com.nightshift.game.res;

import com.nightshift.game.people.Walker;
import com.nightshift.game.world.Product;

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
    /** Special guests: a grandpa in a cardigan and hat, a taxi driver in a yellow jacket and cap, a nurse in scrubs. */
    private static final Look GRANDPA = new Look("f1c9a5", "e8e8e8", "8b5a3c", "5a4632", "6b4a2a", false, false);
    private static final Look TAXI_DRIVER = new Look("e0ac69", "2b1d16", "f2c94c", "2f2f3a", "2f2f3a", true, false);
    private static final Look NURSE = new Look("8d5524", "1f2a44", "5fb3a8", "5fb3a8", null, true, false);
    /*
     * Passers-by of the story: each comes in only once, on their own night. A doctor in a white coat, a cab driver
     * in a checkered cap, a student, a courier in green, a fisherman in olive, a firefighter with a red helmet,
     * a granny in a headscarf, a musician in black, a young dad, a street sweeper in an orange vest.
     */
    private static final Look DOCTOR = new Look("ffdbac", "8a8a8a", "f2f2ee", "3b4a6b", null, false, false);
    private static final Look CABBIE = new Look("e0ac69", "2b1d16", "6b6b7a", "2f2f3a", "e0c060", false, false);
    private static final Look STUDENT = new Look("f1c9a5", "a33b2a", "8e5aa8", "3b4a6b", null, true, false);
    private static final Look COURIER = new Look("c68642", "1f2a44", "3fae5a", "2f2f3a", "3fae5a", false, false);
    private static final Look FISHERMAN = new Look("e0ac69", "9e9e9e", "6b7a3a", "5a4632", "4a5a3a", false, false);
    private static final Look FIREFIGHTER = new Look("ffdbac", "6b3e26", "2a3a6a", "2a3a6a", "c0392b", false, false);
    private static final Look GRANNY = new Look("f1c9a5", "e8e8e8", "c06a8f", "5a4632", "8e5aa8", true, false);
    private static final Look MUSICIAN = new Look("8d5524", "1e1e24", "26262c", "3b4a6b", null, true, false);
    private static final Look DAD = new Look("ffdbac", "d9a441", "4a7fc1", "6b6b7a", null, false, false);
    private static final Look SWEEPER = new Look("e0ac69", "5a4632", "f08a24", "3b4a6b", "3a6ea5", false, false);
    /*
     * Story characters. Artyom: a work jacket, unshaven, dark hair. Orlov: a grey coat. Belova: a dark-blue jacket.
     * Alice: a green parka, light hair. Gavrilov: an expensive black coat, grey hair.
     */
    private static final Look ARTEM = new Look("f1c9a5", "3a2a1e", "4a5a3a", "2f2f3a", null, false, false);
    private static final Look ORLOV = new Look("e0ac69", "6b6b6b", "7a7a80", "3b3b44", null, false, false);
    private static final Look BELOVA = new Look("ffdbac", "2b1d16", "2a3a5a", "2a3a5a", null, true, false);
    private static final Look ALICE = new Look("f1c9a5", "d9a441", "5a7a4a", "3b4a6b", null, true, false);
    private static final Look GAVRILOV = new Look("e0ac69", "b0b0b0", "1e1e24", "1e1e24", null, false, false);
    /** Viktor Palych, the owner of the shop: grey hair, a brown knitted cardigan. */
    private static final Look OWNER = new Look("e0ac69", "9e9e9e", "8b5a3c", "3b3b44", null, false, false);
    private static final String[] SKINS = {"f1c9a5", "e0ac69", "c68642", "8d5524", "ffdbac"};
    private static final String[] HAIRS = {"2b1d16", "6b3e26", "d9a441", "a33b2a", "9e9e9e", "1f2a44"};
    private static final String[] SHIRTS = {"4a7fc1", "7bb661", "e3a33b", "8e5aa8", "d06a8f", "3f9c97", "c0504d"};
    private static final String[] PANTS = {"3b4a6b", "5a4632", "2f2f3a", "6b6b7a"};
    private static final String[] HATS = {"3a6ea5", "b23a3a", "e0c060", "8b4a2b"};
    private static final String OUTLINE = "2b1d16";

    private final Array<Texture> textures = new Array<>();

    public final TextureRegion pixel, floor, wallUpper, wallLower, wallTop, door;
    public final TextureRegion shelf, counter, box, bubble, shadow;
    /** A sign on a post to the left of a row of shelves: the product's picture shows what lies there. */
    public final TextureRegion shelfSign;
    public final TextureRegion rug, plant, flowers, calendar, clock;
    /** The cold room: tiled floor and walls, fridges, the steel door and the strip curtain. */
    public final TextureRegion coldFloor, coldWallUpper, coldWallLower, fridge, coldDoor, strips;
    /** The warehouse: concrete floor, brick walls, racks, the gate, the truck, the street and the doorways in between. */
    public final TextureRegion warehouseFloor, warehouseWallUpper, warehouseWallLower, rack, coldRack;
    public final TextureRegion gateClosed, gateOpen, truck, asphalt, backDoor, doorway;
    /** Marks that a glowing square is an upgrade: a "+" badge in its corner and a sign on the wall above. */
    public final TextureRegion plus, upgradeSign;
    /** Marks that a glowing square is a delivery order: a little truck in its corner and a sign post next to the row. */
    public final TextureRegion truckBadge, deliverySign;
    /** The coffee machine in the back room that keeps the cashier awake. */
    public final TextureRegion coffeeMachine;
    /** The mop in its bucket, the empty bucket (the mop is in the cashier's hands), the mop being carried. */
    public final TextureRegion mopStand, bucket, mopHeld;
    /** The phone on a little table in the warehouse: the cashier calls the owner from it. */
    public final TextureRegion phone, locker;
    /** A mess on the floor, the icon on the helper's upgrade square, the shop window frame, a round button. */
    public final TextureRegion puddle, helperIcon, windowFrame, disc;
    /** Special guests, each a sheet like the customers (4 directions by 3 frames). */
    public final TextureRegion[][] grandpa, taxiDriver, nurse, cat;
    /** Passers-by of the story, one per night. */
    public final TextureRegion[][] doctor, cabbie, student, courier, fisherman, firefighter, granny, musician, dad, sweeper;
    /** The people of the story mode. */
    public final TextureRegion[][] artem, orlov, belova, alice, gavrilov, owner;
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
        box = region(12, 9, p -> {
            rect(p, "6b4a2a", 0, 0, 12, 9);
            rect(p, "c9a26b", 1, 1, 10, 7);
            rect(p, "b08850", 1, 3, 10, 1);
        });
        shelfSign = region(13, 16, p -> {
            rect(p, "6b4a2a", 6, 13, 2, 3);      // столбик
            rect(p, "4a2c1a", 0, 0, 13, 13);     // тёмная рамка
            rect(p, "4a90d9", 1, 1, 11, 11);     // синяя доска, как у вывески доставки
            rect(p, "f4f0e8", 2, 2, 9, 9);       // белая карточка ровно под картинку товара 9x9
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
        warehouseFloor = region(16, 16, p -> {
            rect(p, "b8b2a6", 0, 0, 16, 16);     // concrete slab
            rect(p, "a39d91", 0, 15, 16, 1);     // seams between slabs
            rect(p, "a39d91", 15, 0, 1, 16);
            rect(p, "c6c0b4", 3, 4, 1, 1);
            rect(p, "c6c0b4", 10, 9, 1, 1);
            rect(p, "aaa498", 12, 3, 1, 1);
            rect(p, "aaa498", 5, 11, 1, 1);
        });
        warehouseWallUpper = region(16, 16, p -> {
            paintBricks(p);
            rect(p, "6b6f75", 0, 0, 16, 2);
            rect(p, "4f5358", 0, 2, 16, 1);
        });
        warehouseWallLower = region(16, 16, p -> {
            paintBricks(p);
            rect(p, "7d8288", 0, 11, 16, 5);
            rect(p, "5a5f66", 0, 11, 16, 1);
            rect(p, "45494e", 0, 15, 16, 1);
        });
        rack = region(48, 16, p -> paintRack(p, "9aa3ab", "7d868e"));
        coldRack = region(48, 16, p -> paintRack(p, "a9cfdc", "86b3c3"));
        gateClosed = region(16, 48, p -> {
            rect(p, "3d4b55", 0, 0, 16, 48);
            rect(p, "8a959b", 2, 0, 12, 48);                      // roller shutter, seen from above
            for (int y = 2; y < 48; y += 4) rect(p, "6f7d84", 2, y, 12, 1);
            for (int y = 0; y < 48; y += 6) rect(p, "f2c94c", 0, y, 2, 3);   // yellow-black edge
        });
        gateOpen = region(16, 48, p -> {
            rect(p, "3d4b55", 0, 0, 16, 48);
            rect(p, "8b6b4a", 2, 0, 14, 48);                      // the wooden floor of the truck
            for (int y = 5; y < 48; y += 6) rect(p, "74583a", 2, y, 14, 1);
        });
        truck = region(48, 48, p -> {
            rect(p, "222222", 8, 0, 8, 2);                        // wheels sticking out
            rect(p, "222222", 34, 0, 8, 2);
            rect(p, "222222", 8, 46, 8, 2);
            rect(p, "222222", 34, 46, 8, 2);
            rect(p, "2b2f33", 0, 1, 48, 46);
            rect(p, "eceae4", 1, 2, 47, 44);                      // the roof of the cargo box
            for (int x = 6; x < 48; x += 7) rect(p, "d2d0c8", x, 3, 1, 42);
            rect(p, "e5533d", 1, 21, 47, 4);                      // red stripe
            rect(p, "c94a3a", 1, 25, 47, 1);
            rect(p, "8a8f96", 1, 2, 3, 44);                       // open back doors
        });
        asphalt = region(16, 16, p -> {
            rect(p, "4a4d52", 0, 0, 16, 16);
            rect(p, "55585e", 3, 2, 1, 1);
            rect(p, "55585e", 11, 7, 1, 1);
            rect(p, "55585e", 6, 13, 1, 1);
            rect(p, "3f4247", 13, 12, 1, 1);
            rect(p, "3f4247", 2, 9, 1, 1);
        });
        backDoor = region(32, 32, p -> {
            rect(p, "5c3820", 0, 0, 32, 32);                      // door frame in the top wall, two tiles tall
            rect(p, "9c6a42", 0, 0, 32, 2);
            rect(p, "2e2620", 3, 4, 26, 28);                      // dark doorway
            rect(p, "6e6a62", 3, 24, 26, 8);                      // warehouse concrete seen through it
            rect(p, "8a857b", 3, 24, 26, 1);
            rect(p, "f5d76e", 12, 7, 8, 6);                       // sign with a box on it
            rect(p, "6b4a2a", 14, 9, 4, 3);
        });
        plus = region(7, 7, p -> {
            rect(p, "2f6b3a", 1, 0, 5, 7);                        // dark green badge with rounded corners
            rect(p, "2f6b3a", 0, 1, 7, 5);
            rect(p, "5cc26a", 1, 1, 5, 5);
            rect(p, "ffffff", 3, 2, 1, 3);                        // white plus
            rect(p, "ffffff", 2, 3, 3, 1);
        });
        upgradeSign = region(26, 14, p -> {
            rect(p, "4a2c1a", 0, 0, 26, 14);                      // wooden board on the wall
            rect(p, "3f8f6b", 1, 1, 24, 12);                      // green, like the shop apron
            rect(p, "ffffff", 5, 3, 2, 8);                        // big "+"
            rect(p, "ffffff", 2, 6, 8, 2);
            rect(p, "b07a48", 12, 3, 11, 8);                      // a little shelf: what you get here
            rect(p, "7a4e2c", 13, 4, 9, 3);
            rect(p, "e04a3a", 14, 5, 2, 2);
            rect(p, "f08a24", 17, 5, 2, 2);
            rect(p, "7cc35a", 20, 5, 1, 2);
        });
        coffeeMachine = region(16, 32, p -> {
            // a big coffee machine against the right wall, two tiles tall; its front faces left, into the room
            rect(p, "1e2124", 2, 0, 14, 32);                      // outline
            rect(p, "4a4f55", 3, 1, 13, 30);                      // steel body
            rect(p, "5d646b", 3, 1, 2, 30);                       // front edge catching the light
            rect(p, "c94a3a", 3, 1, 13, 5);                       // red top
            rect(p, "6b3e26", 6, 2, 8, 3);                        // bean hopper
            rect(p, "8a5a3a", 7, 2, 2, 1);
            rect(p, "9fe0c9", 5, 8, 4, 3);                        // green screen
            rect(p, "f2c94c", 5, 12, 2, 2);                       // buttons
            rect(p, "e5533d", 8, 12, 2, 2);
            rect(p, "2b2f33", 4, 16, 9, 9);                       // dark nook with the spout
            rect(p, "1e2124", 6, 16, 5, 2);
            rect(p, "f4f0e8", 6, 20, 5, 5);                       // white cup
            rect(p, "6b3e26", 7, 20, 3, 1);                       // coffee in it
            rect(p, "f4f0e8", 4, 21, 2, 2);                       // handle
            rect(p, "c3cfd4", 4, 25, 9, 1);                       // drip tray
            rect(p, "2b2f33", 3, 28, 13, 3);                      // base
        });
        // швабра в ведре: картинка выше клетки, верх палки заходит на стену, будто она к ней прислонена
        mopStand = region(16, 24, p -> {
            rect(p, "3a2a20", 9, 0, 3, 16);                       // палка с тёмным контуром
            rect(p, "c9a26b", 10, 0, 1, 16);
            paintBucket(p);                                       // ведро закрывает низ палки
            rect(p, "e8e2d0", 7, 12, 7, 3);                       // тряпка торчит из ведра
            rect(p, "cfc8b4", 8, 14, 5, 1);
        });
        bucket = region(16, 24, Art::paintBucket);
        mopHeld = region(7, 20, p -> {
            rect(p, "3a2a20", 2, 0, 3, 15);                       // палка
            rect(p, "c9a26b", 3, 0, 1, 15);
            rect(p, "3a2a20", 0, 14, 7, 6);                       // тряпка внизу
            rect(p, "e8e2d0", 1, 15, 5, 4);
            rect(p, "cfc8b4", 1, 18, 5, 1);
        });
        phone = region(16, 16, p -> {
            rect(p, "4a2c1a", 1, 4, 14, 12);                      // столик
            rect(p, "b07a48", 2, 5, 12, 6);
            rect(p, "8b5a32", 2, 11, 12, 4);
            rect(p, "1e2124", 3, 1, 10, 8);                       // чёрный телефон
            rect(p, "c94a3a", 4, 2, 8, 6);                        // красный корпус
            rect(p, "1e2124", 3, 0, 10, 2);                       // трубка сверху
            rect(p, "f4f0e8", 6, 4, 4, 3);                        // диск с цифрами
            rect(p, "1e2124", 7, 5, 2, 1);
        });
        truckBadge = region(9, 7, p -> paintTruckIcon(p, 0, 0));
        locker = region(16, 16, p -> {
            // шкафчик кассира у кассы: серо-синий металл, щели вентиляции, ручка и бумажка с именем
            rect(p, "2e3540", 2, 0, 12, 16);
            rect(p, "6c7a8c", 3, 1, 10, 14);
            rect(p, "8592a3", 3, 1, 10, 1);                       // блик по верхнему краю
            for (int y = 3; y <= 7; y += 2) rect(p, "3e4652", 5, y, 6, 1);   // вентиляция
            rect(p, "f4f0e8", 5, 9, 4, 2);                        // бумажка с именем
            rect(p, "d9b44a", 11, 9, 1, 3);                       // ручка
            rect(p, "2e3540", 2, 15, 12, 1);
        });
        deliverySign = region(16, 16, p -> {
            rect(p, "6b4a2a", 7, 10, 2, 6);                       // post
            rect(p, "4a2c1a", 0, 0, 16, 11);                      // board
            rect(p, "4a90d9", 1, 1, 14, 9);                       // blue, like a delivery company
            paintTruckIcon(p, 3, 2);
        });
        doorway = region(32, 16, p -> {
            rect(p, "3a2a20", 0, 0, 32, 16);                      // doorway in the bottom wall
            rect(p, "74ae9d", 2, 0, 28, 16);                      // the sales floor seen through it
            rect(p, "5f9a8a", 2, 0, 28, 2);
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
        puddle = region(16, 16, p -> {
            // a flat puddle of spilled juice: a wide ellipse, a few drops around it, a bit of broken packaging
            p.setColor(c("c0453a"));
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    float dx = (x - 7.5f) / 7f, dy = (y - 9f) / 4f;
                    if (dx * dx + dy * dy <= 1) p.drawPixel(x, y);
                }
            }
            rect(p, "d9604f", 3, 8, 8, 2);                        // lighter middle
            rect(p, "f4b0a0", 4, 8, 3, 1);                        // shine
            rect(p, "c0453a", 1, 4, 2, 2);                        // drops
            rect(p, "c0453a", 13, 3, 1, 1);
            rect(p, "c0453a", 14, 14, 2, 1);
            rect(p, "f4f0e8", 10, 10, 3, 2);                      // a torn bit of the package
            rect(p, "c9b48f", 10, 11, 3, 1);
        });
        helperIcon = region(9, 9, p -> {
            rect(p, "c68642", 2, 1, 5, 5);                        // the helper's face
            rect(p, "2b1d16", 2, 0, 5, 2);                        // hair
            rect(p, "2b1d16", 3, 3, 1, 1);
            rect(p, "2b1d16", 5, 3, 1, 1);
            rect(p, "3f8f6b", 1, 6, 7, 3);                        // green shop apron
            outline(p, c("3a2a20"));
        });
        windowFrame = region(40, 26, p -> {
            // a wooden window frame with a cross; the glass is left transparent, the sky is drawn behind it
            rect(p, "7a4c2e", 0, 0, 40, 26);
            p.setColor(0, 0, 0, 0);
            p.fillRectangle(2, 2, 17, 21);
            p.fillRectangle(21, 2, 17, 21);
            rect(p, "9c6a42", 0, 0, 40, 2);
            rect(p, "5c3820", 0, 23, 40, 3);                      // window sill
            rect(p, "b07a48", 0, 23, 40, 1);
        });
        disc = region(64, 64, p -> {
            p.setColor(Color.WHITE);
            p.fillCircle(32, 32, 31);
        });
        cashier = character(CASHIER);
        helper = character(HELPER);
        grandpa = character(GRANDPA);
        taxiDriver = character(TAXI_DRIVER);
        nurse = character(NURSE);
        doctor = character(DOCTOR);
        cabbie = character(CABBIE);
        student = character(STUDENT);
        courier = character(COURIER);
        fisherman = character(FISHERMAN);
        firefighter = character(FIREFIGHTER);
        granny = character(GRANNY);
        musician = character(MUSICIAN);
        dad = character(DAD);
        sweeper = character(SWEEPER);
        cat = catSheet();
        artem = character(ARTEM);
        orlov = character(ORLOV);
        belova = character(BELOVA);
        alice = character(ALICE);
        gavrilov = character(GAVRILOV);
        owner = character(OWNER);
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

    /** Bricks in rows, every other row shifted by half a brick. */
    private static void paintBricks(Pixmap p) {
        rect(p, "d4c6ae", 0, 0, 16, 16);     // mortar
        for (int y = 0; y < 16; y += 4) {
            int shift = y % 8 == 0 ? 0 : 4;
            for (int x = shift - 8; x < 16; x += 8) rect(p, "a65f48", x + 1, y + 1, 7, 3);
        }
    }

    /** A tiny side view of a delivery truck, 9 by 7 pixels, with its top-left corner at (x, y). */
    private static void paintTruckIcon(Pixmap p, int x, int y) {
        rect(p, "2b2f33", x, y, 9, 6);                  // outline
        rect(p, "ffffff", x + 1, y + 1, 5, 4);          // cargo box
        rect(p, "e5533d", x + 6, y + 2, 2, 3);          // cab
        rect(p, "9fe0f0", x + 6, y + 2, 1, 1);          // window
        rect(p, "222222", x + 1, y + 5, 2, 2);          // wheels
        rect(p, "222222", x + 6, y + 5, 2, 2);
    }

    /** A metal rack seen from above: frame, shelf and three uprights. */
    private static void paintRack(Pixmap p, String metal, String shelf) {
        rect(p, "3a3f44", 0, 0, 48, 16);
        rect(p, metal, 1, 1, 46, 14);
        rect(p, shelf, 3, 3, 42, 9);
        rect(p, "5a6168", 1, 1, 2, 14);
        rect(p, "5a6168", 23, 1, 2, 14);
        rect(p, "5a6168", 45, 1, 2, 14);
        rect(p, "c8ced2", 1, 13, 46, 2);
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
                // зелёная антоновка: красное яблоко было не отличить от помидора.
                // Ямка сверху, коричневый хвостик и большой лист вбок — у помидора такого нет
                circle(p, "9ccc3a", 4, 4, 3);
                rect(p, "c8e86a", 2, 3, 1, 2);       // блик слева
                rect(p, "6f9a24", 5, 6, 2, 1);       // тень справа внизу
                rect(p, "6b4a2a", 4, 0, 1, 2);       // хвостик
                rect(p, "3e9b45", 5, 0, 2, 1);       // лист
                rect(p, "3e9b45", 6, 1, 1, 1);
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

    /**
     * A ginger cat in the same sheet layout as the people (rows: down, up, left, right; 3 frames each),
     * so it walks and queues like any customer. It is small and sits at the bottom of the 12x20 frame.
     */
    private TextureRegion[][] catSheet() {
        Texture texture = texture(CHAR_W * 3, CHAR_H * 4, p -> {
            for (int dir = 0; dir < 4; dir++) {
                for (int frame = 0; frame < 3; frame++) {
                    int ox = frame * CHAR_W, oy = dir * CHAR_H;
                    boolean side = dir == Walker.LEFT || dir == Walker.RIGHT, mirror = dir == Walker.RIGHT;
                    int step = frame == 0 ? 0 : 1;
                    if (side) {
                        part(p, ox, oy, mirror, 3, 13, 7, 3, c("e8892b"));             // body
                        part(p, ox, oy, mirror, 1, 10, 4, 4, c("e8892b"));             // head
                        part(p, ox, oy, mirror, 1, 9, 1, 1, c("e8892b"));              // ears
                        part(p, ox, oy, mirror, 4, 9, 1, 1, c("e8892b"));
                        part(p, ox, oy, mirror, 2, 11, 1, 1, c(OUTLINE));              // eye
                        part(p, ox, oy, mirror, 10, 10 + step, 1, 4 - step, c("c66a1a"));   // tail up
                        part(p, ox, oy, mirror, 4, 16, 1, 2 - step, c("c66a1a"));      // legs
                        part(p, ox, oy, mirror, 8, 16, 1, 1 + step, c("c66a1a"));
                    } else {
                        part(p, ox, oy, false, 3, 12, 6, 5, c("e8892b"));              // body
                        part(p, ox, oy, false, 3, 8, 6, 5, c("e8892b"));               // head
                        part(p, ox, oy, false, 3, 7, 1, 1, c("e8892b"));               // ears
                        part(p, ox, oy, false, 8, 7, 1, 1, c("e8892b"));
                        part(p, ox, oy, false, 4, 13, 4, 1, c("c66a1a"));              // stripe
                        if (dir == Walker.DOWN) {
                            part(p, ox, oy, false, 4, 10, 1, 1, c(OUTLINE));           // eyes
                            part(p, ox, oy, false, 7, 10, 1, 1, c(OUTLINE));
                            part(p, ox, oy, false, 5, 11, 2, 1, c("f08080"));          // nose
                        } else {
                            part(p, ox, oy, false, 9, 10 + step, 1, 4, c("c66a1a"));   // tail seen from behind
                        }
                        part(p, ox, oy, false, 4, 17, 1, 1 - step + 1, c("c66a1a"));   // paws
                        part(p, ox, oy, false, 7, 17, 1, 1 + step, c("c66a1a"));
                    }
                }
            }
            outline(p, c(OUTLINE));
        });
        return TextureRegion.split(texture, CHAR_W, CHAR_H);
    }

    private static void part(Pixmap p, int ox, int oy, boolean mirror, int x, int y, int w, int h, Color color) {
        if (w <= 0 || h <= 0) return;
        p.setColor(color);
        p.fillRectangle(mirror ? ox + CHAR_W - x - w : ox + x, oy + y + 1, w, h);
    }

    /** A blue plastic bucket at the bottom of a 16x24 picture: the mop stands in it. */
    private static void paintBucket(Pixmap p) {
        rect(p, "1f3a5c", 3, 14, 10, 10);                         // контур
        rect(p, "3f7fc1", 4, 15, 8, 8);                           // синее ведро
        rect(p, "5d9bd8", 4, 15, 8, 1);
        rect(p, "2c5f94", 4, 19, 8, 1);                           // ободок
        rect(p, "9fc6e8", 5, 15, 6, 2);                           // вода в ведре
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
