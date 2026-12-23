package info.xcharlottex.playergraves;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class SlotsTest {

    @Test
    void findsWhereThingsWere() {
        List<String> inventory = Arrays.asList("sword", null, "bread", null, "helmet");
        assertArrayEquals(new int[]{4, 0, 2}, Slots.match(List.of("helmet", "sword", "bread"), inventory));
    }

    @Test
    void sameItemsGetTheirOwnSlots() {
        List<String> inventory = Arrays.asList("potion", "potion", null, "potion");
        // the last one came from another plugin
        assertArrayEquals(new int[]{0, 1, 3, -1}, Slots.match(List.of("potion", "potion", "potion", "potion"), inventory));
    }
}
