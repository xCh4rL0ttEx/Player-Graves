package info.xcharlottex.playergraves;

import java.util.Arrays;
import java.util.List;

/** Works out which inventory slot each dropped item came from. */
final class Slots {

    private Slots() {
    }

    /** The slot for each drop, -1 for things that weren't in the inventory. */
    static <T> int[] match(List<? extends T> drops, List<? extends T> inventory) {
        int[] slots = new int[drops.size()];
        boolean[] used = new boolean[inventory.size()];
        Arrays.fill(slots, -1);
        for (int i = 0; i < slots.length; i++) {
            for (int slot = 0; slot < used.length; slot++) {
                if (used[slot] || !drops.get(i).equals(inventory.get(slot))) continue;
                used[slot] = true;
                slots[i] = slot;
                break;
            }
        }
        return slots;
    }
}
