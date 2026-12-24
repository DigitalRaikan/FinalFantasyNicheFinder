package org.example;

import com.google.gson.*;

import java.io.IOException;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

/** Recipes and where materials come from, read from XIVAPI's copy of the game data. */
public class CraftData {
    public record Material(int itemId, int amount) {}
    /** job is the game's class id (8 = Carpenter ... 15 = Culinarian); special = needs a master book or specialist. */
    public record Recipe(int id, int itemId, int job, int level, int yield, boolean special, List<Material> materials) {}
    /** job 16 = Miner, 17 = Botanist */
    public record Gathering(int job, int level) {}

    private static final String BASE = "https://v2.xivapi.com/api/sheet/";
    private static final int PAGE = 500;

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    final Map<Integer, Recipe> recipes = new HashMap<>();
    final Map<Integer, Gathering> gathering = new HashMap<>();
    final Map<Integer, String> names = new HashMap<>();

    public static CraftData load() throws IOException, InterruptedException {
        var data = new CraftData();
        data.readRecipes();
        data.readGathering();
        return data;
    }

    private void readRecipes() throws IOException, InterruptedException {
        for (var row : rows("Recipe", "ItemResult@as(raw),AmountResult,CraftType@as(raw),RecipeLevelTable.ClassJobLevel,"
                + "Ingredient@as(raw),AmountIngredient,SecretRecipeBook@as(raw),IsSpecializationRequired")) {
            var f = row.getAsJsonObject("fields");
            int item = f.get("ItemResult@as(raw)").getAsInt();
            if (item <= 0) continue;
            var ids = f.getAsJsonArray("Ingredient@as(raw)");
            var amounts = f.getAsJsonArray("AmountIngredient");
            var materials = new ArrayList<Material>();
            for (int i = 0; i < ids.size(); i++) {
                int id = ids.get(i).getAsInt(), amount = amounts.get(i).getAsInt();
                if (id > 0 && amount > 0) materials.add(new Material(id, amount));
            }
            if (materials.isEmpty()) continue;
            boolean special = f.get("SecretRecipeBook@as(raw)").getAsInt() > 0 || f.get("IsSpecializationRequired").getAsBoolean();
            var recipe = new Recipe(row.get("row_id").getAsInt(), item, 8 + f.get("CraftType@as(raw)").getAsInt(),
                    f.getAsJsonObject("RecipeLevelTable").getAsJsonObject("fields").get("ClassJobLevel").getAsInt(),
                    Math.max(1, f.get("AmountResult").getAsInt()), special, materials);
            // some items can be made by several jobs: the easiest recipe that needs nothing special
            recipes.merge(item, recipe, (a, b) -> a.special() != b.special() ? (a.special() ? b : a) : (b.level() < a.level() ? b : a));
        }
    }

    private void readGathering() throws IOException, InterruptedException {
        var itemOfNode = new HashMap<Integer, Integer>();
        for (var row : rows("GatheringItem", "Item@as(raw)")) {
            itemOfNode.put(row.get("row_id").getAsInt(), row.getAsJsonObject("fields").get("Item@as(raw)").getAsInt());
        }
        for (var row : rows("GatheringPointBase", "GatheringType@as(raw),GatheringLevel,Item@as(raw)")) {
            var f = row.getAsJsonObject("fields");
            int type = f.get("GatheringType@as(raw)").getAsInt();
            if (type < 0 || type > 3) continue;   // spearfishing and the like
            var here = new Gathering(type < 2 ? 16 : 17, f.get("GatheringLevel").getAsInt());
            for (var node : f.getAsJsonArray("Item@as(raw)")) {
                Integer item = itemOfNode.get(node.getAsInt());
                if (item != null && item > 0) gathering.merge(item, here, (a, b) -> b.level() < a.level() ? b : a);
            }
        }
    }

    /** Names of these items, for the ones not known yet. */
    void loadNames(Collection<Integer> ids) throws IOException, InterruptedException {
        var missing = ids.stream().filter(id -> !names.containsKey(id)).distinct().toList();
        for (int i = 0; i < missing.size(); i += 100) {
            var part = missing.subList(i, Math.min(i + 100, missing.size()));
            var joiner = new StringJoiner(",");
            part.forEach(id -> joiner.add(id.toString()));
            for (var row : get(BASE + "Item?fields=Name&rows=" + joiner).getAsJsonArray("rows")) {
                var o = row.getAsJsonObject();
                names.put(o.get("row_id").getAsInt(), o.getAsJsonObject("fields").get("Name").getAsString());
            }
        }
    }

    private List<JsonObject> rows(String sheet, String fields) throws IOException, InterruptedException {
        var all = new ArrayList<JsonObject>();
        String after = null;
        while (true) {
            var url = BASE + sheet + "?limit=" + PAGE + "&fields=" + URLEncoder.encode(fields, StandardCharsets.UTF_8)
                    + (after == null ? "" : "&after=" + after);
            var page = get(url).getAsJsonArray("rows");
            for (var row : page) all.add(row.getAsJsonObject());
            if (page.isEmpty()) return all;
            var last = page.get(page.size() - 1).getAsJsonObject();
            after = last.get("row_id").getAsString();
        }
    }

    private JsonObject get(String url) throws IOException, InterruptedException {
        IOException failure = null;
        for (int attempt = 1; attempt <= 4; attempt++) {
            try {
                var response = client.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).build(),
                        HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) return JsonParser.parseString(response.body()).getAsJsonObject();
                failure = new IOException("XIVAPI answered " + response.statusCode() + " for " + url);
            } catch (IOException e) {
                failure = e;
            }
            Thread.sleep(1000L * attempt);
        }
        throw failure;
    }
}
