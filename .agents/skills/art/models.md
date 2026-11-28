# Models

**Pictures.** A name such as `round_shapes` is a picture from Blockbench's *Minecraft Style Guide*: fetch it with `scripts/look.py blockbench round_shapes` and `read` the path it prints. A green tick marks the right way, a red cross the wrong one.

## Shape

- **Few elements.** The model gives the overall shape and the texture the detail. Keep the element count as low as the thing allows while it stays recognisable. Vanilla's 308 block models with elements of their own have a median of 2, a tenth more than 8, none more than 16.
- **The shape in a box, not with boxes.** Mojang made dripstone two crossed planes, like a plant, because stacked cubes were "too much detail, too literal".
- **A round thing is one box**: barrel, cake, log, grindstone, pumpkin, melon, cocoa pod. Picture `round_shapes`: a barrel and a pumpkin as single boxes, and as stepped boxes rounding the corners.
- **Planes and transparency.** Small or thin parts are a plane, an element with two faces, with pixels left transparent, rather than many small cubes; 39 % of vanilla's elements are such planes. Picture `planes`: a brewing stand drawn on planes, and built of cubes.
  - Plants use the cross model: two planes at 45°, stretched across the block, shading and ambient occlusion off.
- **Slopes.** Rotate one element rather than stepping cubes, and only where the slant matters; never fan rotated elements into a curve. Picture `rotations`: a lectern's top as one tilted board, and as a staircase.
- **Mobs.** Use few cubes. Mojang's art director: "very voxel-y mobs, a lot of tiny cubes… where a block is still a 16x16 Minecraft block. Those are two styles that are very much clashing."

## Pixels

- **No mixels.** Every element is a whole number of pixels, so its pixels match the world's. Picture `model_mixels`: a dragon's head, plain, and with teeth of cubes smaller than a pixel.
  - Vanilla goes thinner only where the real thing is thinner than a pixel: tripwire is 0.25 pixels and a pressed plate 0.5.
  - Inflating a box is only for an overlay worn over another box: armour, a hat layer.
- **One texture pixel per model pixel.** A face's UV is the size of the face, never squashed or stretched. Picture `uv_ratio`: a bookshelf mapped true, and stretched. Picture `auto_uv`: Blockbench's Auto UV button, which sizes a face's UV to the face.

## Size and proportion

- **A block is 16 pixels and a metre**, so a pixel is 6.25 cm. Recognisability beats scale: a bee to scale would be smaller than a pixel.
- **The player is bulkier than a person.** Picture `human_proportions`: a person's outline beside Steve. Size what the player handles to the player model, not to life.
- **Proportion carries character.** Picture `golem_proportions`: a small golem and the iron golem. A large head on a small body reads cute; a big torso and arms read strong.
- **Judge it in game beside the player.** Mojang shrank the frog after it looked too big in game.

## Mobs

- **Personality.** A mob has eyes, looks at the player when near, and has at least one behaviour of its own.
- **"Ugly cute."** Animals are clumsy and endearing, never menacing.
- **Simplify the concept.** Mojang's concept art is a guide, not a blueprint. The Phantom lost its mouth and segments because they did nothing. Of ten Ravager models, the simplest won.
- **Texturing** follows [textures.md](textures.md#entities): box UV, lit from above and in front.

## The Java model format in 1.21.1

- **Bounds.** Element `from` and `to` lie between −16 and 32.
- **Rotation.**
  - One axis per element, with an `angle` of −45, −22.5, 22.5 or 45.
  - `rescale: true` stretches a 45° plane back across the whole block, as the cross model does.
- **Lighting flags.**
  - `shade: false` keeps a face from the game's darkening by direction. Use it for things that light themselves (torch) and for cross plants.
  - `ambientocclusion: false` is for thin, flat or see-through models, which would darken oddly: torches, plants, doors, ladders, rails, panes, cauldrons.
- **Tint.** `tintindex` on a face takes the tint from the block's or item's colour handler.
- **Items.**
  - `item/generated` extrudes `layer0` (and further layers) into the sprite's cubes.
  - `item/handheld` holds the sprite along the hand, as tools are held.
  - Flat items light from the front in the GUI (`gui_light: front`).
  - Blocks show in the inventory turned 30° down and 225° round, at 0.625 scale (`block/block`'s `display`).
