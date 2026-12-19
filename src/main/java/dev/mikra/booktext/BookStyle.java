package dev.mikra.booktext;

import dev.mikra.booktext.StyleOptions.*;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The checked options for one book. Stored as a short string on the book item. */
public final class BookStyle {
    public ColorOption color;
    public AnimationOption animation;
    public FontOption font;
    public final Set<FormatOption> formats = EnumSet.noneOf(FormatOption.class);
    public boolean showButton = true;

    public boolean isEmpty() { return color == null && animation == null && font == null && formats.isEmpty(); }

    // ---------- storage ----------
    public String serialize() {
        StringBuilder f = new StringBuilder();
        for (FormatOption o : formats) { if (f.length() > 0) f.append(','); f.append(o.name()); }
        return "color=" + (color == null ? "" : color.name())
                + ";anim=" + (animation == null ? "" : animation.name())
                + ";font=" + (font == null ? "" : font.name())
                + ";fmt=" + f
                + ";button=" + (showButton ? "1" : "0");
    }

    public static BookStyle parse(String s, boolean defaultButton) {
        BookStyle st = new BookStyle();
        st.showButton = defaultButton;
        if (s == null) return st;
        for (String part : s.split(";")) {
            int eq = part.indexOf('=');
            if (eq < 0) continue;
            String k = part.substring(0, eq), v = part.substring(eq + 1);
            switch (k) {
                case "color" -> st.color = StyleOptions.parse(ColorOption.class, v);
                case "anim" -> st.animation = StyleOptions.parse(AnimationOption.class, v);
                case "font" -> st.font = StyleOptions.parse(FontOption.class, v);
                case "fmt" -> { for (String n : v.split(",")) { FormatOption o = StyleOptions.parse(FormatOption.class, n); if (o != null) st.formats.add(o); } }
                case "button" -> st.showButton = !"0".equals(v);
                default -> { }
            }
        }
        return st;
    }

    // ---------- rendering ----------
    /** Encodes an animation id into a color so the resource pack's shader can read it. Visually identical. */
    public static TextColor withAnimation(TextColor base, int id) {
        int rgb = base.value();
        int r = (((rgb >> 16) & 0xFF) & ~3) | 1;
        int g = (((rgb >> 8) & 0xFF) & ~3) | 2;
        int b = ((rgb & 0xFF) & ~7) | id;
        return TextColor.color(r, g, b);
    }

    public Component apply(Component page) {
        if (isEmpty()) return page;
        return restyle(page, null);
    }

    private Component restyle(Component c, TextColor inherited) {
        TextColor own = c.color();
        TextColor base = color != null ? color.color : (own != null ? own : inherited);
        Style.Builder sb = c.style().toBuilder();
        if (animation != null) sb.color(withAnimation(base == null ? NamedTextColor.BLACK : base, animation.id));
        else if (color != null) sb.color(color.color);
        if (font != null) sb.font(Key.key(font.key));
        for (FormatOption f : formats) sb.decoration(f.deco, true);
        List<Component> kids = new ArrayList<>(c.children().size());
        for (Component child : c.children()) kids.add(restyle(child, base));
        return c.style(sb.build()).children(kids);
    }
}
