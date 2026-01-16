package org.example;

import com.google.gson.*;
import gg.xp.xivapi.*;
import gg.xp.xivapi.pagination.*;
import org.apache.hc.core5.net.*;
import org.example.data.*;

import java.io.*;
import java.net.*;
import java.util.*;

public class XIVApi {
    public static List<XivApiItem> getCraftableItems(){
        try(var client = new XivApiClient()){
            XivApiPaginator<XivApiRecipe> item = client.getListIterator(XivApiRecipe.class, ListOptions.newBuilder().perPage(Integer.MAX_VALUE).build());
            return new ArrayList<>(item.stream().map(XivApiRecipe::getItemResult).toList());
        } catch(Exception ignored){
            return new ArrayList<>();
        }
    }
    public static List<XivApiItem> getVendorItems(){
        try(var client = new XivApiClient()){
            XivApiPaginator<XivShopItem> item = client.getListIterator(XivShopItem.class, ListOptions.newBuilder().perPage(Integer.MAX_VALUE).build());
            return new ArrayList<>(item.stream().map(XivShopItem::getItem).toList());
        } catch(Exception ignored){
            return new ArrayList<>();
        }
    }
}
