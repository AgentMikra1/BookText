package dev.mikra.booktext;

import java.util.Map;
import java.util.TreeMap;

/**
 * Everything BookText stores on one book: a style per page, and whether the "Customize Text" line shows.
 * Saved format: "v2;button=1" then one line per styled page: "<index>|<style>".
 */
public final class BookData {
    public boolean showButton = true;
    private final TreeMap<Integer, BookStyle> pages = new TreeMap<>();

    /** A copy of the page's style (empty if the page has none). */
    public BookStyle page(int index) {
        BookStyle s = pages.get(index);
        return s == null ? new BookStyle() : s.copy();
    }

    public void setPage(int index, BookStyle style) {
        if (style == null || style.isEmpty()) pages.remove(index); else pages.put(index, style.copy());
    }

    public void clearPages() { pages.clear(); }

    public boolean hasStyles() { return !pages.isEmpty(); }

    public String serialize() {
        StringBuilder sb = new StringBuilder("v2;button=").append(showButton ? '1' : '0');
        for (Map.Entry<Integer, BookStyle> e : pages.entrySet()) sb.append('\n').append(e.getKey()).append('|').append(e.getValue().serialize());
        return sb.toString();
    }

    /** pageCount is only used to spread an old whole-book style onto every page. */
    public static BookData parse(String s, boolean defaultButton, int pageCount) {
        BookData d = new BookData();
        d.showButton = defaultButton;
        if (s == null || s.isEmpty()) return d;
        if (!s.startsWith("v2")) {                       // v1: one style for the whole book
            BookStyle old = BookStyle.parse(s);
            d.showButton = old.legacyShowButton;
            for (int i = 0; i < Math.max(1, pageCount); i++) d.setPage(i, old);
            return d;
        }
        String[] lines = s.split("\n");
        d.showButton = !lines[0].contains("button=0");
        for (int i = 1; i < lines.length; i++) {
            int bar = lines[i].indexOf('|');
            if (bar <= 0) continue;
            try { d.setPage(Integer.parseInt(lines[i].substring(0, bar)), BookStyle.parse(lines[i].substring(bar + 1))); }
            catch (NumberFormatException ignored) { }
        }
        return d;
    }
}
