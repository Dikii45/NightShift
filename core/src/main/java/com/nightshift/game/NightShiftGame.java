package com.nightshift.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. Draws the shop and the HUD. */
public class NightShiftGame extends ApplicationAdapter {
    private static final int T = Room.T;
    private static final Color GREEN = Color.valueOf("7bd36b"), YELLOW = Color.valueOf("f2c94c"),
        RED = Color.valueOf("e5533d");

    private SpriteBatch batch;
    private Art art;
    private Shop shop;
    /** The shop is drawn at a small fixed resolution and scaled up, which keeps pixels crisp. */
    private Viewport worldView;
    /** Text is drawn in real screen pixels. */
    private Viewport hudView;
    private BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();
    private final Array<Walker> walkers = new Array<>();
    private final Vector2 tmp = new Vector2();
    private float ui = 1;




    //для мигания улучшалки (пока что логичнее всего сюда засунуть)
    private float glowTime;
    private static final int[] PULSE = {0, 1, 2, 3, 2, 1};

    @Override
    public void create() {
        batch = new SpriteBatch();
        art = new Art();
        shop = new Shop(art);
        worldView = new FitViewport(Room.COLS * T, Room.ROWS * T);
        hudView = new ScreenViewport();
        font = new BitmapFont();
        font.setUseIntegerPositions(true);
    }

    @Override
    public void resize(int width, int height) {
        worldView.update(width, height, true);
        hudView.update(width, height, true);
        ui = Math.max(1, Math.round(height / 360f));
    }

    //главная магия) каждые 60 кадров вызывается этот метод
    @Override
    public void render() {
        shop.update(Math.min(Gdx.graphics.getDeltaTime(), 1 / 20f));

        ScreenUtils.clear(0.08f, 0.06f, 0.06f, 1f);
        worldView.apply();
        batch.setProjectionMatrix(worldView.getCamera().combined);
        batch.begin();
        drawWorld();
        batch.end();

        hudView.apply();
        batch.setProjectionMatrix(hudView.getCamera().combined);
        batch.begin();
        drawHud();
        batch.end();
    }

    // ---------------------------------------------------------------- world

    // рисуем ту комнату, где сейчас герой
    private void drawWorld() {
        Room room = shop.getCurrentRoom();

        for (int ty = 0; ty < Room.ROWS; ty++) {
            for (int tx = 0; tx < Room.COLS; tx++) {
                TextureRegion region;
                switch (room.tile(tx, ty)) {
                    case 'w':
                        region = room.tile(tx, ty - 1) == 'w' ? room.getWallUpper() : room.getWallLower();
                        break;
                    case '#':
                        region = art.wallTop;
                        break;
                    case 'C':
                        region = art.coldDoor;          // закрытая дверь в холодильную комнату
                        break;
                    case 'o':
                        region = art.asphalt;           // улица за воротами склада
                        break;
                    default:
                        region = room.getFloor();       // у каждой комнаты свой пол
                        break;
                }
                // рисуем пол
                batch.draw(region, tx * T, ty * T);
            }
        }

        //рисуем двери (картинка двери шириной в две клетки, рисуем её у левой клетки "DD")
        for (int ty = 0; ty < Room.ROWS; ty++) {
            for (int tx = 0; tx < Room.COLS; tx++) {
                if (room.tile(tx, ty) == 'D' && room.tile(tx - 1, ty) != 'D') batch.draw(art.door, tx * T, ty * T);
                // проём на склад: под ним пол — значит он в верхней стене, рисуем дверь в рост; иначе он в нижней стене
                if (room.tile(tx, ty) == 'W' && room.tile(tx - 1, ty) != 'W') {
                    batch.draw(room.tile(tx, ty - 1) == '.' ? art.backDoor : art.doorway, tx * T, ty * T);
                }
            }
        }

        for (Room.Decal decal : room.getDecals()) batch.draw(decal.getRegion(), decal.getX(), decal.getY());

        //рисуем квадратики(улучшалки)
        drawUpgradeSpot(room);



        //рисуем мебель
        for (Fixture f : room.getFixtures()) {
            if (f.getKind() == Fixture.Kind.DOCK) {
                drawDock(f);
                continue;
            }
            batch.draw(f.getTexture(), f.px(), f.py());

            if (f.getKind() == Fixture.Kind.SHELF) {
                for (int i = 0; i < f.getStock(); i++) batch.draw(icon(f.getProduct()), f.px() + 3 + i * 7, f.py() + 5);
            } else if (f.getKind() == Fixture.Kind.RACK) {
                batch.draw(icon(f.getProduct()), f.px() + 2, f.py() + 4);        // табличка: чей это стеллаж
                for (int i = 0; i < f.getStock(); i++) drawBox(f.getProduct(), f.px() + 13 + i * 11, f.py() + 2);
            }

        }

        walkers.clear();
        walkers.add(shop.getPlayer());
        for (Customer c : shop.getCustomers()) if (c.getRoom() == room) walkers.add(c);     // только покупатели этой комнаты
        walkers.sort((a, b) -> Float.compare(b.getY(), a.getY()));                                            //сортируем по y
        for (Walker w : walkers) batch.draw(art.shadow, Math.round(w.getX()) - 6, Math.round(w.getY()) - 3);          //рисуем тени
        for (Walker w : walkers) drawWalker(w);

        // шторка из полосок в открытом проходе — поверх персонажей, будто они проходят сквозь неё
        for (int ty = 0; ty < Room.ROWS; ty++) {
            for (int tx = 0; tx < Room.COLS; tx++) {
                if (room.tile(tx, ty) == 'P') batch.draw(art.strips, tx * T, ty * T);
            }
        }

    }

