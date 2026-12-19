package org.bukkit.event.player;
public class PlayerEditBookEvent extends PlayerEvent implements org.bukkit.event.Cancellable {
    public org.bukkit.inventory.meta.BookMeta getNewBookMeta() { throw new UnsupportedOperationException(); }
    public int getSlot() { throw new UnsupportedOperationException(); }
    public boolean isSigning() { throw new UnsupportedOperationException(); }
    public boolean isCancelled() { throw new UnsupportedOperationException(); }
    public void setCancelled(boolean cancel) { }
}
