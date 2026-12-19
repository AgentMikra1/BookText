# BookText

Paper **1.21.11** plugin: customize the text of written books. Pick colors, animations, fonts and formatting with checkboxes, and change who the book says signed it.

## How it works in game
1. Hold a **written (signed) book** and right-click it. Page 1 now starts with a clickable **✎ Customize Text** line.
2. Click it (or **sneak + right-click** the book, or run `/booktext`) to open the menu:
   - **Row 1 – Color** (pick one): Dark Red, Corruption Crimson, Gold, Dark Green, Dark Aqua, Dark Blue, Dark Purple, Gray, Black
   - **Row 2 – Animation** (pick one): **Shake** (Corruption Key book), Wave, Rainbow, Pulse, Glitch, Bounce, Flicker
   - **Row 3 – Font** (pick one): Enchanting Table, Illager Runes, Uniform *(built into Minecraft)* + Cinzel, Creepster, Ancient Gothic, Typewriter *(from the pack)*
   - **Row 4 – Format** (any): Bold, Italic, Underline, Strikethrough, Obfuscated
   - **Bottom row:** show/hide the Customize button, **Change Signed Author**, Reset all, **Done → back to the book**, Close
3. Every box can be checked **and unchecked**. Checking another color/animation/font swaps to it.
4. Hit **Done** and the book reopens with the styles applied.

The styles are saved on the book item, so copies of the book keep them too. The book's original text is never changed, which is why everything can be unchecked.

### Changing the signer
Click **Change Signed Author** in the menu and type the name in chat. You can also run `/booktext author <name>`. Use `reset` to put the original signer back, or `cancel` to stop.

### Recording tip
Uncheck **Show "Customize Text" button** for a clean shot. Sneak + right-click still gets you back to the menu.

## Commands
| Command | What it does |
|---|---|
| `/booktext` (`/bt`) | Open the menu for the book in your hand |
| `/booktext author <name\|reset>` | Change or restore who signed it |
| `/booktext reset` | Uncheck everything |
| `/booktext open` | Open the styled book |
| `/booktext reload` | Reload config (op) |

Permissions: `booktext.use` (everyone by default), `booktext.reload` (op).

## Resource pack (needed for animations + the 4 custom fonts)
Colors, formatting and the 3 vanilla fonts work without any pack. The **animations** run in a text shader, and **Cinzel / Creepster / Ancient Gothic / Typewriter** are TTF fonts. Both live in `resourcepack/` (built as `BookText-ResourcePack.zip`).

- **Already have a server pack?** Copy `assets/minecraft/shaders/core/rendertype_text.vsh` and `assets/booktext/` into it. This is recommended. If your pack already overrides `rendertype_text.vsh`, merge the two files by hand.
- **No pack?** Upload the zip somewhere with a direct download link. Then either set `resource-pack` in `server.properties`, or set `resource-pack.send-on-join: true` plus the url and sha1 in `plugins/BookText/config.yml`.

How the animations work: the plugin hides an animation ID in the lowest bits of the text color, which looks identical to the eye. The shader reads that ID and moves or recolors each letter. Colors and animations therefore combine freely. Rainbow overrides the color.

## Building
```bash
mvn package            # against the real Paper API (repo.papermc.io)
mvn -Pstubs package    # offline: tiny API stubs + Adventure from Maven Central (stubs are not shipped)
./build-pack.sh        # zips resourcepack/ -> target/BookText-ResourcePack.zip
```

Fonts are from Google Fonts under the SIL Open Font License; see `resourcepack/licenses/`.
