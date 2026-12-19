package org.bukkit.inventory.meta;
public interface BookMeta extends WritableBookMeta, net.kyori.adventure.inventory.Book {
    String getAuthor();
    void setAuthor(String author);
    String getTitle();
    boolean setTitle(String title);
}
