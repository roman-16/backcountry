# Backcountry

A modpack about a year alone in the Alaskan wilderness, counted in calories, for Minecraft 1.21.1 on NeoForge, solo or as a team.

## The rules of the pack

- **The design decides.** `design/` holds what the pack is, and `design/README.md` says which milestone is under way. Build only what is Settled there; a gap found while building goes back to Open in its document, never decided in code. Design work runs through the `design` skill.
- **The body is the mod's.** Every food, every hour of work and every degree of cold counts in the mod's one kcal model (`design/systems.md` S1), so no public survival mod goes in beside it: no temperature, thirst, nutrition, spoilage, stamina, weight or inventory mod. Ecliptic Seasons' heat stroke stays off for the same reason.
- **The weather is the mod's.** One sky drawn from the world seed and the day (`design/systems.md` S3) is what the forecast reads, so Ecliptic's own rain stays off (`UseSolarWeather`), mixins answer its rain-or-snow choice and its weather effects from the mod's air, `/weather` is refused, and no weather mod goes in beside it. The air reads height and never the biome (`body/Climate`), since vanilla's biome temperatures colour grass and are not the island's climate, and Ecliptic's snow look follows the mod's lowland snow (`SnowLookMixin`) for the same reason. The snow on the ground is the mod's too: snowfall piles vanilla snow layers from that sky and melts them by its air (`weather/Snow`), so Ecliptic's own snow (`IceAndSnow`) stays off, The Roads More Travelled wears no trail through it (`snowEnabled` off in `pack/config/trmt.json`) and no snow mod (Snow! Real Magic!, Snow Under Trees) goes in beside it. The ice is the mod's the same way: no water freezes by a random tick (`RandomFreezeMixin`), and the snow's hourly sweep lays and thaws the ice from the air's history (`weather/Ice`), so water far from every player freezes too. Snow buries whatever stands on the ground without a body, a block entity or water (`Snow.buries`), whatever mod it comes from and whether or not the heightmap counts it as ground, and gives it back when its spot is clear; it fills the rest of the block of a slab or stairs (`SnowFilledBlock`), since a snow layer can't share a block with one and the snow above would float half a block over it; leaves keep Ecliptic's snowy look whatever their neighbours' sky light (`SnowLookIndoorsMixin`), since a canopy shades its own leaves.
- **The fire is the mod's.** The pack's campfire (`backcountry:campfire`, `design/systems.md` S6) burns only the wood queued in it, so vanilla's campfire, which burns forever, is cut; torches and lanterns burn down and are refilled (`fire/Lights`), and the furnace cooks no food. The Stone Chimney propagates no skylight, since rain, wetness and lighting read `canSeeSky` and a chimney is roof to what stands under it; `Rooms` vents smoke up through it.
- **A room's warmth is a heat balance.** A room's air settles where the watts its fires, Smoker, furnace and survivors give make up for what each face of its walls lets through by its material and what lies behind it (`body/Rooms`); the walls' values in `balance.toml` `[rooms.wall_w_per_c]` are real walls' and stay as they are, since the team judges a cabin's air against real cabins.
- **Sleep keeps the clock.** A survivor lies down from 20:00 and sleeps 9 hours at most, never by Ecliptic's darkness (`design/systems.md` S1), since winter's long nights would otherwise sleep the winter away; the Sleeping Bag lies down through the same rule, not its mod's.
- **The Arula'aq is met, not rolled past.** Its sign is decided once a day and waits for a survivor who can meet it, and its night is the dark by the island's sun (`hunt/Arulaaq`), since sleep skips the clock's night without a server tick; its server log lines never name it, since server admins read the log.
- **Vanilla's hunger is never read.** The body holds the food level at 17 (no vanilla healing, no starving) and drops it to 6 while the survivor is too tired, overloaded, frostbitten, hypothermic or sick with shellfish, so vanilla's own check stops sprinting; the difficulty is locked at Normal, since Peaceful heals and feeds.
- **Every food has its numbers.** Every food of every jar has an entry in `mod/src/main/resources/data/backcountry/data_maps/item/food.json`, its water among them, and an item without one cannot be eaten; `just test` fails on a food without an entry, so a mod added to the pack gets its foods' entries with it.
- **Big crafts take work.** A craft a person spends an hour or more of handwork on comes out of the grid unfinished and is worked on over game hours (`design/systems.md` S14), its hours and kind in `balance.toml` `[work]`; a mod added to the pack has its big crafts entered there, and `just test` fails on an entry no recipe makes.
- **The sea is where the open ocean reaches, never a biome.** Salt water, the water that never freezes and the sea's shellfish follow `coast/Sea`, the ocean flooded in from the world's edge over the continents noise, since Tectonic labels basins inside the island ocean too.
- **Every item has its bulk.** How many of an item fit in one slot is `balance.toml` `[bulk]`, applied as the item's stack size when the game starts; `just test` fails on an item no entry covers, so a mod added to the pack gets its items' sizes with it.
- **Every item has its weight.** What an item weighs is `balance.toml` `[weight]`, near its real weight, except what its own numbers weigh (food by its kcal, a fish by its weight, a carcass by its animal, unfinished work as what it becomes); `just test` fails on an item no entry weighs, so a mod added to the pack gets its items' weights with it.
- **The tasks are the mod's.** The Messenger's tasks (`design/systems.md` S11) tick from the mod's own state, what a survivor holds, placed and did, so no quest mod (FTB Quests and the like) goes in beside them.
- **The spawn director owns every animal.** Natural spawns of anything not on its list are cancelled, so a creature mod adds nothing until the list names its animals; no animal breeds or is tamed.
- **A survivalist's year.** The pack is what a survivalist alone in Alaska meets and does: a mechanic, item or place that one would not, and whatever does nothing for a survivor's year (decoration with no use), is cut, in `cuts.toml` or at its source (`design/systems.md` S12). No structure generates (`StructuresMixin`), no cave is carved (`pack/config/tectonic.json`), no ore generates anywhere (iron is dug from iron-flecked gravel with a shovel), and no Nether portal lights: the island's surface is the whole game.
- **The worn slots are Curios'.** Back, neck, hands and the headlamp are Curios slots (`data/backcountry/curios/`) with the drop rule `ALWAYS_KEEP`, since the left pack takes everything worn at death or extraction (`survivor/Ending`); a worn slot changed to drop would scatter it twice.
- **Every way the island gives an item has a page in the mod's JEI plugin** (`client/JeiSources`, `client/JeiLink`): gathering, dressing, the pots and the rest. No loot-table viewer goes in beside it, since loot tables list creatures that never come.
- **What goes is in `cuts.toml`.** A cut item is hidden from JEI and the creative menu, every recipe that makes or needs it is dropped and every loot drops it no more; a cut creature never joins the world; a cut block never generates, the features that place it removed by a biome modifier (`data/*/neoforge/biome_modifier/`), or, inside a tree or bush that stays, swapped as it is placed for its stand-in under `[stand_ins]`. A mod added to the pack has its items weighed there, a whole mod of exotic things under `[mods]` with the few it keeps; `just test` fails on a cut that names nothing, on a recipe that makes or needs a cut item, and on an item whose every recipe needed one, which is then cut or listed as `found` when the island gives it as it lies.
- **Every recipe has its own grid.** Two crafting recipes one grid makes leave the game to pick one, so the other can never be made; `just test` fails on such a pair, so a mod added to the pack has its clashes settled with it.
- **Every key is the pack's.** Every key of every mod is entered in `pack/config/defaultoptions/keybindings.txt`, unbound unless a player needs it (Ping Wheel's mark, JEI's keys inside its own screens, the voice menu, the shoulder swap, the sort, the binoculars, Curios' panel on G); a key's name is copied from a dev client's `options.txt`, since a name guessed from the mod's code binds nothing.
- **The world's shape is measured, not guessed.** A change to `balance.toml` `[world]` or `pack/config/tectonic.json` is measured with `just shape 1 2 3 4` before it is kept, and its pictures judged.
- **Everyone in a world is one team.** Caches, rations and the director's rations are the team's; the body is each survivor's.
- **Every number lives once,** in `balance.toml`, which the mod reads from its jar. A number that tunes something is a power of two or a sum of two such; a number that means something stays as it is: a value quoted in `design/` or taken from Forge Labs' configs, a fact about vanilla or a mod, or time people read.
- **Every mechanic has its edge cases.** What a player may do while it runs is part of its design: walk off, log out, die, be extracted, or a teammate doing the opposite. A design entry, a plan and a build name each of them and what happens.
- **Singleplayer and server behave the same.** Rules live in the mod jar or in `pack/config`, never in a world save or a client-only setting.
- **Gear has plain names** (the Satellite Messenger, the Water Bottle), never brand names, so the pack can be published without renaming.
- **Everything a player sees wears vanilla's look**, made with the `art` skill; the Satellite Messenger alone is drawn as the device it is.
- **A mod's look is redrawn, never copied.** An item, block, creature or screen of another mod that does not wear vanilla's look is drawn anew by the generator into that mod's namespace, from vanilla or from scratch, never from the mod's own texture, which this public repository may not republish.

