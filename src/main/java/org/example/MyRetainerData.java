package org.example;

import com.fasterxml.jackson.core.type.*;
import com.fasterxml.jackson.core.util.*;
import com.fasterxml.jackson.databind.*;
import com.opencsv.*;
import com.opencsv.exceptions.*;
import org.example.data.*;

import java.io.*;
import java.util.*;
import java.util.stream.*;

public class MyRetainerData {
    public static File file = new File("C:\\Users\\Stijn\\Desktop\\ff14 sales\\Current Sales.csv");
    public static int ITEMS_TO_STOCK = 160;

    public static List<RetainerDataRecord> retainerData = new ArrayList<>();

    public static Collection<String> getAllItems() {
        return retainerData.stream().flatMap(retainerDataRecord -> retainerDataRecord.items.stream()).collect(Collectors.toSet());
    }

    public record RetainerDataRecord(String name, Set<String> items){

    }
    /**
     * Total missing slots across all retainers (20 max per retainer)
     */
    public static int getRequiredNumberOfItems() {
        int required = 0;
        for (RetainerDataRecord r : retainerData) {
//            if (r.name.equalsIgnoreCase("Adaliene")) continue;

            required += Math.max(0, 20 - r.items().size());
        }
        return Math.min(required, ITEMS_TO_STOCK);
    }

    public static void readFromFile() {
        Map<String, Set<String>> itemsByRetainer = new LinkedHashMap<>();

        try (CSVReader reader = new CSVReader(new FileReader(file))) {
            String[] row;

            // skip header
            reader.readNext();

            while ((row = reader.readNext()) != null) {
                if (row.length <= 5) {
                    continue;
                }

                String itemName = row[1].trim();     // Name column
                String retainerName = row[5].trim(); // Retainer column

                if (itemName.isEmpty() || retainerName.isEmpty()) {
                    continue;
                }

                itemsByRetainer
                        .computeIfAbsent(retainerName, k -> new HashSet<>())
                        .add(itemName);
            }

        } catch (IOException | CsvValidationException e) {
            throw new RuntimeException("Failed to read CSV file", e);
        }

        retainerData.clear();
        for (var entry : itemsByRetainer.entrySet()) {
            retainerData.add(
                    new RetainerDataRecord(entry.getKey(), entry.getValue())
            );
        }
    }
}


