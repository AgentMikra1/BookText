package dev.mikra.booktext;

import dev.mikra.booktext.StyleOptions.*;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * 6-row checkbox menu for ONE page of the book.
 * Row 1: colors  Row 2: animations  Row 3: fonts  Row 4: formatting  Row 5: page arrows  Row 6: controls
 * Colors, animations and fonts are "pick one" (checking one unchecks the others). Everything can be unchecked.
 */
public final class CustomizeMenu implements InventoryHolder {
    static final int ROW_COLOR = 0, ROW_ANIM = 9, ROW_FONT = 18, ROW_FORMAT = 27;
    static final int SLOT_PREV = 36, SLOT_PAGE = 40, SLOT_COPY_ALL = 42, SLOT_NEXT = 44;
    static final int SLOT_HIDE = 45, SLOT_AUTHOR = 46, SLOT_EDIT = 47, SLOT_RESET = 48, SLOT_DONE = 49, SLOT_SUMMARY = 51, SLOT_CLOSE = 53;

    private final BookTextPlugin plugin;
    private final Player player;
    private final EquipmentSlot hand;
    private final Inventory inv;
    private int page;

    CustomizeMenu(BookTextPlugin plugin, Player player, EquipmentSlot hand, int page) {
        this.plugin = plugin; this.player = player; this.hand = hand; this.page = page;
        this.inv = Bukkit.createInventory(this, 54, Component.text("Customize Text", NamedTextColor.DARK_PURPLE));
    }

    @Override public Inventory getInventory() { return inv; }

    void open() { render(); player.openInventory(inv); }

    private BookData data() { return plugin.readData(plugin.bookIn(player, hand)); }
    private int pages() { return plugin.pageCount(plugin.bookIn(player, hand)); }

    // ---------- clicks ----------
    void click(int slot) {
        if (!BookTextPlugin.isWrittenBook(plugin.bookIn(player, hand))) {
            player.closeInventory();
            player.sendMessage(Component.text("You're not holding the book anymore.", NamedTextColor.RED));
            return;
        }
        BookData d = data();
        BookStyle s = d.page(page);
        int count = pages();
        boolean changed = true;
        if (slot >= ROW_COLOR && slot < ROW_COLOR + ColorOption.values().length) {
            ColorOption o = ColorOption.values()[slot - ROW_COLOR]; s.color = s.color == o ? null : o;
        } else if (slot >= ROW_ANIM && slot < ROW_ANIM + AnimationOption.values().length) {
            AnimationOption o = AnimationOption.values()[slot - ROW_ANIM]; s.animation = s.animation == o ? null : o;
        } else if (slot >= ROW_FONT && slot < ROW_FONT + FontOption.values().length) {
            FontOption o = FontOption.values()[slot - ROW_FONT]; s.font = s.font == o ? null : o;
        } else if (slot >= ROW_FORMAT && slot < ROW_FORMAT + FormatOption.values().length) {
            FormatOption o = FormatOption.values()[slot - ROW_FORMAT]; if (!s.formats.remove(o)) s.formats.add(o);
        } else if (slot == SLOT_PREV && page > 0) {
            page--; sound(); render(); return;
        } else if (slot == SLOT_NEXT && page < count - 1) {
            page++; sound(); render(); return;
        } else if (slot == SLOT_COPY_ALL) {
            for (int i = 0; i < count; i++) d.setPage(i, s);
            player.sendMessage(Component.text("Copied page " + (page + 1) + "'s style to all " + count + " pages.", NamedTextColor.GREEN));
        } else if (slot == SLOT_HIDE) {
            d.showButton = !d.showButton;
        } else if (slot == SLOT_AUTHOR) {
            player.closeInventory();
            plugin.askForAuthor(player, hand, page);
            return;
        } else if (slot == SLOT_EDIT) {
            player.closeInventory();
            plugin.startEditing(player, hand);
            return;
        } else if (slot == SLOT_RESET) {
            s = new BookStyle();
        } else if (slot == SLOT_DONE) {
            player.closeInventory();
            Bukkit.getScheduler().runTask(plugin, () -> plugin.openStyledBook(player, hand));
            return;
        } else if (slot == SLOT_CLOSE) {
            player.closeInventory(); return;
        } else changed = false;

        if (changed) {
            if (slot != SLOT_COPY_ALL && slot != SLOT_HIDE) d.setPage(page, s);
            plugin.writeData(player, hand, d);
            sound();
            render();
        }
    }

    private void sound() {
        player.playSound(Sound.sound(Key.key("minecraft:ui.button.click"), Sound.Source.MASTER, 0.6f, 1.4f));
    }

