# Changelog

## 1.6.7

### Fixed

- **The arrow keys did nothing while a preview was open, and the preview closed after an arrow
  or Space press until the mouse moved.** Minecraft 26.4 treats those keys as keyboard navigation,
  which stopped the box under the mouse from counting as hovered. The preview's own keys now keep
  it.
- **Shulker Box tooltips in the recipe book and in item-list mods were cut down to the name.**
  Only a slot's tooltip makes way for the preview again, as on 26.3.

### Changed

- **Fabric: needs Fabric Loader 0.20.0 or newer.** Fabric API and Cloth Config for 26.4 already
  needed it; the mod now says so itself.

## 1.6.6

### Changed

- **Updated to Minecraft 26.4** on Fabric and NeoForge. Needs Cloth Config 26.4.162 or newer.
  26.3 stays on the 1.6.5 release.
- 26.4 rebuilt the container screen around a widget per slot, so the preview, clicks, drags,
  scrolling and the "drop it here" bounce were moved onto the new slot widgets. They behave as
  before.
- **Quilt is not available for 26.4 yet.** Fabric API and Cloth Config for 26.4 need Fabric
  Loader 0.20, and the newest Quilt Loader (0.31.0-beta.6) does not provide it.

## 1.6.5

### Fixed

- **Stacked Shulker Boxes duplicated items.** Where boxes can stack (through a datapack, a
  command or a mod such as Carpet), putting one item into a stack of four boxes put it into all
  four. The mod now leaves stacked boxes to vanilla.
- **Creative mode: taking items out of a box with a chest open deleted them.** The items went
  onto a cursor the server never saw. Boxes inside the chest also ignored clicks. Any screen other
  than the creative inventory now works as it does in survival.
- **Backpacks and other modded containers could be put inside a Shulker Box.** The mod now
  follows the same rule vanilla's Shulker Box uses, so a mod that keeps its containers out of
  boxes is obeyed. Vanilla items are unaffected.
- **Fabric and Quilt: on a server without the mod, clicks were taken over and items jumped
  back.** The client now leaves clicks and keys to vanilla there. The preview still works.
- **During `/tick freeze`, the mod stopped after 32 clicks and the Ender Chest preview stopped
  updating.** Its limits now count server ticks, which keep going while the world is frozen.
- **The config file could end up outside the game folder, and a crash while saving could empty
  it.** It now lives in the loader's config folder and is saved without a half-written state. A
  config from an older version is read from its old place, so settings carry over.
- **Resource packs: `?` in a layout file's texture pattern** made the character before it
  optional. It now stands for exactly one character, as it does in name rules.
- **Resource packs: a layout file with room for fewer than 27 slots** drew the leftover items
  below the preview. Such a file is now ignored and the standard layout is used.

## 1.6.4

### Fixed

- **Left-clicking a stack with a box on the cursor put the stack inside the box.** Vanilla swaps
  the two, and so does the mod again. A normal click moves the mouse a pixel while the button is
  down, which the mod took for the start of a drag-to-insert. A click now only becomes a drag once
  the pointer reaches another slot.
- **Resource packs that colour the Shulker GUI per dye picked the wrong panel.** The mod now reads
  their OptiFine and OptiGUI files the way those mods do instead of guessing file names. OptiGUI
  files are found in any folder, and name rules work, so unnamed and renamed boxes each get the
  panel the pack meant. Tested with Recolourful Containers, Colourful Containers and Shulker UI.
- **A white bar under the preview with Colourful Containers.** Previews under a pack now end on
  the pack's own bottom border and corners, which they never drew before.
- **HD packs gave the Modern card the wrong colour.** Under Faithful 32x and 64x only a corner of
  the panel was sampled.
- **Packs with a mostly see-through panel drew a preview full of holes.** Immersive Interfaces
  leaves its panel clear for its shaders to paint; the vanilla panel is used instead.

## 1.6.3

### Changed

- **Built against newer dependencies:** NeoForge 26.3.0.57-beta, Fabric API 0.162.0, Cloth Config
  26.3.159 and Mod Menu 21.0.0. The mod itself is unchanged.
- **NeoForge accepts any 26.3.x Minecraft.** It used to require exactly 26.3, while Fabric and
  Quilt already took any 26.3.x.

The oldest versions the mod runs on stay the same: NeoForge 26.3.0.1-beta, Fabric Loader 0.19.0,
Quilt Loader 0.31.0-beta.4, and Cloth Config 26.3.158 on Fabric and Quilt or 26.3.159 on NeoForge
(its first NeoForge release for 26.3). You don't need to update anything to use 1.6.3.

## 1.6.2

### Fixed

- **NeoForge: a dark frame showed around the Modern tooltip.** Vanilla's tooltip frame was drawn
  under the card, sticking out past its right and bottom edges and showing through the gap
  between the title tabs. NeoForge draws item tooltips its own way, which skipped the hook that
  hides the frame. The hook now covers both paths. Fabric and Quilt were not affected.

