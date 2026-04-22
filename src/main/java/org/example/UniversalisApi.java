package org.example;

import com.google.gson.*;
import org.apache.hc.core5.net.*;
import org.example.data.*;

import java.io.*;
import java.net.*;
import java.time.*;
import java.time.temporal.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.stream.*;

import static java.lang.Thread.sleep;

public class UniversalisApi {
    public Map<Integer, Item> getPopulatedItems(Map<Integer, Item> items){
        Map<Integer, Item> populatedItems = new HashMap<>();
        try {
            URIBuilder uriBuilder = new URIBuilder().setScheme("https").setHost("universalis.app").setPath("/api/v2/omega/");
            var stringJoiner = new StringJoiner(",");
            var itemIds = items.keySet().stream().toList();
            for (int i = 1; i < itemIds.size()+1; i++) {
                if( i % 99 == 0) {
                    requestUpdate(items, uriBuilder, stringJoiner.toString());
                    stringJoiner = new StringJoiner(",");
//                    sleep(1000/23);
//                    return populatedItems;
                }
                int key = itemIds.get(i - 1);
                stringJoiner.add(key +"");
                populatedItems.put(key, items.get(key));
            }

        } catch (/*InterruptedException | */URISyntaxException | IOException ignored) {
            return populatedItems;
        }
        return populatedItems;
    }

    private void requestUpdate(Map<Integer, Item> listingsById, URIBuilder uriBuilder, String itemConcatination) throws URISyntaxException, IOException {
//        uriBuilder.appendPath(string);
        var responseCode = new AtomicInteger(0);
        JsonObject response = null;
        while(responseCode.get() != 200){
            response = RestAPI.getRequest(URI.create(uriBuilder.build().toString()+itemConcatination+"?entries=1000").toURL(), responseCode);
        }

        var items = response.get("items").getAsJsonObject();
        Arrays.stream(itemConcatination.split(",")).map(Integer::parseInt).forEach(id->{
            var jsonObject = items.getAsJsonObject(id+"");
            if(jsonObject == null) return;
            var item = listingsById.get(jsonObject.get("itemID").getAsInt());
            item.setNumberOnTheMarket(jsonObject.get("listingsCount").getAsInt());
            item.setSellers(findSellers(jsonObject.get("listings").getAsJsonArray()));
            item.setCurrentAverageSalePrice(calculateAveragePrice(jsonObject.getAsJsonArray("recentHistory")));
            item.setLowestCurrentListing(jsonObject.get("minPrice").getAsInt());
            item.setLowestCurrentHQListing(jsonObject.get("minPriceHQ").getAsInt());
            item.setAverageDailySales(averageDailySales(jsonObject.getAsJsonArray("recentHistory"))/*Math.max(jsonObject.get("nqSaleVelocity").getAsDouble(), jsonObject.get("hqSaleVelocity").getAsDouble())*/);
            item.setHighestEverSalePrice(getHighestRecentSalePrice(jsonObject.getAsJsonArray("recentHistory")));
        });
    }

    public static double calculateAveragePrice(JsonArray recentHistory) {
        // Extract prices from the recent history
        List<Double> prices = new ArrayList<>();
        for (var jsonElement : recentHistory) {
            JsonObject sale = jsonElement.getAsJsonObject();
            prices.add(sale.get("pricePerUnit").getAsDouble());
        }

        // Handle cases with no valid data
        if (prices.isEmpty()) return 0.0;

        // Sort prices to calculate quartiles
        Collections.sort(prices);

        // Calculate Q1 and Q3
        double q1 = calculatePercentile(prices, 25);
        double q3 = calculatePercentile(prices, 75);

        // Calculate IQR
        double iqr = q3 - q1;

        // Define the acceptable range
        double lowerBound = q1 - 1.5 * iqr;
        double upperBound = q3 + 1.5 * iqr;

        // Filter prices within the range
        List<Double> filteredPrices = prices.stream()
                .filter(price -> price >= lowerBound && price <= upperBound)
                .toList();

        // Handle cases with no valid prices after filtering
        if (filteredPrices.isEmpty()) return 0.0;

        // Calculate and return the average of filtered prices
        return filteredPrices.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    private static double calculatePercentile(List<Double> sortedPrices, double percentile) {
        int index = (int) Math.ceil(percentile / 100.0 * sortedPrices.size()) - 1;
        return sortedPrices.get(Math.max(0, Math.min(index, sortedPrices.size() - 1)));
    }

    private int getHighestRecentSalePrice(JsonArray recentHistory) {
        return recentHistory.asList().stream()
                .map(JsonElement::getAsJsonObject) // Convert each element to a JsonObject
                .map(sale -> sale.get("pricePerUnit").getAsInt()) // Extract pricePerUnit
                .max(Comparator.naturalOrder()) // Find the maximum price
                .orElse(0); // Return 0 if the list is empty
    }

    private double averageDailySales(JsonArray recentHistory) {
        if (recentHistory.isEmpty()) {
            return 0; // No sales
        }

        // Group sales by day and sum the quantities
        Map<LocalDate, Integer> salesByDay = recentHistory.asList().stream()
                .map(JsonElement::getAsJsonObject) // Convert to JsonObject
                .collect(Collectors.groupingBy(
                        sale -> Instant.ofEpochSecond(sale.get("timestamp").getAsLong()) // Convert timestamp to Instant
                                .atZone(ZoneId.systemDefault()) // Convert to system default time zone
                                .toLocalDate(), // Extract LocalDate
                        Collectors.summingInt(sale -> sale.get("quantity").getAsInt()) // Sum quantities for each day
                ));

        // Determine the range of dates
        LocalDate minDate = salesByDay.keySet().stream().min(LocalDate::compareTo).orElseThrow();
        LocalDate maxDate = salesByDay.keySet().stream().max(LocalDate::compareTo).orElseThrow();

        // Fill in missing days with zero sales
        long totalDays = ChronoUnit.DAYS.between(minDate, maxDate) + 1; // Inclusive range
        int totalSales = 0;
        for (LocalDate date = minDate; !date.isAfter(maxDate); date = date.plusDays(1)) {
            totalSales += salesByDay.getOrDefault(date, 0);
        }

        // Calculate and return the average
        return (double) totalSales / totalDays;
    }

    private List<RetainerData> findSellers(JsonArray listings) {
        Set<String> seenIds = new HashSet<>();
        return listings.asList().stream()
                .map(jsonElement -> {
                    JsonObject jsonObject = jsonElement.getAsJsonObject();
                    return new RetainerData(
                            jsonObject.get("retainerID").getAsString(),
                            jsonObject.get("retainerName").getAsString()
                    );
                })
//                .filter(retainerData -> seenIds.add(retainerData.retainerID())) // Ensure uniqueness
                .collect(Collectors.toList());
    }
}
