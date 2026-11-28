# The HUD, the screens and particles

## Container screens

Vanilla's container panels use exactly six greys, lit from the top left:

| Part | Colour |
|---|---|
| Panel face | `#C6C6C6` |
| Panel bevel, top and left | `#FFFFFF` |
| Panel bevel, bottom and right | `#555555` |
| Panel outline, its corner pixels left out | `#000000` |
| Slot face | `#8B8B8B` |
| Slot inset, top and left | `#373737` |
| Slot inset, bottom and right | `#FFFFFF` |

- **Style.** No anti-aliasing, gradients, glow, soft shadows or rounded corners: every edge is a 1-pixel line.
- **Size.** The standard panel is 176 by 166. A slot is 18 by 18, with the item drawn 1 pixel in.
- **Player inventory.** Rows of nine from x 8 at y 84, 102 and 120; the hotbar at y 142.
- **Labels.** The title sits at (8, 6) and the inventory label 94 pixels above the panel's bottom. Both are `#404040` with no shadow.

## Widgets and sprites

- **Nine-slice sprites.** Every widget is a sprite under `textures/gui/sprites/` that a `.mcmeta` scales by `stretch`, `tile` or `nine_slice`. A nine-slice keeps its corners and edges whole at any size, so a panel or button is drawn once and stretched by the game.
  - A button is a 200 by 20 nine-slice with a border of 3, its face grey with a faint noise. The highlighted button has a white outline; the disabled one is dark.
  - `popup/background` is a 236 by 34 nine-slice with a border of 6.
- **Text** on the HUD and on buttons has a shadow: the text's colour at a quarter of its brightness.

## HUD icons

- **Size**: 9 by 9 pixels.
- **Outline**: pure black, unlike items.
- **Empty and full.** The empty state is a container: a black outline around dark grey `#282828` (armour's is `#3D3D3D`). The full icon is drawn over it, so the outline need not repeat in the fill. Half states cut the fill down the middle.
- **Colours**: two to nine. A heart is three: `#FF1313`, `#BB1313` and one pale highlight pixel `#FFC8C8` at the top left.
- **Bars.** The hotbar is 182 by 22, its selection frame 24 by 23, the XP bar 182 by 5.

## Particles and effects

Most particles are 8 by 8 pixels with two to four colours, and every effect, a glow, a flash or a puff, is particles of that kind at the world's pixel size.
