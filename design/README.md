# Design

What Backcountry is, decided before anything is built. Each document keeps its **Settled** decisions apart from its **Open** questions, numbered so an answer can name them.

## Now

**M1 Repo, tooling, world** to **M19 Reading the land** are built, M1 to M12 balanced by automated playthroughs (`playthrough` skill) and by the team's plays on the server, which set walking by distance, water by its source and from food, the Camp Pot's size, wary wolves, hypothermia apart from frostbite, the meat of every animal, the berries' season, a pack full at 32 kg, bears that hit softer, smoke that keeps fish on the Drying Rack and firewood burning 2 hours a piece. **M20 What the island gives** to **M26 Island life** are built and wait for the next play and a year's playthrough for the fat, spirits and kit numbers. The rest of the `playtest` skill's rows wait for the next play. **M27 Simple fishing**, **M28 Builds in the Guide**, **M29 Builds that teach**, **M30 Spring and the floatplane** and **M31 Handwork and windows** are built and wait for the next play.

## Milestones

Each milestone ends playable, with `just lint` and `just test` green.

| Milestone | Builds |
|---|---|
| M1 Repo, tooling, world | The pack and its tooling, the island (`world.md`), cold biomes, no structures, surface iron and the mining rule, the drop-off |
| M2 Body | The kcal body with data for every food of every jar, energy, weight and BMI, water with the Water Bottle and the Camp Pot boiled on a campfire, the climate curve, temperature, wetness, clothing and the Hide Pack (from vanilla leather and rabbit hide until M6), plant fibre and the bandage, sleep, conditions, the hotbar, the HUD, the Satellite Messenger with its Warmth, Body, Nutrition and Vitals pages, the Supply Crate, the Bear Spray, the year's calendar and daylight, extraction, death, the summary, the team; game tests and the dev drivers (`systems.md` S1, S2, S5, S10) |
| M3 Satellite Messenger | The Weather and Forecast pages and the alerts, the mod's weather and forecast around the climate curve (S3, S4) |
| M4 Fire and wood | The bow drill, the campfire screen, firewood and seasoning, fire spread (S6) |
| M5 Food | Spoilage, the cooking pot and stand, the hanging pot, the smoker, the food cache, rations and the Messenger's Rations page, mice, berries, farming (S7) |
| M6 Hunting | The spawn director with fewer animals about in rain, seasonal events and their alerts (bears feeding heavily, moose rut begun), strength, bows and arrows, organ hits, blood trails, carcasses, cuts, hides with the hide clothing and the Hide Pack made from them, rawhide snowshoes, the mod's birds and mosquitoes (S8) |
| M7 Traps, fishing, water | The material chain from cordage on, traps, bait, River Fishing's kcal, season, weather and catches counted in the summary, the raft (S9) |
| M8 The year | Balance from playtests: the first week, a winter, a whole year; the frame rate bench; the walking dev driver and the `playthrough` skill |
| M9 Tasks | The Messenger's Tasks page: the first days and the year's goals (S11, I2) |
| M10 The body measured | Every activity's kcal by the game time it fills at real rates, with load, terrain and snow, slope, wind, cold, clothing, digestion and sleep; skills; the rations and the energy bar rescaled; the playthroughs run again (S1) |
| M11 Forage | Spruce tea, salmonberries, highbush cranberries and baneberries, the mushroom stew, dead spruces, birch sap and syrup, frozen fish (S6, S7) |
| M12 Bears and the sled | The grizzly's temper by season and surprise with its bluff charge, sows with cubs, bears at the salmon run, the timid black bear; the sled (S8) |
| M13 A survivalist's island | What a survivalist in Alaska would not meet or do cut from vanilla and every mod: no caves or ore in the rock, no Nether, XP, magic, machines or exotic gear, Alaska's fish only, logs that need an axe, torches and lanterns that burn down, a locked Normal difficulty (S6, S12, `world.md` W3); the pack's keys, first-launch settings, Ping Wheel's marks and dark nights (`interface.md` I8, `production.md`) |
| M14 Company and comfort | Voice within earshot, teammates' typing and screens, sitting, animated players, the pick-up list, the animated hotbar, Jade's name while sneaking, dragging, sorting and walking with screens open, footprints and worn paths, wakes, thunder by distance, new sounds and music, breath by the air and a growl by the stomach, the far land from the seed and the speed mods (`systems.md` S1, S5, S10, `world.md` W5, `interface.md` I1, I8, `production.md`) |
| M15 The Messenger and the tasks | The Messenger full screen with five named pages and what helps under each warning, the clock; the year's tasks in seven chapters of steps with items, the tracker and the toasts; the Canvas Pack, the Sleeping Bag, line and hooks in the kit; lashed stone tools, hewn planks and bulk by stack size; Create New World as the pack plays (`systems.md` S1, S4, S6, S9, S10, S11, `interface.md` I1, I2, I8) |
| M16 Clearer screens | Water as droplets above the bolts, the body panel's words and every HUD element named on hover, frost at the screen's edges when cold, no vanilla tutorial or recipe book, the Messenger by the movement keys and SOS to tap out, the Backcountry Preset in Video Settings with Complementary Reimagined, the island on the title screen (`interface.md` I1, I2, I7, I8, `systems.md` S10, `production.md`) |
| M17 Binoculars | The Binoculars in the kit, worn in the neck slot above the pack and looked through with C or in hand at 8× (`systems.md` S1, S8, S10, `interface.md` I8) |
| M18 The team's positions | The Messenger shares each teammate's position on the locator bar at the top of the screen (`systems.md` S4, `interface.md` I1) |
| M19 Reading the land | Sign: prints and droppings that age, back-trails behind placed big game; scent on the wind with Plant Fibre to read it; hare runs for snares; the Messenger's Guide and the why said at the moment; offal cooked and moose-head soup; the 4 L Camp Pot boiling by the fire's heat (`systems.md` S1, S4, S7, S8, S9, S11, `interface.md` I1, I2, I3) |
| M20 What the island gives | The safety gear and ten items of the survivor's choosing on arrival; iron dug from gravel with a shovel; farming, sugar cane, paper and books, the compass, the clock and vanilla's maps, gold and leather cut; the worn slots, back, neck and hands, in Curios' panel; the pack's own JEI pages for every way the island gives things (`systems.md` S1, S6, S7, S10, S12, `interface.md` I8, I9, `world.md` W3) |
| M21 Rooms and fire | Sealed rooms that hold their heat, the smoke hole, the Stone Fireplace and Chimney, the snow shelter and the root cellar (`systems.md` S5, S6, `interface.md` I2, I4) |
| M22 Fat and preserving | Rabbit starvation and the animals' fat by season; pemmican, akutaq and bone marrow; the Drying Rack; sea salt and salting (`systems.md` S1, S7) |
| M23 Spirits | Spirits that rise and fall with the day's comforts and hardships, a body line when high or low, the Messenger's meter and the SOS glow at the bottom (`systems.md` S1, S4, `interface.md` I1, I2) |
| M24 Raiders and winter dangers | Bears and wolverines at ground caches and the tall cache, moose charges, thin ice, overflow and breakup, numb hands and mittens, snow off the spruce, the Fur Parka and the Fur Hat (`systems.md` S1, S5, S6, S7, S8, S9) |
| M25 Field notes and maps | The Messenger's Year and Notes pages, names unknown until noted, the Birch-Bark Map, blazes and cairns (`systems.md` S4, S13, `interface.md` I1, I2, I10) |
| M26 Island life | Goats, marmots, foxes, coyotes, songbirds and crows, whales and porcupines; driftwood, clams, mussels and goose nests on the coast; the tinder fungus, spruce pitch with its salve, tinder and torch; the Birch-Bark Canoe; the Fish Wheel; the caribou and geese migrations and the hare cycle; the Homestead chapter and the Guide's new topics (`systems.md` S6, S7, S8, S9, S11, `world.md` W6) |
| M27 Simple fishing | No angler levels, XP or perks; one short strike and pull to land a fish through the ice as in open water; the Fishing Journal cut for the Messenger's Guide topic Fishing; Alaska's fish in all the island's water that suits them; chum salmon on fish strip, Game Guts for burbot, lake trout and pike, a pike biting through one line in 4; River Fishing's update check, daily orders, poaching on nets, second worm drop and real-world date gone; a whole fish cooks (`systems.md` S4, S9, S12, `interface.md` I8) |
| M28 Builds in the Guide | The Messenger's Guide shows the builds it teaches in the game's own blocks, step by step and turned by dragging: the tall cache, the woodpile, the Drying Rack over a fire, the cabin and its smoke hole, the Stone Fireplace and Chimney, the root cellar and the snow shelter; the Food Cache's lines point to them (`interface.md` I2, I5) |
| M29 Builds that teach | Each build of the Messenger's Guide under its topic in the list, drawn big beside its steps, the step's blocks with what the survivor holds and its why, the new blocks dropping in outlined, turned, tilted and zoomed, Inside to see into a room, the survivor for scale; 12 more builds (the Mouse Trap by a cache, the Camp Pot, the Birch Tap, the roof for the night, the Cooking Pot, both snares, the Tip-Up, the Gill Net, the Fish Wheel, the cairn and the blaze) and the 7 before corrected to the game's rules; Show the build on the Tasks page; the Food Cache's lines pointing at the build; the tall cache task only out of raiders' reach; pots working on the Stone Fireplace (`interface.md` I2, I5, `systems.md` S4, S6, S7, S11) |
| M30 Spring and the floatplane | Flying out on the floatplane after a survivor's own year, and the year's summary kept until it has opened; spring greens (fiddleheads, fireweed shoots, dandelions, spruce tips) and fireweed on the land; foxes in the Large Snare baited with Game Guts, the Snowshoe Hare by name; sea otters off the coast and stoats in the deadfall; greens and shellfish blooms on the Year page; the Tip-Up on an auger hole; conditions without blisters or exhaustion (`systems.md` S1, S2, S4, S7, S8, S9, S10, S11, S13, `interface.md` I1, I2, I7, `world.md` W3) |
| M31 Handwork and windows | Big crafts come out of the grid unfinished and are worked on over game hours, by light, with a Handcraft skill: clothing, the packs and the Sleeping Bag sewn, the Gill Net knotted, the snowshoes, bows and Moose Call carved, the boats, the Sled and the camp's builds built; rain, frost and fog on windows (Weather Glass); no mending two worn tools into one; the Bow Saw splitting for half the work (`systems.md` S1, S12, S14, `interface.md` I2, I11, `mods.md`) |

## Documents

| Document | Holds |
|---|---|
| `vision.md` | What the pack is and what the player does |
| `world.md` | The island, its climate and what stands on it |
| `systems.md` | Every mechanic with its edge cases |
| `interface.md` | The HUD and every screen |
| `mods.md` | Every mod in the pack and why, and those left out |
| `production.md` | How the pack reaches its players, and the performance budget |
