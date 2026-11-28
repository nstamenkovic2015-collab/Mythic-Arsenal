package com.mythicarsenal;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;

import java.util.function.Function;

public final class ModItems {

    private ModItems() {}

    public static <T extends Item> T register(String name, Function<Item.Properties, T> factory, Item.Properties settings) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MythicArsenal.MOD_ID, name));
        T item = factory.apply(settings.setId(key));
        Registry.register(BuiltInRegistries.ITEM, key, item);
        return item;
    }

    public static final Item STORMBREAKER = register("stormbreaker", WeaponItem.Stormbreaker::new,
            new Item.Properties().sword(ToolMaterial.NETHERITE, 4.0f, -2.2f).rarity(Rarity.EPIC).fireResistant());

    public static final Item VOIDREAPER = register("voidreaper", WeaponItem.Voidreaper::new,
            new Item.Properties().sword(ToolMaterial.NETHERITE, 6.0f, -2.9f).rarity(Rarity.EPIC).fireResistant());

    public static final Item PHOENIX_EDGE = register("phoenix_edge", WeaponItem.PhoenixEdge::new,
            new Item.Properties().sword(ToolMaterial.NETHERITE, 5.0f, -2.5f).rarity(Rarity.EPIC).fireResistant());

    public static void initialize() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(group -> {
            group.accept(STORMBREAKER);
            group.accept(VOIDREAPER);
            group.accept(PHOENIX_EDGE);
        });
    }
}
