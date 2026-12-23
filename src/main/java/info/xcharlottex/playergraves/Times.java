package info.xcharlottex.playergraves;

import java.util.Locale;

/** Reading and showing lengths of time like 30m, 12h or 1d. No Bukkit in here, so it can be tested. */
final class Times {

    private Times() {
    }

    /** "1d12h", "30m", "90s" or a plain number of seconds. Returns -1 if it doesn't make sense. */
    static long parse(String text) {
        if (text == null) return -1;
        String t = text.trim().toLowerCase(Locale.ROOT);
        if (t.isEmpty()) return -1;
        if (t.matches("\\d+")) return Long.parseLong(t);
        if (!t.matches("(\\d+[wdhms])+")) return -1;
        long total = 0;
        var m = java.util.regex.Pattern.compile("(\\d+)([wdhms])").matcher(t);
        while (m.find()) {
            long n = Long.parseLong(m.group(1));
            total += switch (m.group(2)) {
                case "w" -> n * 604800;
                case "d" -> n * 86400;
                case "h" -> n * 3600;
                case "m" -> n * 60;
                default -> n;
            };
        }
        return total;
    }

    /** The same, with -1 for "forever", or the usual time if it doesn't make sense. */
    static long parseOrForever(String text, long usual) {
        if (text != null && text.trim().equalsIgnoreCase("forever")) return -1;
        long seconds = parse(text);
        return seconds < 0 ? usual : seconds;
    }

    /** 3725 becomes "1h 2m 5s", only showing the two biggest parts. */
    static String show(long seconds) {
        if (seconds <= 0) return "0s";
        long[] sizes = {86400, 3600, 60, 1};
        String[] names = {"d", "h", "m", "s"};
        StringBuilder out = new StringBuilder();
        int parts = 0;
        for (int i = 0; i < sizes.length && parts < 2; i++) {
            long n = seconds / sizes[i];
            if (n > 0) {
                if (!out.isEmpty()) out.append(' ');
                out.append(n).append(names[i]);
                seconds %= sizes[i];
                parts++;
            }
        }
        return out.toString();
    }
}
