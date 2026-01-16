package org.example;

import com.fasterxml.jackson.core.type.*;
import com.fasterxml.jackson.core.util.*;
import com.fasterxml.jackson.databind.*;

import java.io.*;
import java.util.*;
import java.util.stream.*;

public class MyRetainerData {
    public static File file = new File("C:\\Users\\Stijn\\Desktop\\FinalFantasyNichFinder\\current-retainer-inventory.json");
    public static int ITEMS_TO_STOCK = 160;

    public static RetainerDataRecord retainerData;

    public static int getRequiredNumberOfItems() {
        return ITEMS_TO_STOCK - retainerData.items().size();
    }

    public record RetainerDataRecord(Set<String> items){

    }

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    public static void readFromFile() {
        List<String> jsonList;
        try {
            jsonList = MAPPER.readValue(
                    file,
                    new TypeReference<>() {
                    }
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        retainerData = new RetainerDataRecord(new HashSet<>(jsonList));
    }

    public static void writeToFile() {
        try {
            DefaultPrettyPrinter printer = new DefaultPrettyPrinter();
            printer.indentArraysWith(DefaultIndenter.SYSTEM_LINEFEED_INSTANCE);
            printer.indentObjectsWith(DefaultIndenter.SYSTEM_LINEFEED_INSTANCE);

            MAPPER.writer(printer).writeValue(file, retainerData.items.stream().sorted().toList());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}


