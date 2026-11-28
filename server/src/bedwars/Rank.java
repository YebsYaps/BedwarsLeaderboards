package bedwars;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** A player's chat rank. Colours are Minecraft colour names (gold, dark_aqua, ...). */
record Rank(String label, String plus, String name, String bracket, String text, String plusColor) {

    static Rank from(Map<String, Object> player) {
        switch (Json.string(player, "rank", "NORMAL")) {
            case "YOUTUBER" -> { return new Rank("YOUTUBE", "", "red", "red", "white", "red"); }
            case "ADMIN" -> { return new Rank("ADMIN", "", "red", "red", "red", "red"); }
            case "MODERATOR" -> { return new Rank("MOD", "", "dark_green", "dark_green", "dark_green", "red"); }
            case "GAME_MASTER" -> { return new Rank("GM", "", "dark_green", "dark_green", "dark_green", "red"); }
            case "HELPER" -> { return new Rank("HELPER", "", "blue", "blue", "blue", "red"); }
            default -> { }
        }

        String plusColor = colour(Json.string(player, "rankPlusColor", "RED"));
        if (Json.string(player, "monthlyPackageRank", "NONE").equals("SUPERSTAR")) {
            String c = colour(Json.string(player, "monthlyRankColor", "GOLD"));
            return new Rank("MVP", "++", c, c, c, plusColor);
        }
        String pkg = Json.string(player, "newPackageRank", Json.string(player, "packageRank", "NONE"));
        return switch (pkg) {
            case "MVP_PLUS" -> new Rank("MVP", "+", "aqua", "aqua", "aqua", plusColor);
            case "MVP" -> new Rank("MVP", "", "aqua", "aqua", "aqua", plusColor);
            case "VIP_PLUS" -> new Rank("VIP", "+", "green", "green", "green", "gold");
            case "VIP" -> new Rank("VIP", "", "green", "green", "green", "gold");
            default -> new Rank(null, "", "gray", "gray", "gray", "red");
        };
    }

    static String colour(String hypixelName) { return hypixelName.toLowerCase(Locale.ROOT); }

    Map<String, Object> toJson() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("label", label);
        m.put("plus", plus);
        m.put("name", name);
        m.put("bracket", bracket);
        m.put("text", text);
        m.put("plusColor", plusColor);
        return m;
    }
}
