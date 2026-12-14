package com.i12.immersiveatomics.items;

import com.i12.immersiveatomics.neoforgeImmersiveAtomics121x;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItem {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(neoforgeImmersiveAtomics121x.MODID);

    public static final DeferredItem<Item> COREMEMORY = ITEMS.register("core_memory",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> BORATEDSTEELPALTE = ITEMS.register("borated_steel_plate",
            () -> new Item(new Item.Properties()));

    public static final DeferredItem<Item> ASSEMBLYJIGELECTRONIC = ITEMS.register("assembly_jig_electronics",
            () -> new Item(new Item.Properties()));

    public static void register(IEventBus eventBus){
        ITEMS.register(eventBus);
    }
}
