package com.nightshift.game;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

import static com.nightshift.game.Shop.*;

/** The cold room behind the sales floor: fridges with chilled goods, crates to restock them and upgrades for more fridges. */
public class ColdRoom extends Room {

    /*Карта
     * # — стена (тёмное дерево);
     *  w — стена с обоями (то, что видно у верхней стены);
     * . — пол;
     * P — проход обратно в торговый зал.
     * */

    // Было принято решение что COLS и ROWS будет одно, при необходимости брать из Shop.

    private static final String[] MAP = {
        "########################",
        "#wwwwwwwwwwwwwwwwwwwwww#",
        "#wwwwwwwwwwwwwwwwwwwwww#",
        "#......................#",
        "#......................#",
        "#......................#",
        "#......................#",
        "#......................#",
        "#......................#",
        "#......................#",
        "P......................#",    // P — проход в торговый зал
        "P......................#",
        "#......................#",
        "#......................#",
        "########################",
    };


    public ColdRoom(Art art){
        super(art, MAP, 0, 1);           // проход в левой стене (колонка 0), заходим на колонку 1

        // холодильники вдоль верхней стены, в них уже лежит немного товара
        fridge(Product.MILK, 3, 3, 4);
        fridge(Product.CHEESE, 8, 3, 4);

        // улучшалки: квадратик стоит прямо перед местом, где появится новый холодильник (пустой)
        add(new Upgrade(Upgrade.Kind.FRIDGE, Product.ICE_CREAM, 14, ty(4)));   // новый товар — мороженое
        add(new Upgrade(Upgrade.Kind.FRIDGE, Product.MILK, 4, ty(8)));         // второй холодильник с молоком
        add(new Upgrade(Upgrade.Kind.FRIDGE, Product.CHEESE, 9, ty(8)));       // второй холодильник с сыром

        // ящики с холодным товаром — отсюда берём коробки, чтобы разложить по холодильникам
        int col = 19;
        for (Product product : Product.values()) {
            if (!product.isChilled()) continue;
            add(new Fixture(Fixture.Kind.CRATE, col++, ty(13), 1, 1, product, art.coldCrate));
        }

        findAccessTiles();
    }

    @Override
    public TextureRegion getFloor() {
        return art.coldFloor;
    }

    @Override
    public TextureRegion getWallUpper() {
        return art.coldWallUpper;
    }

    @Override
    public TextureRegion getWallLower() {
        return art.coldWallLower;
    }
}
