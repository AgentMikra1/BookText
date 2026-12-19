package org.bukkit.event.player;
public class PlayerInteractEvent extends PlayerEvent implements org.bukkit.event.Cancellable {
    public org.bukkit.event.block.Action getAction() { throw new UnsupportedOperationException(); }
    public org.bukkit.inventory.ItemStack getItem() { throw new UnsupportedOperationException(); }
    public org.bukkit.inventory.EquipmentSlot getHand() { throw new UnsupportedOperationException(); }
    public org.bukkit.block.Block getClickedBlock() { throw new UnsupportedOperationException(); }
    public boolean isCancelled() { throw new UnsupportedOperationException(); }
    public void setCancelled(boolean cancel) { }
}