## Checking the work

The gates are `just lint`, then `just test` (the game tests beside the headless boot). `just shape <seeds>` draws worlds from the game's own generator into `build/shape/`; the dev server's watchdog is off (`max-tick-time` -1) so such long commands finish.

After every push, watch the GitHub Actions runs it starts to their end (`gh run list`, then `gh run watch <id> --exit-status`) and report how they ended, the failing step's log with a failure: a push to `main` with a dated version in `CHANGELOG.md` publishes that release and the pack's page, and a failed run leaves players on the previous one.

## Where things go

- Textures, item and block models, blockstates and the game tests' room are written by `just generate` from `generator/textures.toml` into `mod/src/generated/`, and `pack/config/iris.properties` and the shader's options in `pack/shaderpacks/` from `generator/shader.toml` and `balance.toml` `[sky]`; change the source, never the output.
- Ecliptic Seasons and Curios are on the dev classpath, fetched from Modrinth at the versions `pack/mods/ecliptic-seasons.pw.toml` and `pack/mods/curios.pw.toml` name, so `scripts/instance.py` leaves their jars out of the dev client's, dev server's and game tests' mods; the server pack and the shipped pack carry them as usual.
- A mod's config in `pack/config` holds only the keys the pack changes; the mod fills in the rest itself.
- The title's panoramas in `mod/src/main/resources/assets/minecraft/textures/gui/title/background/<set>/` are photographs of the world written by `python3 scripts/client.py panorama`, never drawn; a change to the land, the trees, the textures or the shader leaves them stale until it runs again.

