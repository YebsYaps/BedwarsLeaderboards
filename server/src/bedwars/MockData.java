package bedwars;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Generated players for trying the UI without an API key. */
final class MockData {
    private static final String[] NAMES = {"Sweaty", "Ghostly", "Rushy", "Clutcher", "Bridger", "Quickbuy", "Emerald", "FinalBoss"};
    private static final String[] TAGS = {"DAWN", "FEKY", "BLLUOW", "\u22C4CROSS\u22C4", "CONK", "GL\u22C4RY"};
    private static final String[] TAG_COLOURS = {"gold", "yellow", "dark_aqua", "green", "aqua", "gold"};
    private static final String[] BOARDS = {"Level", "Wins", "Final Kills"};

    private MockData() { }

    static List<PlayerRow> players() {
        List<PlayerRow> rows = new ArrayList<>();
        for (int i = 0; i < 130; i++) rows.add(player(NAMES[i % NAMES.length] + i, i).withTops(List.of(BOARDS[i % 3])));
        return rows;
    }

    static List<String> boards() { return List.of(BOARDS); }

    static PlayerRow player(String name, int seed) {
        Random rnd = new Random(seed * 7919L);
        double level = 100 + rnd.nextInt(2800) + rnd.nextDouble();
        long wins = (long) (level * (8 + rnd.nextInt(10)));
        long losses = wins / (2 + rnd.nextInt(4)) + 50;

        Map<String, long[]> modes = new LinkedHashMap<>();
        for (BedwarsStats.Mode mode : BedwarsStats.MODES) {
            double share = mode.id().equals("overall") ? 1 : 0.05 + rnd.nextDouble() * 0.5;
            long w = (long) (wins * share), l = (long) (losses * share);
            long finals = w * (5 + rnd.nextInt(6));
            modes.put(mode.id(), new long[] {w, l, finals, l * (1 + rnd.nextInt(3)) + 20, w * 4, l + w / 3,
                finals * 2, l * 3 + 40, rnd.nextInt(60)});
        }

        PlayerRow row = new PlayerRow(String.format("%032x", seed * 1_234_567L + 99), name, rank(seed),
            Math.round(level * 10_000) / 10_000.0, modes, null, null, List.of());
        return seed % 3 == 2 ? row : row.withGuild(TAGS[seed % TAGS.length], TAG_COLOURS[seed % TAGS.length]);
    }

    private static Rank rank(int seed) {
        return switch (seed % 5) {
            case 0 -> new Rank("MVP", "++", "gold", "gold", "gold", "light_purple");
            case 1 -> new Rank("MVP", "++", "gold", "gold", "gold", "blue");
            case 2 -> new Rank("YOUTUBE", "", "red", "red", "white", "red");
            case 3 -> new Rank("MVP", "++", "aqua", "aqua", "aqua", "gray");
            default -> new Rank("MVP", "+", "aqua", "aqua", "aqua", "red");
        };
    }
}