    private void drawUpgradeSpot(Room room) {


        glowTime += Gdx.graphics.getDeltaTime();
        int frame = PULSE[(int) (glowTime * 6) % PULSE.length];


        for (Upgrade upgrade : room.upgrades) {
            float x = upgrade.px();
            float y = upgrade.py();

            //рисуем центральную картинку
            if (upgrade.getProduct() != null) batch.draw(icon(upgrade.getProduct()), x + 4, y + 3);

            // мигает, если хватает денег (нажатие E обрабатывает Shop.interactUpgrade)
            if (shop.getMoney() >= upgrade.getPrice()) {
                batch.draw(art.hireSpot[frame], x, y);
            } else {
                batch.draw(art.hireSpot[0], x, y);
            }

            // значок в углу: грузовик — это заказ доставки, «+» — улучшение
            if (upgrade.getKind() == Upgrade.Kind.ORDER) batch.draw(art.truckBadge, x + 7, y + 9);
            else batch.draw(art.plus, x + 9, y + 9);

        }

    }

    /** The warehouse gate: closed, or open with the truck behind it and its next boxes in the doorway. */
    private void drawDock(Fixture gate) {
        if (!shop.isTruckHere()) {
            batch.draw(art.gateClosed, gate.px(), gate.py());
            return;
        }
        batch.draw(art.gateOpen, gate.px(), gate.py());
        batch.draw(art.truck, gate.px() + T, gate.py());         // машина стоит на улице, сразу за воротами
        Array<Product> cargo = shop.getCargo();
        for (int i = 0; i < Math.min(cargo.size, gate.getH()); i++) drawBox(cargo.get(i), gate.px() + 2, gate.py() + 2 + i * T);
    }

    /** A box with the icon of what is inside; (x, y) is the bottom-left corner of the box. */
    private void drawBox(Product product, float x, float y) {
        batch.draw(art.box, x, y);
        batch.draw(icon(product), x + 2, y + 4);
    }

    private void drawWalker(Walker w) {
        int x = Math.round(w.getX()), y = Math.round(w.getY()), top = y + 19;
        batch.draw(w.frame(), x - Art.CHAR_W / 2, y - 1);
        if (w instanceof Player) {
            Player p = (Player) w;
            if (p.getCarrying() != null) drawBox(p.getCarrying(), x - 6, top - 1);
        } else {
            Customer c = (Customer) w;
            Customer.State state = c.getState();
            if (state == Customer.State.TO_SHELF || state == Customer.State.PICKING) {
                batch.draw(art.bubble, x - 6, top);
                batch.draw(icon(c.wish()), x - 4, top + 2);
            } else if (state == Customer.State.TO_QUEUE || state == Customer.State.QUEUED) {
                float left = Math.max(0, c.getPatience() / Customer.PATIENCE);
                batch.setColor(0.1f, 0.07f, 0.06f, 1f);
                batch.draw(art.pixel, x - 7, top + 1, 14, 4);
                batch.setColor(left > 0.5f ? GREEN : left > 0.25f ? YELLOW : RED);
                batch.draw(art.pixel, x - 6, top + 2, 12 * left, 2);
                batch.setColor(Color.WHITE);
            }
        }
    }

    private TextureRegion icon(Product product) {
        return art.icons[product.ordinal()];
    }

    // ---------------------------------------------------------------- HUD

