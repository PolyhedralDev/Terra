package com.dfsek.terra.minestom.item;

import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.item.Material;
import net.minestom.server.registry.DynamicRegistry;
import net.minestom.server.registry.Registry;

import java.util.Objects;

import com.dfsek.terra.api.inventory.ItemStack;
import com.dfsek.terra.api.inventory.item.Enchantment;

public class MinestomEnchantment implements Enchantment {
    private final net.minestom.server.item.enchant.Enchantment delegate;
    private final String id;

    public MinestomEnchantment(net.minestom.server.item.enchant.Enchantment delegate) {
        this.delegate = delegate;

        DynamicRegistry<net.minestom.server.item.enchant.Enchantment> registry =
            MinecraftServer.getEnchantmentRegistry();

        this.id = Objects.requireNonNull(registry.getKey(delegate)).toString();
    }

    public MinestomEnchantment(String id) {
        Key key = Key.key(id);
        this.delegate = MinecraftServer.getEnchantmentRegistry().get(key);
        this.id = id;
    }

    @Override
    public boolean canEnchantItem(ItemStack itemStack) {
        Material material = (Material) itemStack.getType().getHandle();
        Registry<Material> registry = Material.staticRegistry();

        for (var holder : delegate.supportedItems().resolve(registry)) {
            if (Objects.equals(holder.resolve(registry), material)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean conflictsWith(Enchantment other) {
        var otherDelegate = ((MinestomEnchantment) other).delegate;

        DynamicRegistry<net.minestom.server.item.enchant.Enchantment> registry =
            MinecraftServer.getEnchantmentRegistry();

        for (var holder : delegate.exclusiveSet().resolve(registry)) {
            if (Objects.equals(holder.resolve(registry), otherDelegate)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public String getID() {
        return id;
    }

    @Override
    public int getMaxLevel() {
        return delegate.maxLevel();
    }

    @Override
    public net.minestom.server.item.enchant.Enchantment getHandle() {
        return delegate;
    }
}