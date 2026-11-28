package bedwars;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Players the leaderboard tracks beyond Hypixel's own boards (which only list about ten people each).
 * Kept in insertion order and written to a text file, one UUID per line, so they survive restarts.
 */
final class Pool {
    private final Path file; // null: keep in memory only
    private final int max;
    private final LinkedHashSet<String> ids = new LinkedHashSet<>();

    Pool(String file, int max) {
        this.file = file == null || file.isBlank() ? null : Path.of(file);
        this.max = max;
        if (this.file != null && Files.exists(this.file)) {
            try {
                for (String line : Files.readAllLines(this.file)) {
                    String id = line.trim().replace("-", "").toLowerCase();
                    if (id.matches("[0-9a-f]{32}")) ids.add(id);
                }
            } catch (IOException e) {
                System.out.println("Could not read " + file + ": " + e.getMessage());
            }
        }
    }

    synchronized List<String> ids() { return new ArrayList<>(ids); }

    synchronized void add(String id) {
        if (max == 0) return;
        ids.remove(id);
        ids.add(id);
        for (Iterator<String> it = ids.iterator(); ids.size() > max && it.hasNext(); ) { // drop the oldest
            it.next();
            it.remove();
        }
        save();
    }

    private void save() {
        if (file == null) return;
        try {
            Files.writeString(file, String.join("\n", ids) + "\n");
        } catch (IOException e) {
            System.out.println("Could not write " + file + ": " + e.getMessage());
        }
    }
}
