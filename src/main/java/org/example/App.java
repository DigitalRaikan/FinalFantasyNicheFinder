package org.example;

import org.example.data.*;

import java.util.*;
import java.util.stream.*;

/**
 * Instructions:
 *  Make sure the current-retainer-inventory.json file is up to date.
 *  Then run the App
 */
public class App 
{
    static List<String> unwantedCategories = new ArrayList<>(List.of(SearchCategories.CATALYSTS, SearchCategories.REAGENTS, SearchCategories.MEDICINE,
    SearchCategories.MEALS, SearchCategories.METAL, SearchCategories.CLOTH,
    SearchCategories.LUMBER, SearchCategories.LEATHER, SearchCategories.INGREDIENTS)).stream().map(en->en.name().toLowerCase()).toList();

    public static void main(String[] args) {
        MyRetainerData.readFromFile();
        var rankedItems = getItems();

        System.out.println("Found " + rankedItems.size() + " items.");

        int requiredNumberOfItems = MyRetainerData.getRequiredNumberOfItems();
        System.out.println("Need " + requiredNumberOfItems + " items to fill retainers.");

        List<Item> usableRankedItems = rankedItems.subList(
                0,
                Math.min(requiredNumberOfItems, rankedItems.size())
        );

        createListForTopItems(usableRankedItems);
    }

    private static List<Item> getItems() {
        List<XivApiItem> craftableItems = XIVApi.getCraftableItems();
        var xivItems = craftableItems.stream()
                .filter(xivApiItem -> !xivApiItem.getName().isBlank())
                .toList();

        var xivShopItems = XIVApi.getVendorItems().stream()
                .map(XivApiItem::getName)
                .filter(name -> !name.isBlank()).toList();

//        Set<String> allJobs = xivItems.stream().map(xivApiItem -> xivApiItem.getClassJobUse().getName()).collect(Collectors.toSet());
//        Set<String> allJobCategories = xivItems.stream().map(xivApiItem -> xivApiItem.getClassJobCategory().getName()).collect(Collectors.toSet());

        Map<Integer, Item> items = xivItems.stream()
                .filter(item -> xivShopItems.contains(item.getName()))
                .filter(App::matchesCategories)
                .filter(App::notACrafterItem)
                .filter(App::isOverLevel50)
                .map(XivApiItem::asItem)
                .collect(Collectors.toMap(Item::getItemId, item -> item,
                        (existing, replacement) -> replacement));
        var sa = new String[1];
        var s = "";
        UniversalisApi universalisApi = new UniversalisApi();

        // Use persistent cache
        var populatedItems = PersistentItemCache.getCachedPopulatedItems(items, universalisApi);

        var rankedItems = populatedItems.values().stream()
                .filter(item->!soldByMe(item))
                .filter(item -> item.getNumberOfSellers() < 4
                        && item.getCurrentAverageSalePrice() > 40000
                        && item.getLowestCurrentListing() > 20000
                        && item.getAverageDailySales() > .25
                )
                .sorted()
                .toList();
        return rankedItems;
    }

    private static boolean isOverLevel50(XivApiItem item) {
        var itemLevel = item.getLevelItem();
        return itemLevel >= 50;
    }

    private static void createListForTopItems(List<Item> rankedItems) {
        StringBuilder stringBuilder = new StringBuilder();
        for (var rankedItem : rankedItems ) {
            stringBuilder.append(rankedItem.getItemId()).append(",").append("null,1;");
        }
        var stringToEncode = removeLastChar(stringBuilder.toString());
        String base64Encoded = Base64.getEncoder().encodeToString(stringToEncode.getBytes());
        System.out.println("https://ffxivteamcraft.com/import/"+base64Encoded);
    }

    private static boolean matchesCategories(XivApiItem item) {
        var enumString = item.getItemSearchCategory().getName().toLowerCase().replaceAll(" ", "_").replaceAll("'", "").replaceAll("-","_");
        return !unwantedCategories.contains(enumString);
    }

    private static boolean notACrafterItem(XivApiItem item) {
        var classJobCategory = item.getClassJobCategory();
        if(classJobCategory == null || classJobCategory.getName()==null || classJobCategory.getName().isBlank()) return true;
        boolean isArtisanJob = false;
        if(classJobCategory.getName().startsWith("Disciple of")) {
            isArtisanJob = blockedJobCategories.contains(classJobCategory.getName());
        } else {
            isArtisanJob = Arrays.stream(classJobCategory.getName().split(" ")).anyMatch(blockedJobCategories::contains);
        }
        var isNotCrafterItem = /*!contains &&*/ !isArtisanJob;
        return isNotCrafterItem;
    }

    private static boolean soldByMe(Item item) {
        if(item.getSellers()==null) return false;
        return MyRetainerData.getAllItems().contains(item.getItemName());
//        return item.getSellers().stream()
//                .map(RetainerData::retainerName)
//                .anyMatch(
//                        myRetainers.stream().map(MyRetainerData.RetainerDataRecord::name)
//                                .toList()::contains);
    }

    public static String removeLastChar(String str) {
        return removeChars(str, 1);
    }

    public static String removeChars(String str, int numberOfCharactersToRemove) {
        if(str != null && !str.trim().isEmpty()) {
            return str.substring(0, str.length() - numberOfCharactersToRemove);
        }
        return "";
    }

    private static final List<String> blockedJobs = List.of(
            "carpenter",
            "miner",
            "fisher",
            "blacksmith",
            "botanist",
            "armorer",
            "culinarian",
            "goldsmith",
            "alchemist",
            "weaver",
            "leatherworker"
    );

    private static final List<String> blockedJobCategories = List.of(

            "Disciple of the Hand",
            "Disciple of the Land",

            "ALC",
            "GSM",
            "WVR",
            "LTW",
            "CRP",
            "ARM",
            "BSM",
            "CUL",

            "MIN",
            "BTN",
            "FSH"
    );
}
