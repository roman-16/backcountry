---
name: art
description: Design how anything in Backcountry looks - item and block textures, models, worn clothing, the HUD and the screens - so it reads as if Mojang had made it. Use whenever something a player sees is added or changed.
---

# Art

Backcountry wears vanilla Minecraft's own look: the same pixel grid, light, palette, panels, buttons and font. The Satellite Messenger is the one screen with a skin of its own, the device's orange case and green-on-dark screen, as vanilla's book has its page.

Vanilla's look rests on three rules Mojang's artists hold to: every texture uses the same techniques; things stay simple, since a block is seen by the hundred and a busy one turns a wall to noise; and a shape is drawn *in* a box, not built *from* boxes. The figures below are measured from the 1.21.1 jar, so a texture is judged against numbers as well as the eye.

## Before making anything

1. **Find its vanilla relative.** Every new thing has a vanilla cousin to measure against: a leather tunic beside the Hide Coat, a bundle beside the Hide Pack, a cauldron beside the Camp Pot. Look at it with `scripts/look.py show`, read its palette, and reuse a vanilla colour before inventing one.
2. **Start from vanilla where one fits.** A thing that is a vanilla thing in another material is that texture tinted (`[tinted]` in `generator/textures.toml`) when the vanilla texture is one material, and recoloured shade for shade (`[recoloured]`) when it has several, so the materials that stay keep their own colours (a bow's string, an arrow's feathers, a bottle's glass); only what has no vanilla relative is drawn from scratch.
3. **Read the reference for what you make**, with its pictures: [textures.md](textures.md) for any texture (ramps, the faults, materials, items, blocks, entities, animation), [models.md](models.md) for geometry, [screens.md](screens.md) for the HUD, the screens and particles.

## Looking and measuring

`python3 .agents/skills/art/scripts/look.py <command>`, from the repository root. It reads vanilla from the jar in `mod/build/moddev/artifacts/` (`just compile` fetches it) and a mod's from that mod's jar, and writes its pictures to `/tmp/backcountry-art/`; open them with `read`.

| Command | Does |
|---|---|
| `show item/stick backcountry:item/hide_coat` | Draws each texture enlarged over a slot's grey with its palette beneath, and prints the palette dark to light with hue, saturation and value |
| `show riverfishing:item/fish/northern_pike item/cod` | A mod's texture, and the pack's replacement beside it once there is one, here with vanilla's cod; a vanilla texture the pack replaces shows both the same way |
| `show block/oak_planks --tile` | The same, laid 3×3 as a wall |
| `measure <texture>...` | Colours, ramp hue shift, black, transparency, and for an item its silhouette, outline and edge light, for a block its seams and contrast, each beside vanilla's figure |
| `blockbench [picture...]` | Downloads the pictures of Blockbench's *Minecraft Style Guide* that the references name |

A texture is named `item/stick` for vanilla, `backcountry:item/hide_coat` for the pack's generated ones, `riverfishing:item/fish/northern_pike` for a mod's, or by a path ending in `.png` for a draft. Vanilla's, the mods' and Blockbench's pictures stay in `/tmp`: they are not the repository's to publish.

## Textures

- **One grid.** Items and blocks are 16 by 16 pixels and HUD icons 9 by 9, one texture pixel to one model pixel; never a higher resolution or pixels of two sizes in one picture.
- **Few colours, in ramps.** Build each material from a midtone with one shadow and one highlight, then a few more shades in even steps. Vanilla uses about ten colours a texture (items a median of 10, blocks 9) and four to seven a material.
- **Gentle hue shifts.** Turn the hue a little with each step darker; vanilla's ramps move a median 4-5° from darkest to lightest and seldom past 15°, the lights a touch warmer and less saturated. Big shifts are for gems, glow and magic.
- **Light from the top left on items and entities.** Block textures carry no light of their own: the game darkens each face itself (top 100 %, north and south 80 %, east and west 60 %, bottom 50 %), so baked light shows twice.
- **Outlines.** An item has a clearly darker 1-pixel outline in the darkest shade of its own colour, never black (5 of vanilla's 553 items use black), lighter along the top-left edges, and reads at a glance in a hotbar slot: the silhouette carries the idea, the inside only the material. HUD icons outline in black, as vanilla's do.
- **No semi-transparent pixels** in an item (vanilla's have none) or a block other than glass, ice, honey and water.
- **Every pixel means something.** No filter noise, no smudged brushwork, and no large single-colour patch on a natural material, which reads as plastic.
- **Crisp before smooth.** Anti-alias only where a jaggy hurts: at 16 pixels anti-aliasing blurs.
- **Avoid the classic faults:** banding, pillow shading, pancake shading, the darkest colour touching the lightest without a step between, lone pixels, staircase jaggies, dithering where nothing is rough. [textures.md](textures.md) shows each beside its fix.

## Models

- **The model gives the shape, the texture the detail**, with as few elements as keep the thing recognisable: vanilla's block models have a median of 2, none more than 16.
- **Plain shapes.** A round thing is one box (barrel, log, pumpkin, cake); thin and small parts are flat planes with transparent pixels (39 % of vanilla's elements are planes); a slope is one rotated element, never a staircase of cubes.
- **Whole pixels.** No element thinner than a pixel unless the thing itself is (string, a pressed plate), and every face's UV the size of the face, so no texture stretches.
- **Rotations in 1.21.1:** one axis per element, by −45°, −22.5°, 22.5° or 45°.

## The HUD and the screens

- **Vanilla's parts.** Screens are built from vanilla's panels (`popup/background`), buttons, slots and font; the HUD's bolts, water bar and condition icons sit where vanilla's hunger bar and XP bar taught the player to look. [screens.md](screens.md) holds vanilla's exact greys, bevels and sizes.
- **Every colour lives in `client/Look.java`.** A colour the interface needs is added there with its meaning, never written where it is used.
- **Judge it where the player meets it**, by screenshot from the driver (`shot`), at interface scales 2, 3 and 4, over snow at noon and at night.

## In this repository

Every texture is data in `generator/textures.toml`, keyed by the name the game looks it up by, `<namespace>:<path>` under `textures/`: rows of characters with a palette (`[drawn."backcountry:item/hide_coat"]`), or a texture with a colour (`[tinted]`) or a map of its colours (`[recoloured]`), or one set unchanged in the middle of a larger transparent canvas (`[placed]`, `canvas = [24, 16]`), as River Fishing's journal pictures are their fish's sprites. Their `base` is vanilla's (`item/bow`) or one the file writes before it (`[drawn]` first, then `[tinted]`, then `[recoloured]`, then `[placed]`), so a creature's variant is a recolour of the pack's own creature. An animated texture is its frames one under another, with `mcmeta` written beside it as its `.png.mcmeta` (`mcmeta = { animation = { frametime = 8 } }`); one made from an animated base keeps the base's frames and animation unless `frame` picks one. A `backcountry:item/` texture gets its item model; any other model is a `[models."<namespace>:<path>"]` written as it stands, or, with geometry of its own, a function in `generator/generate.py`. `just generate` writes the PNGs, models and blockstates into `mod/src/generated/resources/`. Edit the source and generate, never the output.

A mod's look is redrawn in the mod's own namespace, at the path of the texture it replaces (`[recoloured."riverfishing:item/fish/northern_pike"]`), from vanilla or from scratch, never from the mod's texture, which this public repository may not republish. Where the mod's model does not suit a 16-pixel texture, as River Fishing's fish drawn by a renderer of their own, its model is replaced too: `[models."riverfishing:item/northern_pike"]` with `parent = "minecraft:item/generated"` and `textures = { layer0 = "riverfishing:item/fish/northern_pike" }`. `just generate` fails on a file in another namespace that would not show: one the mod's jar lacks, one a resource pack draws over, or one of a mod Backcountry does not load after (`ordering = "AFTER"` in `mod/src/main/templates/META-INF/neoforge.mods.toml`). Judge it in the game: after `just generate`, `python3 scripts/client.py start --fresh`, since a running client keeps the textures it started with, then `/give`, `/setblock` or `/summon` it and `shot`.

## Checklist

Before calling a look done, beside its vanilla relative:

- Would a player believe Mojang made it?
- Does it read at a glance: an item in its slot, a block from a few blocks off, an icon above the hotbar?
- Does it read without its colour, by shape and value, as vanilla's ores do for colour-blind players?
- Could it be mistaken for another of the pack's things?
- Does `measure` put it within vanilla's figures, or is there a reason it stands apart?
- Does a block laid 3×3 (`show --tile`) show no grid and no repeating standout?
