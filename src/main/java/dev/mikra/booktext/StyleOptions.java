package dev.mikra.booktext;

import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;

/** Every option that can be checked in the "Customize Text" menu. */
public final class StyleOptions {
    private StyleOptions() { }

    /** Text colors. Only one can be checked at a time. */
    public enum ColorOption {
        DARK_RED("Dark Red", 0xAA0000, Material.RED_DYE),
        CORRUPTION("Corruption Crimson", 0x6B0010, Material.REDSTONE),
        GOLD("Gold", 0xB8860B, Material.GOLD_INGOT),
        GREEN("Dark Green", 0x00AA00, Material.GREEN_DYE),
        AQUA("Dark Aqua", 0x00AAAA, Material.CYAN_DYE),
        BLUE("Dark Blue", 0x0000AA, Material.BLUE_DYE),
        PURPLE("Dark Purple", 0xAA00AA, Material.PURPLE_DYE),
        GRAY("Gray", 0x555555, Material.GRAY_DYE),
        BLACK("Black", 0x000000, Material.BLACK_DYE);

        public final String label; public final TextColor color; public final Material icon;
        ColorOption(String label, int rgb, Material icon) { this.label = label; this.color = TextColor.color(rgb); this.icon = icon; }
    }

    /**
     * Animations. They run client-side in the BookText resource pack's text shader.
     * The id is hidden in the lowest bits of the text color, so color + animation combine.
     */
    public enum AnimationOption {
        SHAKE(1, "Shake", "Violent jitter. Made for the Corruption Key book.", Material.TNT),
        WAVE(2, "Wave", "Letters ripple up and down like water.", Material.WATER_BUCKET),
        RAINBOW(3, "Rainbow", "Colors flow across the text (overrides color).", Material.PRISMARINE_CRYSTALS),
        PULSE(4, "Pulse", "Text slowly fades in and out.", Material.GLOWSTONE_DUST),
        GLITCH(5, "Glitch", "Letters tear sideways with a red/cyan split.", Material.ENDER_EYE),
        BOUNCE(6, "Bounce", "Letters hop one after another.", Material.SLIME_BALL),
        FLICKER(7, "Flicker", "Letters cut in and out like a dying torch.", Material.TORCH);

        public final int id; public final String label; public final String desc; public final Material icon;
        AnimationOption(int id, String label, String desc, Material icon) { this.id = id; this.label = label; this.desc = desc; this.icon = icon; }
    }

    /** Fonts. minecraft:* fonts are built into the game; booktext:* fonts come from the resource pack. */
    public enum FontOption {
        ENCHANTING("Enchanting Table", "minecraft:alt", false, "The Standard Galactic runes.", Material.ENCHANTED_BOOK),
        ILLAGER("Illager Runes", "minecraft:illageralt", false, "The illager banner alphabet.", Material.CROSSBOW),
        UNIFORM("Uniform", "minecraft:uniform", false, "Clean, smooth vanilla Unicode font.", Material.PAPER),
        CINZEL("Cinzel", "booktext:cinzel", true, "Carved, cinematic Roman capitals.", Material.NAME_TAG),
        CREEPSTER("Creepster", "booktext:creepster", true, "Dripping horror letters.", Material.ROTTEN_FLESH),
        GOTHIC("Ancient Gothic", "booktext:gothic", true, "Old blackletter, like a cursed tome.", Material.SKELETON_SKULL),
        TYPEWRITER("Typewriter", "booktext:typewriter", true, "Worn, inky typewriter text.", Material.FEATHER);

        public final String label; public final String key; public final boolean needsPack; public final String desc; public final Material icon;
        FontOption(String label, String key, boolean needsPack, String desc, Material icon) {
            this.label = label; this.key = key; this.needsPack = needsPack; this.desc = desc; this.icon = icon;
        }
    }

    /** Formatting. Any number can be checked together. */
    public enum FormatOption {
        BOLD("Bold", TextDecoration.BOLD, Material.ANVIL),
        ITALIC("Italic", TextDecoration.ITALIC, Material.FEATHER),
        UNDERLINED("Underline", TextDecoration.UNDERLINED, Material.STRING),
        STRIKETHROUGH("Strikethrough", TextDecoration.STRIKETHROUGH, Material.SHEARS),
        OBFUSCATED("Obfuscated", TextDecoration.OBFUSCATED, Material.ENDER_PEARL);

        public final String label; public final TextDecoration deco; public final Material icon;
        FormatOption(String label, TextDecoration deco, Material icon) { this.label = label; this.deco = deco; this.icon = icon; }
    }

    static <E extends Enum<E>> E parse(Class<E> type, String name) {
        if (name == null || name.isEmpty()) return null;
        try { return Enum.valueOf(type, name); } catch (IllegalArgumentException e) { return null; }
    }
}
