package org.bukkit.persistence;
public interface PersistentDataContainer {
    <P, C> void set(org.bukkit.NamespacedKey key, PersistentDataType<P, C> type, C value);
    <P, C> C get(org.bukkit.NamespacedKey key, PersistentDataType<P, C> type);
    void remove(org.bukkit.NamespacedKey key);
}