## Seeing the game

Never wait by guessing: every driver step returns the moment its effect is done (the server's reply to a command, a freshly drawn frame, the world opened), and a step that does not finish within 60 s fails the batch and says where it stuck (`far`, `redraw` and each face of `panorama` count the 60 s from their last progress). `wait <ticks>` is only for watching something that has no end, such as a fade. Code that knows something failed says so in one line, `<what> failed: <why>`, and the drivers stop on it.

```console
$ python3 scripts/client.py start --fresh        # a fresh world in survival, the save play; --seed <n>, --world <save>, nothing for the title; --visible to use the user's screen
$ python3 scripts/client.py run seen '/backcountry body weight 55' 'shot extracted'
$ python3 scripts/client.py swap                 # compile and swap changed code into the running client
$ python3 scripts/client.py checkpoint <name>       # save the open world and keep a copy; restore <name> opens it again
$ python3 scripts/client.py stop
$ python3 scripts/client.py panorama             # grows seed 6 anew and photographs the title's panoramas from its lake shore, shader at Ultra, into the title's textures
$ python3 scripts/server.py start --fresh        # the dev server, which prints its port; run '<command>' answers through RCON
```

Each π session drives games of its own in `build/clients/<n>/` and `build/devservers/<n>/`, with its own ports; a shell outside π, `just play` and `just devserver` use `build/client` and `build/devserver`. The client runs muted and fullscreen on a hidden 1920 by 1080 screen (gamescope from the system) unless `--visible`.

| Step | Does |
|---|---|
| `/<command>` | Runs a command as the player and returns once the server has run it, with its replies under `chat` |
| `seen` | The body, the weather, the forecast and the alerts as the HUD and the Messenger show them, whether rain or snow falls where the player stands, the date, the Discord status the shipped pack would send, the action bar, the hotbar and the screen |
| `screen` | The open screen's class, title and widgets with their centres |
| `shot <name>` | A screenshot of the next drawn frame into the game folder's `screenshots/` |
| `press <text>` | Clicks the active button whose label holds the text |
| `click <x> <y> [right]` | Clicks on the open screen at GUI coordinates |
| `drag <x1> <y1> <x2> <y2>`, `scroll <x> <y> <notches>` | Drags with the left button or turns the wheel on the open screen at GUI coordinates |
| `point <x> <y>` | Moves the pointer to GUI coordinates, so a shot shows what hovering there shows, or keeps a hover off it |
| `key <name>` | `inventory`, `perspective` (F5) or `escape` (the pause menu) in the world; `left`, `right`, `enter`, `escape`, `tab` or a letter on a screen |
| `hold <key> <ticks>` | Holds `forward`, `back`, `left`, `right`, `jump`, `sneak`, `sprint`, `use`, `attack` or `binoculars`; `on` instead of the ticks keeps it down through the steps after it until `off` |
| `use`, `slot <n>`, `face <yaw> <pitch>`, `close` | A right-click, a hotbar slot, a facing, back to the world |
| `join <address>` | Leaves the world and joins a server |
| `kit [picks]` | Arrives from the ten items' screen with the picks named (`axe bow_saw ...`, `survivor/Kit`), or the driver's usual ten; the driver arrives with those on its own wherever a step finds the screen open |
| `pos`, `log`, `gui on\|off`, `particles all\|decreased\|minimal`, `wait <ticks>`, `quit` | Where the player stands, warnings and errors since the last `log`, the HUD, the particles, a watch, quitting |
| `scale <n>` | Sets the interface scale (2, 3 or 4) for the steps after it, the window staying as it is |
| `walk <x> <z>` | Walks to the column, jumping when blocked, and returns on arrival |
| `bench <seconds>` | Turns the camera once around and returns the average and lowest frames a second |
| `graphics <step> shaders on\|off` | Picks a step of the Backcountry page's Preset (`low`, `medium`, `high`, `ultra`) and the shader, as a player does in Video Settings |
| `far` | Waits until Distant Horizons has generated and drawn the far land around the player (`--mode shipped`) |
| `redraw` | Has Distant Horizons draw the far land again from its data, as a jump in the season or the snow needs while time is frozen, and returns once it is drawn |
| `sprint <ticks>` | Runs the world's own server ahead by the ticks and returns once it has caught up |
| `save` | Writes the open world to disk and returns once it is written |
| `panorama <name>` | Photographs the six faces of a panorama where the player stands into `screenshots/panorama/<name>/`, each at a field of view of 90 degrees once its terrain is drawn and the client's sky matches the server's, the square middle of the frame at 2,048 pixels |

Dev runs have `/backcountry body <field> <value>` (core, energy, stomach, water, weight, wetness), `/backcountry condition <condition>`, `/backcountry day <day>` (moves Ecliptic's calendar), `/backcountry weather clear|rain|snow|thunderstorm|blizzard` (today's weather from now to 06:00, warm or cold enough where the command runs), `/backcountry pretend join|leave <name>`, `/backcountry arrive` (the ten items' screen again, as a new survivor), `/backcountry registries <folder>` (`just registries`) and `/backcountry playthrough <name> <first_day> <days> <kcal_a_day> <work_kcal_a_day>`, which lives a survivor through game days where it runs (the `playthrough` skill).

## Mods

- packwiz marks a mod for both sides unless Modrinth says otherwise; set `side = "client"` in its `.pw.toml` when the server never needs it, so the server pack stays lean.
- SeedGen 0.9.1 counts a worldgen namespace with no mod of its own (Tectonic's `lithosphere`, WWOO's `wythers`) as a mod the player lacks and refuses to share the seed, so `SeedGenVersionMixin` reads a missing version as an empty one on both sides. SeedGen's client builds its own copy of the worldgen without what the server applies at start, so `SeedGenWorldgenMixin` and `SeedGenSeedMixin` apply Lithostitched's modifiers and seed, Biome Replacer's swaps and NeoForge's biome modifiers to it; after changing a worldgen mod or its config, `/backcountry worldgen` in a client started with `--mode shipped` must report the same fingerprint and 0 entries differing, since the game tests run without the far view.
- PandaLib is pinned at 0.6.0: Panda's Falling Trees 0.14.0 crashes at load with PandaLib 0.6.2. A dedicated server never receives the players' Falling Trees options under it and falls back to the defaults the pack keeps, so `PandaLibSyncMixin` drops the warning it logs at every chop. Falling Trees' search for a tree's logs never looks below the log hit and leaves a stump, so `FallingTreesTrunkMixin` starts it at the trunk's lowest log.
- The Roads More Travelled erodes no sand (`pack/config/trmt.json`): eroded sand dips under every step, which makes a beach a stumble.
- Critters n' Crawlers poisons whoever eats its raw game with vanilla's effects; `CncRawMeatMixin` cancels it, since the body's parasites decide what raw meat does.
- Lithium's campfire sleeping stays off (`pack/config/lithium.properties`): it stops ticking a campfire with nothing cooking, and the pack's fire burns, settles to coals and catches queued wood in that tick.
- More Culling hides a face behind any neighbour whose shape covers it, a block built with `noOcclusion()` included, so a block's shape is what its model draws (the Woodpile's follows its pieces): a shape larger than the model shows a hole through the floor or wall beside it.
- Snow layers and powder snow are in no motion-blocking heightmap, so whatever sets a survivor, an animal or the Arula'aq on the ground stands it on the snow's surface (`Snow.surface`), from where it sinks to its wading depth.
- A mixin into another mod's class that names client classes is a client mixin: as a common one it makes the dedicated server load those classes and crash. The headless boot (`scripts/boot.py`) fails on one.
- NeoForge (`pack/pack.toml`, `mod/gradle.properties`) stays at the newest version Prism's metadata lists (`https://meta.prismlauncher.org/v1/net.neoforged/index.json`), even when a newer one is out: a Prism instance cannot launch on a NeoForge that list lacks.
- A mod's starting item, chat greeting or pop-up is switched off, in its config where it has one, else by a mixin (`RiverEventsMixin`, `ToastComponentMixin`): the arrival kit is the design's alone (`design/systems.md` S10) and the screen tells only what the pack tells. Advancements are not announced in chat (`announceAdvancements` off in every new world).
- A mod that reads vanilla's state where the pack has its own is hooked to the pack's or switched off: Subtle Effects' breath follows the mod's air and its growl the body's stomach, and its fireflies and Particular's stay off, since Alaska has none.
- Complementary draws the northern lights where the pack's air is cold enough to snow (`AURORA_CONDITION` 2 in `generator/shader.toml`, the biome's rain or snow read through Ecliptic), and spirits lift on the same nights; neither has a months rule, since the shader cannot know the month.
- LambDynamicLights lights what is held and worn with the shader on too, and the shader's own held light is off (`generator/shader.toml`), since the Headlamp is worn and the shader lights only the hand.
- AmbientSounds' own wind is silenced (`pack/config/ambientsounds-client.json`) and `client/Wind` plays its wind sounds by the mod's wind, since AmbientSounds blows by biome and height whatever the day's wind.
- Dynamic FPS is off in every dev instance (`scripts/instance.py`), since the drivers wait on drawn frames.
- The Discord status is the mod's (`client/DiscordStatus`, `design/interface.md` I12), since Simple Discord RPC fills it from vanilla's day, weather and health, which are not the pack's. It borrows Discord's own Minecraft entry, as the pack has no Discord application, so the pack's name leads its first line; and only the shipped pack sends it, since agents run dev clients for hours.
- The exaroton deploy puts `scripts/exaroton/` over the server pack, so Simple Voice Chat shares the game's port there (`port=-1`): exaroton opens one port per server, while other hosts keep the mod's own.