    private void drawHud() {
        font.getData().setScale(ui);
        float w = hudView.getWorldWidth(), h = hudView.getWorldHeight(), pad = 8 * ui;

        panel(0, h - 26 * ui, w, 26 * ui);
        text("Night " + shop.getNight() + "    " + shop.timeText(), pad, h - pad, Color.WHITE, Align.left);
        text("$" + shop.getMoney(), w - pad, h - pad, Shop.GOOD, Align.right);
        drawEnergy(w - pad, h - 26 * ui - pad);

        if (shop.getPhase() == Shop.Phase.SHIFT) {
            if (shop.closing()) text("06:00 - closing time, serve the last customers", w / 2, h - pad, Shop.BAD, Align.center);
            if (shop.isTruckHere()) {
                int boxes = shop.getCargo().size;
                text("The truck is at the warehouse: " + boxes + (boxes == 1 ? " box" : " boxes") + ", leaves in "
                    + shop.truckMinutesLeft() + " min", w / 2, h - 26 * ui - pad, Shop.GOOD, Align.center);
            }
            float y = 14 * ui;
            Player player = shop.getPlayer();
            if (player.getCarrying() != null) {
                text("Carrying: " + player.getCarrying().getTitle() + " x" + player.getCarryCount() + "   [Q] drop",
                    w / 2, y + 22 * ui, Color.LIGHT_GRAY, Align.center);
            }
            String prompt = shop.getPrompt();
            if (!prompt.isEmpty()) {
                layout.setText(font, prompt);
                panel(w / 2 - layout.width / 2 - pad, y - layout.height - pad / 2, layout.width + pad * 2, layout.height + pad);
                text(prompt, w / 2, y, Color.WHITE, Align.center);
            }
        }

        for (Shop.Floater f : shop.getFloaters()) {
            if (f.getRoom() != shop.getCurrentRoom()) continue;      // надписи из другой комнаты не показываем
            worldView.project(tmp.set(f.getX(), f.getY()));
            Color color = f.getColor().cpy();
            color.a = 1f - f.getAge() / Shop.Floater.LIFE;
            text(f.getText(), tmp.x, tmp.y, color, Align.center);
        }

        if (shop.getPhase() == Shop.Phase.TITLE) {
            overlay("NIGHT SHIFT",
                "You are the cashier of a little grocery, on duty from 22:00 to 06:00.",
                "Ring up customers at the register before they lose patience.",
                "Empty shelves? Take boxes from the warehouse (door in the back room) and restock.",
                "Order a delivery on the truck squares: it comes next night at 02:00, unload it in 30 minutes.",
                "Sleepy? Grab a coffee from the machine in the back room ($3).",
                "",
                "WASD / arrows - walk     E / Space - use     Q - drop box",
                "",
                "Press ENTER to open the shop");
        } else if (shop.getPhase() == Shop.Phase.SUMMARY) {
            overlay("Night " + shop.getNight() + " is over",
                "Customers served: " + shop.getServed(),
                "Customers lost: " + shop.getLost(),
                "Earned tonight: $" + shop.getEarned(),
                "Cash: $" + shop.getMoney(),
                "Boxes ordered for tomorrow: " + shop.getOrderSize() + "/" + Shop.TRUCK_CAPACITY,
                "",
                "Press ENTER to start the next night");
        }
    }

    /** The cashier's energy under the money: a bar that turns yellow, then red, as they get sleepy. (right, top) is its corner. */
    private void drawEnergy(float right, float top) {
        float share = shop.getPlayer().energyShare();
        float barW = 60 * ui, barH = 6 * ui, x = right - barW, y = top - barH;
        panel(x - 64 * ui, y - 5 * ui, barW + 69 * ui, barH + 10 * ui);       // тёмная плашка, чтобы читалось на стене
        batch.setColor(0.1f, 0.07f, 0.06f, 0.85f);
        batch.draw(art.pixel, x - ui, y - ui, barW + 2 * ui, barH + 2 * ui);
        batch.setColor(share > 0.5f ? GREEN : share > Player.SLEEPY ? YELLOW : RED);
        batch.draw(art.pixel, x, y, barW * share, barH);
        batch.setColor(Color.WHITE);
        text("Energy", x - 6 * ui, top + 2 * ui, Color.WHITE, Align.right);
    }

    private void overlay(String title, String... lines) {
        float w = hudView.getWorldWidth(), h = hudView.getWorldHeight();
        batch.setColor(0, 0, 0, 0.7f);
        batch.draw(art.pixel, 0, 0, w, h);
        batch.setColor(Color.WHITE);

        float lineHeight = font.getLineHeight() * 1.2f;
        float y = h / 2 + (lines.length * lineHeight) / 2 + 40 * ui;
        font.getData().setScale(ui * 2);
        text(title, w / 2, y, Shop.GOOD, Align.center);
        font.getData().setScale(ui);
        y -= 40 * ui;
        for (String line : lines) {
            text(line, w / 2, y, Color.WHITE, Align.center);
            y -= lineHeight;
        }
    }

    private void panel(float x, float y, float w, float h) {
        batch.setColor(0, 0, 0, 0.55f);
        batch.draw(art.pixel, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    private void text(String s, float x, float y, Color color, int align) {
        layout.setText(font, s);
        if (align == Align.center) x -= layout.width / 2;
        else if (align == Align.right) x -= layout.width;
        font.setColor(0, 0, 0, color.a * 0.8f);
        font.draw(batch, s, x + ui, y - ui);
        font.setColor(color);
        font.draw(batch, s, x, y);
    }




    @Override
    public void dispose() {
        batch.dispose();
        art.dispose();
        font.dispose();
    }
}
