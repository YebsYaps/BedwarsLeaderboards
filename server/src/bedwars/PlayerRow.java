package bedwars;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One leaderboard row. Each mode holds eight counters and a winstreak, in this order:
 * wins, losses, final kills, final deaths, beds broken, beds lost, kills, deaths, winstreak.
 */
record PlayerRow(String uuid, String name, Rank rank, double level, Map<String, long[]> modes,
                 String guildTag, String guildColour, List<String> tops) {

    PlayerRow withGuild(String tag, String colour) {
        return new PlayerRow(uuid, name, rank, level, modes, tag, colour, tops);
    }

    PlayerRow withTops(List<String> boards) {
        return new PlayerRow(uuid, name, rank, level, modes, guildTag, guildColour, boards);
    }

    Map<String, Object> toJson() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("uuid", uuid);
        m.put("name", name);
        m.put("rank", rank.toJson());
        m.put("level", level);
        m.put("modes", modes);
        if (guildTag != null) {
            m.put("tag", guildTag);
            m.put("tagColor", guildColour);
        }
        if (!tops.isEmpty()) m.put("tops", tops);
        return m;
    }
}