    // ---------- drawing ----------
    private void render() {
        BookData d = data();
        BookStyle s = d.page(page);
        int count = pages();
        ItemStack filler = item(Material.GRAY_STAINED_GLASS_PANE, Component.text(" "), List.of(), false);
        for (int i = 0; i < 54; i++) inv.setItem(i, filler);

        for (ColorOption o : ColorOption.values())
            inv.setItem(ROW_COLOR + o.ordinal(), option(o.icon, "Color", Component.text(o.label, o.color), s.color == o,
                    List.of(line("Pick one color."))));

        for (AnimationOption o : AnimationOption.values())
            inv.setItem(ROW_ANIM + o.ordinal(), option(o.icon, "Animation", Component.text(o.label, NamedTextColor.LIGHT_PURPLE), s.animation == o,
                    List.of(line(o.desc), line("Pick one animation. Needs the BookText pack."))));

        for (FontOption o : FontOption.values())
            inv.setItem(ROW_FONT + o.ordinal(), option(o.icon, "Font", Component.text(o.label, NamedTextColor.AQUA).font(Key.key(o.key)), s.font == o,
                    List.of(line(o.desc), line(o.needsPack ? "Pick one font. Needs the BookText pack." : "Pick one font. Built into Minecraft."))));

        for (FormatOption o : FormatOption.values())
            inv.setItem(ROW_FORMAT + o.ordinal(), option(o.icon, "Format", Component.text(o.label, NamedTextColor.YELLOW).decorate(o.deco), s.formats.contains(o),
                    List.of(line("Check as many as you want."))));

        ItemStack divider = item(Material.BLACK_STAINED_GLASS_PANE, Component.text(" "), List.of(), false);
        for (int i = 36; i < 45; i++) inv.setItem(i, divider);

        String pg = "page " + (page + 1);
        inv.setItem(SLOT_PREV, page > 0
                ? item(Material.ARROW, Component.text("◀ Previous page", NamedTextColor.WHITE), List.of(line("Go to page " + page + ".")), false) : divider);
        inv.setItem(SLOT_PAGE, item(Material.MAP, Component.text("Editing page " + (page + 1) + " of " + count, NamedTextColor.GOLD),
                List.of(line("Every page has its own style."), line("The checkboxes above only change this page.")), false));
        inv.setItem(SLOT_COPY_ALL, item(Material.BRUSH, Component.text("Copy this style to all pages", NamedTextColor.AQUA),
                List.of(line("Gives every page the same style as " + pg + ".")), false));
        inv.setItem(SLOT_NEXT, page < count - 1
                ? item(Material.ARROW, Component.text("Next page ▶", NamedTextColor.WHITE), List.of(line("Go to page " + (page + 2) + ".")), false) : divider);

        inv.setItem(SLOT_HIDE, option(Material.OAK_SIGN, "Whole book", Component.text("Hide \"Customize Text\" line", NamedTextColor.WHITE), !d.showButton,
                List.of(line("Checked: the book looks like a normal book."), line("Sneak + right-click the book to get back here."))));
        inv.setItem(SLOT_AUTHOR, item(Material.INK_SAC, Component.text("Change Signed Author", NamedTextColor.GOLD),
                List.of(line("Now: " + plugin.currentAuthor(plugin.bookIn(player, hand))), line("Click, then type the new name in chat."),
                        line("Type 'reset' for the original signer.")), false));
        inv.setItem(SLOT_EDIT, item(Material.WRITABLE_BOOK, Component.text("Edit the text", NamedTextColor.GREEN),
                List.of(line("Unlocks the book so you can type in it."), line("Click Done in the book and it signs itself"),
                        line("again: same title, author and styles.")), false));
        inv.setItem(SLOT_RESET, item(Material.LAVA_BUCKET, Component.text("Reset this page", NamedTextColor.RED), List.of(line("Unchecks everything on " + pg + ".")), false));
        inv.setItem(SLOT_DONE, item(Material.LIME_DYE, Component.text("Done → back to the book", NamedTextColor.GREEN),
                List.of(line("Opens the book with your styles.")), true));
        inv.setItem(SLOT_CLOSE, item(Material.BARRIER, Component.text("Close", NamedTextColor.RED), List.of(), false));
        inv.setItem(SLOT_SUMMARY, summary(s));
    }

    private ItemStack summary(BookStyle s) {
        List<Component> lore = new ArrayList<>();
        lore.add(line("Color: " + (s.color == null ? "default" : s.color.label)));
        lore.add(line("Animation: " + (s.animation == null ? "none" : s.animation.label)));
        lore.add(line("Font: " + (s.font == null ? "default" : s.font.label)));
        StringBuilder f = new StringBuilder();
        for (FormatOption o : s.formats) { if (f.length() > 0) f.append(", "); f.append(o.label); }
        lore.add(line("Format: " + (f.length() == 0 ? "none" : f)));
        return item(Material.PAPER, Component.text("Style of page " + (page + 1), NamedTextColor.GOLD), lore, false);
    }

    private static Component line(String text) {
        return Component.text(text, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false);
    }

    private static ItemStack option(Material icon, String category, Component name, boolean checked, List<Component> desc) {
        Component box = checked ? Component.text("☑ ", NamedTextColor.GREEN) : Component.text("☐ ", NamedTextColor.DARK_GRAY);
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text(category, TextColor.color(0x8888AA)).decoration(TextDecoration.ITALIC, false));
        lore.addAll(desc);
        lore.add(Component.empty());
        lore.add(checked ? Component.text("✔ Checked — click to uncheck", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false)
                         : Component.text("Click to check", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
        return item(icon, box.append(name), lore, checked);
    }

    private static ItemStack item(Material type, Component name, List<Component> lore, boolean glint) {
        ItemStack it = new ItemStack(type);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(name.decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(glint);
        it.setItemMeta(meta);
        return it;
    }
}
