package info.xcharlottex.playergraves;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TimesTest {

    @Test
    void readsTimes() {
        assertEquals(1800, Times.parse("30m"));
        assertEquals(129600, Times.parse("1d12h"));
        assertEquals(604800, Times.parse("1w"));
        assertEquals(90, Times.parse("90"));
        assertEquals(90, Times.parse("90s"));
        assertEquals(-1, Times.parse("soon"));
        assertEquals(-1, Times.parse(""));
    }

    @Test
    void showsTimes() {
        assertEquals("1h 2m", Times.show(3725));
        assertEquals("45s", Times.show(45));
        assertEquals("1d 1s", Times.show(86401));
        assertEquals("0s", Times.show(0));
    }

    @Test
    void foreverAndMistakes() {
        assertEquals(-1, Times.parseOrForever("Forever", 300));
        assertEquals(0, Times.parseOrForever("0", 300));
        assertEquals(300, Times.parseOrForever("soon", 300));
        assertEquals(300, Times.parseOrForever(null, 300));
    }
}
