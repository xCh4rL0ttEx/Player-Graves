package info.xcharlottex.playergraves;

import info.xcharlottex.playergraves.Spots.Kind;
import info.xcharlottex.playergraves.Spots.Spot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpotsTest {

    // solid up to 63, then air
    private static final Spots.Look GROUND = (x, y, z) -> y < 64 ? Kind.SOLID : Kind.FREE;

    private static Spot find(Spots.Look look, int y) {
        return Spots.find(look, 0, y, 0, -64, 319);
    }

    @Test
    void onTheGround() {
        assertEquals(new Spot(0, 64, 0), find(GROUND, 64));
    }

    @Test
    void midAirGoesDownToTheGround() {
        assertEquals(new Spot(0, 64, 0), find(GROUND, 120));
        assertEquals(new Spot(0, 64, 0), find(GROUND, 900));
    }

    @Test
    void insideBlocksFindsTheClosestSpace() {
        assertEquals(new Spot(0, 64, 0), find(GROUND, 62));
        assertNull(find(GROUND, 40));
    }

    @Test
    void voidHasNoSpot() {
        assertNull(find(GROUND, -70));
        assertNull(find((x, y, z) -> Kind.FREE, 50));
    }

    @Test
    void lavaGoesAboveInstead() {
        Spots.Look lava = (x, y, z) -> y < 20 ? Kind.SOLID : y < 32 ? Kind.LAVA : Kind.FREE;
        assertNull(find(lava, 25));
        assertNull(find(lava, 40));
        assertEquals(new Spot(0, 32, 0), Spots.above(lava, 0, 25, 0, -64, 319));
    }

    @Test
    void waterStaysWhereTheyDied() {
        Spots.Look sea = (x, y, z) -> y < 40 ? Kind.SOLID : y < 63 ? Kind.WATER : Kind.FREE;
        assertEquals(new Spot(0, 50, 0), find(sea, 50));
        // from the air it floats on top
        assertEquals(new Spot(0, 63, 0), find(sea, 80));
    }
}
