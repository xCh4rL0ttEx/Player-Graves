package info.xcharlottex.playergraves;

/** Picks where a grave goes. No Bukkit in here, so it can be tested. */
final class Spots {

    enum Kind {FREE, WATER, LAVA, SOLID}

    interface Look {
        Kind at(int x, int y, int z);
    }

    record Spot(int x, int y, int z) {
    }

    private static final int REACH = 3;

    private Spots() {
    }

    /** The best spot by where they died, or null for the void, lava and places with no room. */
    static Spot find(Look look, int x, int y, int z, int minY, int maxY) {
        if (y < minY) return null;
        y = Math.min(y, maxY);
        Kind kind = look.at(x, y, z);
        if (kind == Kind.LAVA) return null;
        if (kind != Kind.SOLID) return settle(look, x, y, z, minY);

        // inside a block, so try the closest space around it
        Spot best = null;
        int closest = Integer.MAX_VALUE;
        for (int dy = REACH; dy >= -REACH; dy--) {
            if (y + dy < minY || y + dy > maxY) continue;
            for (int dx = -REACH; dx <= REACH; dx++) {
                for (int dz = -REACH; dz <= REACH; dz++) {
                    int away = dx * dx + dy * dy + dz * dz;
                    if (away >= closest) continue;
                    Kind here = look.at(x + dx, y + dy, z + dz);
                    if (here != Kind.FREE && here != Kind.WATER) continue;
                    Spot spot = settle(look, x + dx, y + dy, z + dz, minY);
                    if (spot == null) continue;
                    best = spot;
                    closest = away;
                }
            }
        }
        return best;
    }

    /** The first free block going up, for deaths deep in lava. */
    static Spot above(Look look, int x, int y, int z, int minY, int maxY) {
        for (int up = Math.max(y, minY); up <= maxY; up++) {
            if (look.at(x, up, z) == Kind.FREE) return new Spot(x, up, z);
        }
        return null;
    }

    // people can die in mid air, so go down to the ground
    private static Spot settle(Look look, int x, int y, int z, int minY) {
        if (look.at(x, y, z) == Kind.WATER) return new Spot(x, y, z);
        while (y > minY) {
            Kind below = look.at(x, y - 1, z);
            if (below == Kind.LAVA) return null;
            if (below != Kind.FREE) return new Spot(x, y, z);
            y--;
        }
        return null;
    }
}
