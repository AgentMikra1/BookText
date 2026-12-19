package org.bukkit.inventory.meta;
public interface BookMeta extends ItemMeta, net.kyori.adventure.inventory.Book {
    String getAuthor();
    void setAuthor(String author);
}
