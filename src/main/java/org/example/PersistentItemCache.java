package org.example;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.example.*;
import org.example.data.*;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public class PersistentItemCache {
    private static File cacheFile = new File("item_cache.json");
    private static File timestampFile = new File("cache_timestamp.txt");
    private static long cacheExpirySeconds = 48 * 60 * 60;

    private static Map<Integer, Item> cachedItems;
    private static Instant cacheTimestamp;

    /** Which folder the cache is kept in, and for how long it is good. */
    public static void configure(Path folder, int hours) throws IOException {
        if (!folder.toString().isEmpty()) Files.createDirectories(folder);
        cacheFile = folder.resolve("item_cache.json").toFile();
        timestampFile = folder.resolve("cache_timestamp.txt").toFile();
        cacheExpirySeconds = hours * 3600L;
    }

    /**
     * Get cached items or populate them if the cache has expired.
     */
    public static Map<Integer, Item> getCachedPopulatedItems(Map<Integer, Item> items, UniversalisApi universalisApi) {
        loadCache();
        if (isCacheExpired()) {
            System.out.println("Cache expired or not found. Reloading items...");
            populateCache(items, universalisApi);
            saveCache();
        } else {
            System.out.println("Using cached items.");
        }
        return cachedItems;
    }

    /**
     * Populate the cache with new data.
     */
    private static void populateCache(Map<Integer, Item> items, UniversalisApi universalisApi) {
        cachedItems = universalisApi.getPopulatedItems(items);
        cacheTimestamp = Instant.now();
    }

    /**
     * Check if the cache has expired.
     */
    private static boolean isCacheExpired() {
        if (cachedItems == null || cacheTimestamp == null) {
            return true; // No cache exists
        }
        long secondsSinceCached = Instant.now().getEpochSecond() - cacheTimestamp.getEpochSecond();
        return secondsSinceCached > cacheExpirySeconds;
    }

    /**
     * Save the cache to a file.
     */
    private static void saveCache() {
        try (Writer writer = new FileWriter(cacheFile);
             Writer timestampWriter = new FileWriter(timestampFile)) {
            Gson gson = new Gson();
            gson.toJson(cachedItems, writer); // Serialize the cache map
            timestampWriter.write(cacheTimestamp.toString()); // Save the timestamp
            System.out.println("Cache saved successfully.");
        } catch (IOException e) {
            System.err.println("Failed to save cache: " + e.getMessage());
        }
    }

    /**
     * Load the cache from a file.
     */
    private static void loadCache() {
        if (cachedItems != null) return; // Cache already loaded

        try (Reader reader = new FileReader(cacheFile);
             BufferedReader timestampReader = new BufferedReader(new FileReader(timestampFile))) {
            Gson gson = new Gson();
            Type mapType = new TypeToken<Map<Integer, Item>>() {}.getType();
            cachedItems = gson.fromJson(reader, mapType); // Deserialize the cache map
            cacheTimestamp = Instant.parse(timestampReader.readLine()); // Load the timestamp
            System.out.println("Cache loaded successfully.");
        } catch (FileNotFoundException e) {
            System.out.println("No cache file found. A new cache will be created.");
            cachedItems = null;
            cacheTimestamp = null;
        } catch (IOException e) {
            System.err.println("Failed to load cache: " + e.getMessage());
            cachedItems = null;
            cacheTimestamp = null;
        }
    }
}
