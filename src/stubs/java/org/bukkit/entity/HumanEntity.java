package org.bukkit.entity;
public interface HumanEntity {
    org.bukkit.inventory.PlayerInventory getInventory();
    org.bukkit.inventory.InventoryView openInventory(org.bukkit.inventory.Inventory inventory);
    void closeInventory();
}
