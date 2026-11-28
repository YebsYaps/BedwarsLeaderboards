package bedwars;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns Hypixel's raw player object into a {@link PlayerRow}. */
final class BedwarsStats {
    record Mode(String id, String keyPrefix) { }

    static final List<Mode> MODES = List.of(
        new Mode("overall", ""),
        new Mode("solo", "eight_one_"),
        new Mode("doubles", "eight_two_"),
        new Mode("threes", "four_three_"),
        new Mode("fours", "four_four_"),
        new Mode("4v4", "two_four_"));

    private static final String[] COUNTERS = {
        "wins", "losses", "final_kills", "final_deaths", "beds_broken", "beds_lost", "kills", "deaths"};

    private BedwarsStats() { }

    static PlayerRow parse(String uuid, Map<String, Object> player) {
        Map<String, Object> bedwars = Json.object(Json.object(player.get("stats")).get("Bedwars"));
        Map<String, long[]> modes = new LinkedHashMap<>();
        for (Mode mode : MODES) {
            long[] values = new long[COUNTERS.length + 1];
            for (int i = 0; i < COUNTERS.length; i++) {
                values[i] = (long) Json.number(bedwars, mode.keyPrefix() + COUNTERS[i] + "_bedwars");
            }
            values[COUNTERS.length] = (long) Json.number(bedwars, mode.keyPrefix() + "winstreak");
            modes.put(mode.id(), values);
        }
        String name = Json.string(player, "displayname", uuid.substring(0, 8));
        return new PlayerRow(uuid, name, Rank.from(player), level(Json.number(bedwars, "Experience")),
            modes, null, null, List.of());
    }

    /** Level from total experience. Every 100 levels (a prestige) costs 487,000 XP; the first four levels cost less. */
    static double level(double xp) {
        final double prestige = 487_000;
        int level = (int) (xp / prestige) * 100;
        double rest = xp % prestige;
        double[] early = {500, 1000, 2000, 3500};
        for (double cost : early) {
            if (rest < cost) return round(level + rest / cost);
            rest -= cost;
            level++;
        }
        return round(level + rest / 5000);
    }

    private static double round(double v) { return Math.round(v * 10_000) / 10_000.0; }
}
