package org.example.data;

import gg.xp.xivapi.annotations.*;
import gg.xp.xivapi.clienttypes.*;

@XivApiSheet("GilShopItem")
// You MUST extend XivApiObject for your top-level model and any nested row objects
public interface XivShopItem extends XivApiObject {
    XivApiItem getItem();
}
