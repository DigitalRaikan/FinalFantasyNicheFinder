package org.example.data;

import gg.xp.xivapi.annotations.*;

import java.util.*;

public class Item implements Comparable<Item> {

    int itemId;
    String itemName;
    int numberOnTheMarket;
    List<RetainerData> sellers;
    double averageDailySales;
    int highestEverSalePrice;
    double currentAverageSalePrice;
    int lowestCurrentListing = 0;
    private int lowestCurrentHQListing;

    @Override
    public int compareTo(Item o) {
        final double SELLER_WEIGHT = 1;
        final double PRICE_WEIGHT = 0.2;
        final double AVERAGE_PRICE_WEIGHT = 0.2;
        final double DAILY_SALES_WEIGHT = 0.2;

        // Calculate the weighted score for "this" item
        double thisScore =
                SELLER_WEIGHT * (1.0 / (this.getNumberOfSellers() + 1))*1000 // Smaller number of sellers is better
//                        + PRICE_WEIGHT * this.getHighestPossiblePrice()
                        + AVERAGE_PRICE_WEIGHT * this.currentAverageSalePrice
                        + DAILY_SALES_WEIGHT * (this.averageDailySales*1000);

        // Calculate the weighted score for the other item
        double otherScore =
                SELLER_WEIGHT * (1.0 / (o.getNumberOfSellers() + 1))*1000 // Smaller number of sellers is better
//                        + PRICE_WEIGHT * o.getHighestPossiblePrice()
                        + AVERAGE_PRICE_WEIGHT * o.currentAverageSalePrice
                        + DAILY_SALES_WEIGHT * (o.averageDailySales*1000);

        // Compare the scores in descending order (higher score comes first)
        return Double.compare(otherScore, thisScore);
    }

    public int getHighestPossiblePrice() {
        return lowestCurrentListing > 0 ? lowestCurrentListing : highestEverSalePrice;
    }

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public int getNumberOnTheMarket() {
        return numberOnTheMarket;
    }

    public void setNumberOnTheMarket(int numberOnTheMarket) {
        this.numberOnTheMarket = numberOnTheMarket;
    }

    public double getAverageDailySales() {
        return averageDailySales;
    }

    public void setAverageDailySales(double numberSoldLastWeekly) {
        this.averageDailySales = numberSoldLastWeekly;
    }

    public int getHighestEverSalePrice() {
        return highestEverSalePrice;
    }

    public void setHighestEverSalePrice(int highestEverSalePrice) {
        this.highestEverSalePrice = highestEverSalePrice;
    }

    public int getLowestCurrentListing() {
        return lowestCurrentListing;
    }

    public void setLowestCurrentListing(int lowestCurrentListing) {
        this.lowestCurrentListing = lowestCurrentListing;
    }

    public void setLowestCurrentHQListing(int lowestCurrentHQListing) {
        this.lowestCurrentHQListing = lowestCurrentHQListing;
    }

    public int getLowestCurrentHQListing() {
        return lowestCurrentHQListing;
    }

    public int getNumberOfSellers() {
        if(sellers == null) return 0;
        return sellers.size();
    }

    public void setSellers(List<RetainerData> sellers) {
        this.sellers = sellers;
    }

    public double getCurrentAverageSalePrice() {
        return currentAverageSalePrice;
    }

    public void setCurrentAverageSalePrice(double currentAverageSalePrice) {
        this.currentAverageSalePrice = currentAverageSalePrice;
    }

    public List<RetainerData> getSellers() {
        return sellers;
    }
}
