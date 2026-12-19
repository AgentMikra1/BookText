package org.bukkit.event.inventory;
public abstract class InventoryInteractEvent extends InventoryEvent implements org.bukkit.event.Cancellable {
    public org.bukkit.entity.HumanEntity getWhoClicked() { throw new UnsupportedOperationException(); }
    public boolean isCancelled() { throw new UnsupportedOperationException(); }
    public void setCancelled(boolean cancel) { }
}
