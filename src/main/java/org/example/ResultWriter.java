package org.example;

import org.example.data.Item;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Writes the result for other programs, one tab separated record a line:
 *   SLOTS  how many items there is room to sell
 *   ITEM   id, name, average price, lowest listing, listings, sales a day, npc price (best item first)
 *   RECIPE item id, name, recipe id, job, level, yield, special (1 = master book or specialist)
 *   MAT    item id it is for, material id, name, amount a craft, npc price (0 = not sold), gathering job (0 = none), gathering level
 *   LINK   the Teamcraft link
 *   END    the last line, so a reader can tell the file is complete
 * or a single ERROR line with the reason.
 */
public class ResultWriter {
    public static void write(Path file, List<Item> items, int slots, Map<Integer, Integer> npcPrices, CraftData data, String link)
            throws IOException, InterruptedException {
        var lines = new ArrayList<String>();
        // everything needed, intermediates included
        var recipes = new LinkedHashMap<Integer, CraftData.Recipe>();
        var queue = new ArrayDeque<Integer>();
        items.forEach(item -> queue.add(item.getItemId()));
        while (!queue.isEmpty()) {
            int id = queue.poll();
            var recipe = data.recipes.get(id);
            if (recipe == null || recipes.putIfAbsent(id, recipe) != null) continue;
            recipe.materials().forEach(m -> queue.add(m.itemId()));
        }
        var ids = new HashSet<>(recipes.keySet());
        recipes.values().forEach(r -> r.materials().forEach(m -> ids.add(m.itemId())));
        data.loadNames(ids);

        lines.add(line("SLOTS", slots));
        for (var item : items) {
            lines.add(line("ITEM", item.getItemId(), item.getItemName(), Math.round(item.getCurrentAverageSalePrice()),
                    item.getLowestCurrentListing(), item.getNumberOfSellers(),
                    String.format(Locale.ROOT, "%.2f", item.getAverageDailySales()), npcPrices.getOrDefault(item.getItemId(), 0)));
        }
        for (var r : recipes.values()) {
            lines.add(line("RECIPE", r.itemId(), data.names.get(r.itemId()), r.id(), r.job(), r.level(), r.yield(), r.special() ? 1 : 0));
            for (var m : r.materials()) {
                var g = data.gathering.get(m.itemId());
                lines.add(line("MAT", r.itemId(), m.itemId(), data.names.get(m.itemId()), m.amount(), npcPrices.getOrDefault(m.itemId(), 0),
                        g == null ? 0 : g.job(), g == null ? 0 : g.level()));
            }
        }
        lines.add(line("LINK", link));
        lines.add("END");
        save(file, lines);
    }

    public static void error(Path file, String reason) {
        try {
            save(file, List.of(line("ERROR", reason), "END"));
        } catch (IOException e) {
            System.err.println("Could not write " + file + ": " + e.getMessage());
        }
    }

    private static String line(Object... fields) {
        var joiner = new StringJoiner("\t");
        for (var field : fields) joiner.add(String.valueOf(field).replaceAll("[\\t\\r\\n]+", " "));
        return joiner.toString();
    }

    /** Through a temporary file, so that nobody ever reads half a result. */
    private static void save(Path file, List<String> lines) throws IOException {
        var target = file.toAbsolutePath();
        Files.createDirectories(target.getParent());
        var temp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.write(temp, lines, StandardCharsets.UTF_8);
        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
    }
}
