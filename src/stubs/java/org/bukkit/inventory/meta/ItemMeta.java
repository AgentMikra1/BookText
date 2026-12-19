package org.bukkit.inventory.meta;
public interface ItemMeta extends org.bukkit.persistence.PersistentDataHolder {
    void displayName(net.kyori.adventure.text.Component name);
    void lore(java.util.List<? extends net.kyori.adventure.text.Component> lore);
    void setEnchantmentGlintOverride(Boolean override);
}
