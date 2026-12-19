package dev.mikra.booktext;

import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BookTextPlugin extends JavaPlugin implements CommandExecutor {
    private NamespacedKey styleKey;
    private NamespacedKey originalAuthorKey;
    /** Players we're waiting on to type a new author name in chat, and which hand the book is in. */
    final Map<UUID, EquipmentSlot> pendingAuthor = new ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        styleKey = new NamespacedKey(this, "style");
        originalAuthorKey = new NamespacedKey(this, "original_author");
        Bukkit.getPluginManager().registerEvents(new BookListener(this), this);
        PluginCommand cmd = getCommand("booktext");
        if (cmd != null) cmd.setExecutor(this);
    }

    // ---------- book helpers ----------
    public static boolean isWrittenBook(ItemStack item) { return item != null && item.getType() == Material.WRITTEN_BOOK; }

    public ItemStack bookIn(Player p, EquipmentSlot hand) {
        return hand == EquipmentSlot.OFF_HAND ? p.getInventory().getItemInOffHand() : p.getInventory().getItemInMainHand();
    }

    /** Which hand holds a written book (main hand first), or null. */
    public EquipmentSlot findBookHand(Player p) {
        if (isWrittenBook(p.getInventory().getItemInMainHand())) return EquipmentSlot.HAND;
        if (isWrittenBook(p.getInventory().getItemInOffHand())) return EquipmentSlot.OFF_HAND;
        return null;
    }

    public BookStyle readStyle(ItemStack book) {
        boolean defButton = getConfig().getBoolean("button.default-visible", true);
        ItemMeta meta = book.getItemMeta();
        if (meta == null) return BookStyle.parse(null, defButton);
        return BookStyle.parse(meta.getPersistentDataContainer().get(styleKey, PersistentDataType.STRING), defButton);
    }

    public void writeStyle(Player p, EquipmentSlot hand, BookStyle style) {
        ItemStack book = bookIn(p, hand);
        if (!isWrittenBook(book)) return;
        ItemMeta meta = book.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(styleKey, PersistentDataType.STRING, style.serialize());
        book.setItemMeta(meta);
        if (hand == EquipmentSlot.OFF_HAND) p.getInventory().setItemInOffHand(book); else p.getInventory().setItemInMainHand(book);
    }

    /** Opens the held book with its checked styles applied, plus the "Customize Text" button. */
    public void openStyledBook(Player p, EquipmentSlot hand) {
        ItemStack item = bookIn(p, hand);
        if (!isWrittenBook(item) || !(item.getItemMeta() instanceof BookMeta meta)) return;
        Book src = meta;
        BookStyle style = readStyle(item);

        List<Component> pages = new ArrayList<>();
        for (Component page : src.pages()) pages.add(style.apply(page));
        if (pages.isEmpty()) pages.add(Component.empty());

        if (style.showButton && p.hasPermission("booktext.use")) {
            Component button = Component.text(getConfig().getString("button.text", "✎ Customize Text"), NamedTextColor.DARK_PURPLE)
                    .decorate(TextDecoration.UNDERLINED)
                    .clickEvent(ClickEvent.runCommand("/booktext gui"))
                    .hoverEvent(HoverEvent.showText(Component.text("Change color, animation, font and more", NamedTextColor.GRAY)));
            pages.set(0, Component.empty().append(button).append(Component.newline()).append(pages.get(0)));
        }

        Component title = src.title() != null ? src.title() : Component.text("Book");
        Component author = src.author() != null ? src.author() : Component.text("");
        p.openBook(Book.book(title, author, pages));
    }

    // ---------- author ----------
    public String currentAuthor(ItemStack book) {
        if (isWrittenBook(book) && book.getItemMeta() instanceof BookMeta meta && meta.getAuthor() != null) return meta.getAuthor();
        return "(none)";
    }

    /** Changes who the book says signed it. name == null restores the original signer. Returns the name now shown. */
    public String setAuthor(Player p, EquipmentSlot hand, String name) {
        ItemStack book = bookIn(p, hand);
        if (!isWrittenBook(book) || !(book.getItemMeta() instanceof BookMeta meta)) return null;
        var pdc = meta.getPersistentDataContainer();
        String original = pdc.get(originalAuthorKey, PersistentDataType.STRING);
        if (name == null) {
            if (original != null) { meta.setAuthor(original); pdc.remove(originalAuthorKey); }
        } else {
            if (original == null) pdc.set(originalAuthorKey, PersistentDataType.STRING, meta.getAuthor() == null ? "" : meta.getAuthor());
            meta.setAuthor(name);
        }
        book.setItemMeta(meta);
        if (hand == EquipmentSlot.OFF_HAND) p.getInventory().setItemInOffHand(book); else p.getInventory().setItemInMainHand(book);
        return meta.getAuthor();
    }

    public void askForAuthor(Player p, EquipmentSlot hand) {
        pendingAuthor.put(p.getUniqueId(), hand);
        p.sendMessage(Component.text("Type the new signer name in chat. ", NamedTextColor.GOLD)
                .append(Component.text("'reset' = original signer, 'cancel' = stop.", NamedTextColor.GRAY)));
    }

    /** Called on the main thread with what the player typed after clicking "Change Signed Author". */
    void finishAuthorInput(Player p, EquipmentSlot hand, String typed) {
        typed = typed.trim();
        if (typed.equalsIgnoreCase("cancel")) { p.sendMessage(Component.text("Author change cancelled.", NamedTextColor.GRAY)); openMenu(p, hand); return; }
        if (!isWrittenBook(bookIn(p, hand))) { p.sendMessage(Component.text("You're not holding the book anymore.", NamedTextColor.RED)); return; }
        applyAuthor(p, hand, typed.equalsIgnoreCase("reset") ? null : typed);
        openMenu(p, hand);
    }

    private void applyAuthor(Player p, EquipmentSlot hand, String name) {
        if (name != null && (name.isEmpty() || name.length() > 64)) {
            p.sendMessage(Component.text("Name must be 1-64 characters.", NamedTextColor.RED)); return;
        }
        String now = setAuthor(p, hand, name);
        p.sendMessage(Component.text("Book is now signed by: ", NamedTextColor.GREEN).append(Component.text(String.valueOf(now), NamedTextColor.WHITE)));
    }

    public void openMenu(Player p, EquipmentSlot hand) {
        new CustomizeMenu(this, p, hand).open();
    }

    // ---------- command ----------
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "gui" : args[0].toLowerCase();
        if (sub.equals("reload")) {
            if (!sender.hasPermission("booktext.reload")) { sender.sendMessage(Component.text("No permission.", NamedTextColor.RED)); return true; }
            reloadConfig();
            sender.sendMessage(Component.text("BookText config reloaded.", NamedTextColor.GREEN));
            return true;
        }
        if (!(sender instanceof Player p)) { sender.sendMessage(Component.text("Players only.")); return true; }
        if (!p.hasPermission("booktext.use")) { p.sendMessage(Component.text("No permission.", NamedTextColor.RED)); return true; }
        EquipmentSlot hand = findBookHand(p);
        if (hand == null) { p.sendMessage(Component.text("Hold a written (signed) book first.", NamedTextColor.RED)); return true; }
        switch (sub) {
            case "reset" -> {
                BookStyle fresh = BookStyle.parse(null, getConfig().getBoolean("button.default-visible", true));
                writeStyle(p, hand, fresh);
                p.sendMessage(Component.text("Book text reset to normal.", NamedTextColor.GREEN));
            }
            case "open" -> openStyledBook(p, hand);
            case "author" -> {
                if (args.length < 2) { askForAuthor(p, hand); return true; }
                String name = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                applyAuthor(p, hand, name.equalsIgnoreCase("reset") ? null : name);
            }
            default -> openMenu(p, hand);
        }
        return true;
    }
}
