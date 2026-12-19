package org.bukkit.inventory.meta;
public interface WritableBookMeta extends ItemMeta {
    java.util.List<String> getPages();
    void setPages(java.util.List<String> pages);
}
