package dev.mikra.booktext;

import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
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
import org.bukkit.inventory.meta.WritableBookMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BookTextPlugin extends JavaPlugin implements CommandExecutor {
    private NamespacedKey styleKey, originalAuthorKey, editTitleKey, editAuthorKey;
    /** Players we're waiting on to type a new author name in chat, and which hand the book is in. */
    final Map<UUID, EquipmentSlot> pendingAuthor = new ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        styleKey = new NamespacedKey(this, "style");
        originalAuthorKey = new NamespacedKey(this, "original_author");
        editTitleKey = new NamespacedKey(this, "edit_title");
        editAuthorKey = new NamespacedKey(this, "edit_author");
        Bukkit.getPluginManager().registerEvents(new BookListener(this), this);
        PluginCommand cmd = getCommand("booktext");
        if (cmd != null) cmd.setExecutor(this);
    }

    // ---------- book helpers ----------
    public static boolean isWrittenBook(ItemStack item) { return item != null && item.getType() == Material.WRITTEN_BOOK; }

    public ItemStack bookIn(Player p, EquipmentSlot hand) {
        return hand == EquipmentSlot.OFF_HAND ? p.getInventory().getItemInOffHand() : p.getInventory().getItemInMainHand();
    }

    private void putInHand(Player p, EquipmentSlot hand, ItemStack item) {
        if (hand == EquipmentSlot.OFF_HAND) p.getInventory().setItemInOffHand(item); else p.getInventory().setItemInMainHand(item);
    }

    /** Which hand holds a written book (main hand first), or null. */
    public EquipmentSlot findBookHand(Player p) {
        if (isWrittenBook(p.getInventory().getItemInMainHand())) return EquipmentSlot.HAND;
        if (isWrittenBook(p.getInventory().getItemInOffHand())) return EquipmentSlot.OFF_HAND;
        return null;
    }

    public int pageCount(ItemStack book) {
        return isWrittenBook(book) && book.getItemMeta() instanceof BookMeta meta ? Math.max(1, ((Book) meta).pages().size()) : 1;
    }

    public BookData readData(ItemStack book) {
        boolean defButton = getConfig().getBoolean("button.default-visible", true);
        ItemMeta meta = book.getItemMeta();
        String raw = meta == null ? null : meta.getPersistentDataContainer().get(styleKey, PersistentDataType.STRING);
        return BookData.parse(raw, defButton, pageCount(book));
    }

    public void writeData(Player p, EquipmentSlot hand, BookData data) {
        ItemStack book = bookIn(p, hand);
        if (!isWrittenBook(book)) return;
        ItemMeta meta = book.getItemMeta();
        if (meta == null) return;
        meta.getPersistentDataContainer().set(styleKey, PersistentDataType.STRING, data.serialize());
        book.setItemMeta(meta);
        putInHand(p, hand, book);
    }

    /** Opens the held book with each page's styles applied, plus a "Customize Text" line on every page unless hidden. */
    public void openStyledBook(Player p, EquipmentSlot hand) {
        ItemStack item = bookIn(p, hand);
        if (!isWrittenBook(item) || !(item.getItemMeta() instanceof BookMeta meta)) return;
        Book src = meta;
        BookData data = readData(item);
        boolean button = data.showButton && p.hasPermission("booktext.use");
        String buttonText = getConfig().getString("button.text", "✎ Customize Text");

        List<Component> pages = new ArrayList<>(src.pages());
        if (pages.isEmpty()) pages.add(Component.empty());
        for (int i = 0; i < pages.size(); i++) {
            Component page = data.page(i).apply(pages.get(i));
            if (button) {
                Component line = Component.text(buttonText, NamedTextColor.DARK_PURPLE)
                        .decorate(TextDecoration.UNDERLINED)
                        .clickEvent(ClickEvent.runCommand("/booktext gui " + (i + 1)))
                        .hoverEvent(HoverEvent.showText(Component.text("Customize page " + (i + 1), NamedTextColor.GRAY)));
                page = Component.empty().append(line).append(Component.newline()).append(page);
            }
            pages.set(i, page);
        }

        Component title = src.title() != null ? src.title() : Component.text("Book");
        Component author = src.author() != null ? src.author() : Component.text("");
        p.openBook(Book.book(title, author, pages));
    }

    public void openMenu(Player p, EquipmentSlot hand, int page) {
        int count = pageCount(bookIn(p, hand));
        new CustomizeMenu(this, p, hand, Math.max(0, Math.min(page, count - 1))).open();
    }

    // ---------- editing the text of a signed book ----------
    /** Turns the held signed book into a book & quill with the same text, remembering title, author and styles. */
    public void startEditing(Player p, EquipmentSlot hand) {
        ItemStack book = bookIn(p, hand);
        if (!isWrittenBook(book) || !(book.getItemMeta() instanceof BookMeta meta)) return;
        List<String> plain = new ArrayList<>();
        for (Component c : ((Book) meta).pages()) plain.add(PlainTextComponentSerializer.plainText().serialize(c));
        if (plain.isEmpty()) plain.add("");

        ItemStack quill = new ItemStack(Material.WRITABLE_BOOK);
        WritableBookMeta qm = (WritableBookMeta) quill.getItemMeta();
        qm.setPages(plain);
        PersistentDataContainer from = meta.getPersistentDataContainer(), to = qm.getPersistentDataContainer();
        copy(from, to, styleKey); copy(from, to, originalAuthorKey);
        to.set(editTitleKey, PersistentDataType.STRING, meta.getTitle() == null ? "Book" : meta.getTitle());
        to.set(editAuthorKey, PersistentDataType.STRING, meta.getAuthor() == null ? "" : meta.getAuthor());
        quill.setItemMeta(qm);
        putInHand(p, hand, quill);

        p.sendMessage(Component.text("Book unlocked for editing. ", NamedTextColor.GREEN)
                .append(Component.text("Right-click it, change the text, then click ", NamedTextColor.GRAY))
                .append(Component.text("Done", NamedTextColor.WHITE))
                .append(Component.text(". It signs itself again with the same title, author and styles.", NamedTextColor.GRAY)));
    }

    public boolean isBeingEdited(ItemStack item) {
        return item != null && item.getType() == Material.WRITABLE_BOOK && item.getItemMeta() != null
                && item.getItemMeta().getPersistentDataContainer().get(editTitleKey, PersistentDataType.STRING) != null;
    }

    /** Called one tick after the player clicked Done (or Sign) on a book that BookText unlocked. */
    void finishEditing(Player p, int slot, List<String> pages, String signedTitle) {
        ItemStack quill = slot < 0 ? p.getInventory().getItemInOffHand() : p.getInventory().getItem(slot);
        if (quill == null || quill.getItemMeta() == null) return;
        PersistentDataContainer from = quill.getItemMeta().getPersistentDataContainer();
        String title = signedTitle != null && !signedTitle.isBlank() ? signedTitle : from.get(editTitleKey, PersistentDataType.STRING);
        String author = from.get(editAuthorKey, PersistentDataType.STRING);
        if (title == null) return;

        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta bm = (BookMeta) book.getItemMeta();
        bm.setTitle(title.length() > 32 ? title.substring(0, 32) : title);
        bm.setAuthor(author == null ? "" : author);
        bm.setPages(pages.isEmpty() ? List.of("") : pages);
        PersistentDataContainer to = bm.getPersistentDataContainer();
        copy(from, to, styleKey); copy(from, to, originalAuthorKey);
        book.setItemMeta(bm);
        if (slot < 0) p.getInventory().setItemInOffHand(book); else p.getInventory().setItem(slot, book);
        p.sendMessage(Component.text("Book signed again with your changes.", NamedTextColor.GREEN));
    }

    private static void copy(PersistentDataContainer from, PersistentDataContainer to, NamespacedKey key) {
        String v = from.get(key, PersistentDataType.STRING);
        if (v != null) to.set(key, PersistentDataType.STRING, v);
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
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String original = pdc.get(originalAuthorKey, PersistentDataType.STRING);
        if (name == null) {
            if (original != null) { meta.setAuthor(original); pdc.remove(originalAuthorKey); }
        } else {
            if (original == null) pdc.set(originalAuthorKey, PersistentDataType.STRING, meta.getAuthor() == null ? "" : meta.getAuthor());
            meta.setAuthor(name);
        }
        book.setItemMeta(meta);
        putInHand(p, hand, book);
        return meta.getAuthor();
    }

    public void askForAuthor(Player p, EquipmentSlot hand, int page) {
        pendingAuthor.put(p.getUniqueId(), hand);
        pendingAuthorPage.put(p.getUniqueId(), page);
        p.sendMessage(Component.text("Type the new signer name in chat. ", NamedTextColor.GOLD)
                .append(Component.text("'reset' = original signer, 'cancel' = stop.", NamedTextColor.GRAY)));
    }
    final Map<UUID, Integer> pendingAuthorPage = new ConcurrentHashMap<>();

    /** Called on the main thread with what the player typed after clicking "Change Signed Author". */
    void finishAuthorInput(Player p, EquipmentSlot hand, String typed) {
        Integer pg = pendingAuthorPage.remove(p.getUniqueId());
        int page = pg == null ? 0 : pg;
        typed = typed.trim();
        if (typed.equalsIgnoreCase("cancel")) { p.sendMessage(Component.text("Author change cancelled.", NamedTextColor.GRAY)); openMenu(p, hand, page); return; }
        if (!isWrittenBook(bookIn(p, hand))) { p.sendMessage(Component.text("You're not holding the book anymore.", NamedTextColor.RED)); return; }
        applyAuthor(p, hand, typed.equalsIgnoreCase("reset") ? null : typed);
        openMenu(p, hand, page);
    }

    private void applyAuthor(Player p, EquipmentSlot hand, String name) {
        if (name != null && (name.isEmpty() || name.length() > 64)) {
            p.sendMessage(Component.text("Name must be 1-64 characters.", NamedTextColor.RED)); return;
        }
        String now = setAuthor(p, hand, name);
        p.sendMessage(Component.text("Book is now signed by: ", NamedTextColor.GREEN).append(Component.text(String.valueOf(now), NamedTextColor.WHITE)));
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
                BookData d = readData(bookIn(p, hand)); d.clearPages(); writeData(p, hand, d);
                p.sendMessage(Component.text("All pages reset to normal text.", NamedTextColor.GREEN));
            }
            case "open" -> openStyledBook(p, hand);
            case "edit" -> startEditing(p, hand);
            case "button" -> {
                BookData d = readData(bookIn(p, hand));
                d.showButton = args.length > 1 ? args[1].equalsIgnoreCase("on") || args[1].equalsIgnoreCase("show") : !d.showButton;
                writeData(p, hand, d);
                p.sendMessage(Component.text(d.showButton ? "Customize line shown." : "Customize line hidden: the book looks normal now. Sneak + right-click to customize.", NamedTextColor.GREEN));
            }
            case "author" -> {
                if (args.length < 2) { askForAuthor(p, hand, 0); return true; }
                String name = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                applyAuthor(p, hand, name.equalsIgnoreCase("reset") ? null : name);
            }
            default -> {
                int page = 0;
                if (args.length > 1) { try { page = Integer.parseInt(args[1]) - 1; } catch (NumberFormatException ignored) { } }
                openMenu(p, hand, page);
            }
        }
        return true;
    }
}
