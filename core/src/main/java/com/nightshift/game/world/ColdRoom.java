package com.nightshift.game.world;

import com.nightshift.game.res.Art;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** The cold room behind the sales floor: fridges with chilled goods and upgrades for more fridges. Boxes come from the warehouse. */
public class ColdRoom extends Room {

    /*Карта
     * # — стена (тёмное дерево);
     *  w — стена с обоями (то, что видно у верхней стены);
     * . — пол;
     * P — проход обратно в торговый зал.
     * */

    // Было принято решение что COLS и ROWS будет одно, они лежат в Room.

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
        "P......................#",    // P — проход в торговый зал
        "P......................#",
        "#......................#",
        "#......................#",
        "#......................#",
        "########################",
    };


    public ColdRoom(Art art){
        super(art, MAP);                 // проход в левой стене (колонка 0) подключает Shop

        // холодильники вдоль верхней стены, в них уже лежит немного товара
        fridge(Product.MILK, 3, 3, 4);
        fridge(Product.CHEESE, 8, 3, 4);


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
