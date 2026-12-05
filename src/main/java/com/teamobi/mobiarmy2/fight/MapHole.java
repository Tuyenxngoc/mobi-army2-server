package com.teamobi.mobiarmy2.fight;

/**
 * Explosion hole dug into a single map tile.
 *
 * @param tileIndex index of the tile in {@link FightMapManager#getMapTiles()} (matches client {@code CMap.index})
 * @param x         explosion center x on the map
 * @param y         explosion center y on the map
 * @param holeType  bullet id that created the hole
 */
public record MapHole(short tileIndex, short x, short y, byte holeType) {
}
