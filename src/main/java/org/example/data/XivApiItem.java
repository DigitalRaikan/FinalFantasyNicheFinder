package org.example.data;

import gg.xp.xivapi.annotations.*;
import gg.xp.xivapi.clienttypes.*;

// This annotation controls what sheet to pull from. If not overridden, defaults to the name of the interface.
@XivApiSheet("Item")
// You MUST extend XivApiObject for your top-level model and any nested row objects
public interface XivApiItem extends XivApiObject {
    // Based on the method name, this will pull from the 'Name' field on the response.
    String getName();
    @EmptyStringNull
    XivClassJob getClassJobUse();
    @EmptyStringNull
    XivClassJobCategory getClassJobCategory();

    @XivApiRaw
    int getLevelItem();

    // What a shop asks for it, if one sells it.
    int getPriceMid();

    XivApiItemUICategory getItemUICategory();
    XivApiItemSearchCategory getItemSearchCategory();

    default Item asItem(){
        var item = new Item();
        item.setItemName(this.getName());
        item.setItemId(getRowId());
        return item;
    }
}