Tested on NeoForge 26.3.0.16-beta with Cloth Config 26.3.159, the first Cloth Config release for
NeoForge on 26.3.

## 1.6.1

### Fixed

- **A carried Shulker Box would not go back down.** On 26.3, left-clicking an empty slot with a
  box on the cursor took the box's first stack out instead of placing the box. The click reached
  Minecraft with 26.3's new number for the left button, which it read as a right-click. It now
  goes through Minecraft's own conversion first, so left places and right extracts, as before.

A client game test now picks up a filled box, puts it down in an empty slot, and checks on the
server that the box arrived with everything still inside.

## 1.6.0

### New

- **Minecraft 26.3 support**, on Fabric, NeoForge and Quilt alike.

### Fixed

- **Keys and mouse buttons still do what they say.** 26.3 replaced GLFW with SDL behind the
  window, which renumbers every key and mouse button underneath — right-click, for one, moved from
  1 to 3. Each key the mod reads is now asked for by name rather than by number, so the defaults,
  your rebinds and the modifier keys all land on the same keys they did before.

Internally, three calls changed shape under 26.3 and were updated in place: polling whether a key
is held, handing a stack back to a player, and drawing a tooltip. The client game tests run against
26.3 and pass; they also stopped hard-coding mouse button numbers, which is what caught the SDL
renumbering in the first place. Quilt's Mixin and MixinExtras pins now match the versions Quilt
Loader itself ships, and the line each loader logs on startup reads the running Minecraft version
instead of naming one that had been written into the source.

## 1.5.1

### Fixed

- **Box colours came out wrong under a resource pack.** With the Modern style and a pack that
  recolours container GUIs, a red Shulker Box drew a purple card, a yellow one drew teal and a
  blue one maroon. Every colour taken from a pack had its red and blue swapped over.
- **Cards were muddy and hard to tell apart.** The colour was read from the slot squares instead
  of the panel around them, and packs keep slots much darker, so red sat next to brown and green
  next to lime. A card now takes the pack's panel colour and keeps a little of the box's own dye
  on top of it, so no two boxes look alike — including under packs that ship one GUI for all
  sixteen.
- **Ender Chests borrowed a chest's colours.** An Ender Chest opens the same screen as every
  chest and barrel, so under a pack that paints those wooden the Ender preview went wooden too.
  It keeps Better Shulker's own colours now, as it already did under the Vanilla style.

Internally, the panel sampler now reads the pack's panel rather than the slot band, and a client
game test drives the four dyed previews under a real pack and checks each card against its dye.

The inventory screen also stops rebuilding a box's 27 stacks just to ask whether it holds
anything, how full it is, or whether one more item would fit — it reads what the box stores
directly. The three resource-pack caches drop their coldest entry when full instead of emptying
themselves, so passing a chest of renamed boxes no longer throws away every panel it had already
worked out. Neither changes what you see; both are covered by new game tests.

## 1.5.0

### New

- **Modern tooltip style** — a flat rounded card coloured by the box's own dye, with the container
  and selected item names in tabs along the top. It is now the default; the previous look is still
  available as the **Vanilla** style. The theme and colour sliders apply to Vanilla only, and are
  greyed out under Modern, which colours itself.
- The container bounce can be turned off, and is slower than it was.

### Fixed

- **Arrow keys lost your column.** Pressing Up from the top row jumped to the far corner of the
  grid instead of wrapping to the bottom of the same column. Down did the mirror of it.
- **The selection stopped on every empty slot.** Crossing a box holding three items took two dozen
  presses. It now steps straight to the next slot that actually holds something.
- **Marks could empty the wrong box.** Selecting slots with `Space` in one box and then pressing
  the extract key over a different box took items out of *that* box, at the same slot numbers.
  Marks now clear when you move to another container.
- **Full boxes still invited a drop.** A box with no room left kept bouncing and showing the green
  `+` while you carried an item over it, and dragging across one played a sound per slot for
  nothing.
- **Interaction sounds fell back to a generic click** when a whole stack went into, or came out of,
  an Ender Chest. Contextual Materials now picks the right sound for the item in both directions.
- **Compact mode hid stacks silently.** It shows only the five largest, and now says how many it
  left out. Totals above 999 read as `1.7k` rather than being flattened to `999+`, and merged tools
  keep their durability bar.
- **The fill indicator ignored its own setting.** The strip along the bottom of the tooltip stayed
  on with Fill Indicator turned off, sat on the Modern card's border, and never appeared for Ender
  Chests under Modern.
- **The settings preview disagreed with the tooltip.** It spelled out `V` whatever the key was
  really bound to, framed the selected slot in gold when the real one has no frame, and drew a name
  badge under Modern that no Modern tooltip has.

### Removed

- The item filter. It was unfinished and is gone rather than left half-working.

### Internal

- The five largest classes were split into twenty focused ones. No behaviour was meant to change,
  and each move was checked line by line against the original.
- Added a client game test suite — twelve tests that open the inventory, click on slots, and check
  the results against the server. Run with `gradlew :fabric:runClientGameTest`.
