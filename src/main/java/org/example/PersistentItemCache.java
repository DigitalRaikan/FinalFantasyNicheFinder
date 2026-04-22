package org.example;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.example.*;
import org.example.data.*;

import java.io.*;
import java.lang.reflect.Type;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public class PersistentItemCache {
    private static final String CACHE_FILE_PATH = "item_cache.json";
    private static final String CACHE_TIMESTAMP_FILE_PATH = "cache_timestamp.txt";
    private static final long CACHE_EXPIRY_DURATION = 48 * 60 * 60; // 2 hours in seconds

    private static Map<Integer, Item> cachedItems;
    private static Instant cacheTimestamp;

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
        return secondsSinceCached > CACHE_EXPIRY_DURATION;
    }

    /**
     * Save the cache to a file.
     */
    private static void saveCache() {
        try (Writer writer = new FileWriter(CACHE_FILE_PATH);
             Writer timestampWriter = new FileWriter(CACHE_TIMESTAMP_FILE_PATH)) {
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

        try (Reader reader = new FileReader(CACHE_FILE_PATH);
             BufferedReader timestampReader = new BufferedReader(new FileReader(CACHE_TIMESTAMP_FILE_PATH))) {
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
