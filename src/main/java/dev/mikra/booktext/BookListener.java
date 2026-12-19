package dev.mikra.booktext;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerEditBookEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class BookListener implements Listener {
    private final BookTextPlugin plugin;
    BookListener(BookTextPlugin plugin) { this.plugin = plugin; }

    /** Right-click a written book: open our styled copy (with the button). Sneak + right-click: open the menu. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!BookTextPlugin.isWrittenBook(e.getItem())) return;
        if (e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null && e.getClickedBlock().getType() == Material.LECTERN) return;
        Player p = e.getPlayer();
        EquipmentSlot hand = e.getHand() == EquipmentSlot.OFF_HAND ? EquipmentSlot.OFF_HAND : EquipmentSlot.HAND;
        e.setCancelled(true);
        if (p.isSneaking() && p.hasPermission("booktext.use") && plugin.getConfig().getBoolean("open-menu-on-sneak-click", true)) {
            plugin.openMenu(p, hand, 0);
        } else {
            plugin.openStyledBook(p, hand);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof CustomizeMenu menu)) return;
        e.setCancelled(true);
        if (e.getRawSlot() >= 0 && e.getRawSlot() < 54) menu.click(e.getRawSlot());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof CustomizeMenu) e.setCancelled(true);
    }

    /** A book BookText unlocked for editing: when the player clicks Done (or Sign), turn it back into the signed book. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEditBook(PlayerEditBookEvent e) {
        Player p = e.getPlayer();
        int slot = e.getSlot();
        if (!plugin.isBeingEdited(slot < 0 ? p.getInventory().getItemInOffHand() : p.getInventory().getItem(slot))) return;
        List<String> pages = new ArrayList<>(e.getNewBookMeta().getPages());
        String signedTitle = e.isSigning() ? e.getNewBookMeta().getTitle() : null;
        Bukkit.getScheduler().runTask(plugin, () -> plugin.finishEditing(p, slot, pages, signedTitle));
    }

    /** Captures the new author name after "Change Signed Author" was clicked. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent e) {
        Player p = e.getPlayer();
        EquipmentSlot hand = plugin.pendingAuthor.remove(p.getUniqueId());
        if (hand == null) return;
        e.setCancelled(true);
        String typed = PlainTextComponentSerializer.plainText().serialize(e.message());
        Bukkit.getScheduler().runTask(plugin, () -> plugin.finishAuthorInput(p, hand, typed));
    }

    /** Optional: send the BookText resource pack on join (off by default — see config.yml). */
    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        if (!plugin.getConfig().getBoolean("resource-pack.send-on-join", false)) return;
        String url = plugin.getConfig().getString("resource-pack.url", "");
        if (url == null || url.isBlank()) return;
        String sha1 = plugin.getConfig().getString("resource-pack.sha1", "");
        ResourcePackInfo info = ResourcePackInfo.resourcePackInfo(
                UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8)), URI.create(url), sha1 == null ? "" : sha1);
        e.getPlayer().sendResourcePacks(ResourcePackRequest.resourcePackRequest()
                .packs(info)
                .required(plugin.getConfig().getBoolean("resource-pack.required", false))
                .prompt(Component.text(plugin.getConfig().getString("resource-pack.prompt", "BookText fonts & animations")))
                .build());
    }
}
