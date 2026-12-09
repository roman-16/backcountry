# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [3.17.0] - 2026-12-09

### Highlights

- **Cabins warm like real ones** - a room's air comes from the kilowatts its fires give against what its walls let out: three hardwood fireplaces on Low keep a big plank cabin near 18 °C at -19 °C, and a small log hut gets hot on one campfire.
- **Lakes freeze solid** - new ice thickens a step each freezing day however late it forms, and water plants and the water under a pier freeze with the rest.
- **A blind you can look over** - the Brush Blind is waist high, and the Guide tells the bait's whole rule.

### Changed

- A room's air comes from the heat its fires, a lit Smoker or furnace and the people in it give against what its walls let out by what they are made of and what lies behind them: a fire gives the room 2, 4 or 8 kW at Low, Steady and Hot, so three hardwood fireplaces on Low keep a 9 by 8 plank cabin near 18 °C at -19 °C, a small log hut gets hot on one campfire, and a room behind a shut door gets some of its neighbour's warmth.
- Handwork goes on at light 8 or more, up to 6 blocks from a torch or 7 from a fire.
- The Headlamp switches on below light 8 instead of 12, so it stays off and keeps its charge in a torch-lit room.
- The Brush Blind is a waist-high screen you look over while sneaking, and its recipe makes 2. A blind already standing two high is two blinds now: break the top one.
- The Guide's blind build, the bait message and Lure the Arula'aq tell the whole rule: the bait about 32 blocks from the blind, held in the Binoculars for 2 seconds from more than 24 blocks sneaking at a blind, or more than 48 without one, on about one night in four.

### Fixed

- Lake ice formed late in a cold spell, a hole broken in it included, staying the thinnest ice all winter and giving way under every step.
- Water plants and the water under a pier keeping holes open in lake ice all winter; the plants freeze in and come back at the thaw.
- A Food Cache shut in a cellar reading the weather's air instead of the cellar's, so food in it keeps only as a cellar keeps it.
- A door swung by a pressure plate leaving its room counted shut or open for up to 5 seconds.
- Standing by a lit Smoker warming no one.

## [3.16.0] - 2026-12-08

### Highlights

- **The Arula'aq comes most days** - on 3 days in 4 it gives a sign and waits until one of you can meet it; in winter its knocks come on the dark evenings and mornings you are awake for.
- **Its trail in the snow** - its prints and torn bark show on deep snow, and you hear the bark tear.
- **An open door lets the cold in** - a cabin with its door open or a wall broken cools over half a game hour, and the Messenger shows the air where you stand.

### Added

- The bark the Arula'aq tears cracks loudly enough to hear 48 blocks off, so you turn and find its prints.
- The server log says what the Arula'aq did each day without naming it: "Day 34: three knocks on a room at -289 64 2890, heard by Carinthia".

### Changed

- The Arula'aq gives a sign on 3 days in 4, and the sign waits until one of you can meet it: out in the open by daylight, or outdoors or awake in a room in the dark.
- The Arula'aq's night is the dark from sunset to sunrise instead of 20:00 to 05:00, so in winter its knocks and lures come in the evenings and mornings you are awake for, and a lured one leaves at sunrise; from mid-April to early August it neither knocks nor comes to bait.
- Answering the Arula'aq's knock brings it within the hour, one time in four.
- The Arula'aq's figure shows itself by daylight only.
- Mosquitoes bite at any hour from June to August, and never inside a closed room.
- An open door or a block broken out of a room lets its warmth out over about half a game hour, and it warms back from there once shut; the Warmth page shows "Cabin, open · 2 °C inside".
- The Messenger's Weather page and your Discord status show the air where you stand, "12 °C inside" in a room.

### Fixed

- The Arula'aq's prints and torn bark never appearing on snow.
- The Arula'aq's prints fading almost as soon as they were laid in a world where nights had been slept through.

## [3.15.0] - 2026-12-07

### Highlights

- **Lakes freeze** - every lake inland freezes in a cold spell, far ones and the basins the world calls ocean included; only the sea around the island stays open and salt.
- **Snow on slabs and stairs** - snow lies straight on a slab roof, a pier and stairs instead of floating above them.
- **Clothes from real skins** - a Fur Hat takes one fox pelt, hide clothes about half the hides, and coyotes, beavers and marmots give furs of their own.
- **Cold nights and icy water** - a night out in the cold and a swim in icy water cost what they really would.

### Added

- Coyote, Beaver and Marmot Pelts, furs for the Fur Hat and Fur Mittens; a marmot's take two.
- The Headlamp warns on the action bar at an hour left and when it goes out.
- The Heavy Hunting Bow says when you are too tired or too thin to draw it fully.

### Changed

- Every lake freezes below 0 °C wherever it lies, ones far from any player and ocean basins inside the island included; only water joined to the sea around the island stays open and salt, so the Camp Pot fills with fresh water at those basins.
- Walking no longer wears a trail through snow.
- A ration meal that goes over its share makes the next one smaller: "Dawn ration: none, the last meal covered it" when it covers it all.
- Recipes take the skins a real one does: the Fur Hat 1 Fox, Coyote or Beaver Pelt and Rawhide Strips, the Hide Hat 1 cured hide, the Poncho 3, the Coat 4, the Pants 4, the Fur Parka 4 and a Wolverine Pelt, the Hide Pack 2, the small tackle box 1 Scraped Hide, and 8 rabbit hides make a Scraped Hide.
- Every item weighs about what it really does: a torch, a knife, a hat or mittens 250 g, a door 16 kg, a chest 8 kg, stone and dirt 2 kg.
- Foxes come twice as often, up to 4 near you.
- Asleep you make less heat, a Sleeping Bag without the Sleeping Pad keeps half its warmth, and a cold night leaves you half rested ("Slept cold").
- In water to the waist clothes keep no warmth and the core cools at real rates, a minute in icy water bringing severe hypothermia; below freezing wet clothes dry only by a fire or in a warm room.
- An arrow lost against a block snaps instead of staying stuck where it can't be picked up.

### Fixed

- Snow floating half a block above slab roofs, piers and stairs: it fills the slab's block and lies on it.
- Pits in the snow around twigs, pinecones and other ground litter, and brown streaks where snow was trodden.
- Food tooltips in a cellar or a cache read the air outside; they read the food's own place, and "Keeps over a year here" past a year.

## [3.14.0] - 2026-12-07

### Highlights

- **Your Discord status** - while you play, your Discord profile shows the island's date, the air and sky where you stand and your team.
- **Snow that lies level** - snow covers beach kelp, shells, moss and bark mushrooms instead of leaving pits over them, and dense spruce stands look as snowy as lone trees.
- **The far view on the server** - your own machine draws the far land from the seed, as in singleplayer, instead of waiting for the server to send it.

### Added

- Your Discord status shows the island's date, the air and sky where you stand and your team, under Minecraft: "Backcountry · Day 34 · 4 Oct", "-12 °C, light snow · alone".
- Sneak + empty-hand click pours out what a Cooking Pot holds, its stew and its water: "Poured out 4 Moose Head Soup and 0.80 L".

### Fixed

- Snow lies level over beach kelp, shells, moss, cattails, driftwood and bark mushrooms instead of leaving pits over them.
- Dense spruce stands look as snowy as lone trees.
- On a server your own machine draws the far land from the seed, as in singleplayer, instead of waiting for the server to send it.
- A Cooking Pot holding stew says so when a food is clicked on it, and a spoiled stew reads "spoiled".

## [3.13.0] - 2026-12-06

### Highlights

- **An interior winter** - the whole island shares one air on Fairbanks' cold and light: winter days stay well below freezing, cold snaps reach about -43 °C, lakes freeze at 0 °C and midwinter has under 4 hours of daylight.
- **The Arula'aq shows itself** - a sign every couple of days, three knocks on your cabin wall at night, a tall shape standing in the open in sight; the first sign asks "What was that?" and opens an investigation in the Messenger's Tasks.
- **The Headlamp has its own slot** - worn over a hat or a hood, it comes on at sunset.

### Added

- The Headlamp has its own slot in Curios' panel and is worn there on arrival, over any hat.
- The Arula'aq knocks on a cabin's wall at night and leaves its prints round it by morning; step out within 30 seconds to see it walk off.
- The Arula'aq tears bark beside its tracks, higher than anything should reach.
- The first sign of the Arula'aq shows a "What was that?" toast and opens "The one that runs away", with the tasks "Something on the island" and "Gather proof".
- Print Cast, pressed with a Clay Ball and water on the Arula'aq's print, and Long Dark Hair, taken with the knife from its torn bark.
- Brush Blind (4 sticks, a cordage and 4 Spruce Needles): sneaking beside it hides you from the Arula'aq, and the Guide shows "A blind by the bait".
- The wind is heard outdoors from 24 km/h and howls in a blizzard, quieter under a roof.
- Geese, loons, ducks and wolves give Animal Fat, wolves and coyotes Game Guts, and ravens and gulls Raw Game.
- A Mouse Trap's right-click says how many caches it guards, and a guarded Food Cache says so.
- A Camp Pot or Water Bottle of spruce tea or birch sap is named for its drink, and JEI finds it.

### Changed

- Beach, lake, forest and cabin share one air and the same rain or snow, colder only with height.
- Winter follows Fairbanks: January about -17 °C by day and -27 °C by night, and no winter day above freezing; July reaches about 23 °C.
- Daylight follows Fairbanks: 3.8 hours at midwinter and 21.7 at midsummer.
- Lakes freeze at 0 °C or colder.
- Torches burn 4 game days and lanterns 8.
- The Headlamp comes on from sunset.
- Rations vary their foods from meal to meal.
- Animals carry fat by the season at an eighth of the real animal's: a moose up to 32 Animal Fat at the rut, a grizzly 64 before the den; a moose gives 4 bones.
- The Arula'aq gives a sign about every 2 game days, stands in the open in sight and stays 2 game hours.
- Snow settles as it lies, holding the lowland at about 1.5 to 2 blocks through the winter.
- Trail blazes are the colour of stripped wood.

### Fixed

- It no longer rains on the beach while it snows beside it, and winter days no longer reach 15 to 21 °C.
- The Arula'aq's knock is heard.
- Snow covers every forest, slab, stair and path alike, and no snowy edge shows inside a cabin.
- Land coming into view has the day's snow.
- Snow covers blood instead of leaving a hole, and burying grass no longer drops Plant Fibre.
- The blizzard's white-out no longer shows indoors.
- A campfire's warmth no longer reaches through the roof above it.
- The Smoker's and the campfire's lines fit their screens.
- A wounded moose runs from the hunter.
- Particular no longer greets in chat or adds its own breath, leaf snow, pollen and rainbows.

## [3.12.0] - 2026-12-06

### Fixed

- The Arula'aq wades in deep snow instead of standing buried to the neck, and never appears on water or in powder snow.
- A survivor arriving or respawning in deep snow stands in it instead of under it, and animals spawn on the snow.

## [3.11.0] - 2026-12-04

### Highlights

- **The long winter** - snow piles up from the weather, about 1.5 blocks deep in the lowland from January to March and up to 3 in the mountains, and melts in spring. Without Snowshoes you wade waist-deep, moose and wolves wade too, and hares and foxes run on top.
- **Sleep keeps the clock** - lie down from 20:00 and sleep 9 hours at most, so winter's long nights are lived through, not slept away.

### Added

- Snow piles up from the weather and melts by the air: about 1.5 blocks deep in the lowland from January to March, up to 3 in the mountains, half as deep under trees.
- Deep snow buries grass, flowers, berry bushes, saplings and ground litter, and each stands where it was once the snow melts or is dug away.
- Deep snow lies over slabs, stairs, fences, walls and paths, while fires, pots, racks, caches, traps and ice stay bare.
- Without Snowshoes a survivor sinks to half the snow's depth, never deeper than half their height.
- Heavy animals sink into deep snow like a survivor and wade at half speed; hares, foxes, stoats, wolverines, caribou, squirrels and birds run on top.
- A fall into deep snow loses an eighth of its damage for each layer.
- A block placed on loose snow takes its place instead of standing on it.
- A night under 7 hours costs spirits, and the spirits meter names "a short night" until 20:00.

### Changed

- Sleep goes by the clock: lie down from 20:00 and sleep 9 hours at most, waking by 09:00; earlier, the ground says "You can only sleep from 20:00".
- An hour awake in the dark costs four times the spirits it did.

### Fixed

- Lakes and rivers freeze in winter in every biome; the sea stays open.
- The sun no longer lifts spirits before sunrise or after sunset.
- The Arula'aq comes from 20:00 to 05:00 by the Messenger's clock.

## [3.10.0] - 2026-12-03

### Highlights

- **The Arula'aq** - big bare tracks that end in nothing, a knock in the night, and now and then a tall shape far off. Glimpse it through the Binoculars and the Messenger's Tasks open "The one that runs away", to lure it with smoked fish or an answered knock and study it from a distance.
- **A leaner island** - animals to eat come half as often again and fish a quarter as often, and no one carries Bear Spray any more.
- **Know what you carry** - every tooltip ends with its weight, and gear, materials and blocks say what they are for.

### Added

- The Arula'aq: rare tracks and knocks in the forest, a far glimpse that never fights or dies, and the optional task chapter "The one that runs away".
- Every item's tooltip ends with its weight: "2 kg" for one, "3 × 2 kg" and "6 kg total" for a stack.
- Gear, materials and blocks say in their tooltip what they are for; the packs say how many rows they open.
- The Headlamp shows its charge in a bar on its slot.
- Mice raiding a cache say in chat what they ate.
- An infected wound or burns say on the Messenger's Body page and in the health hover how long until they close, and a second bandage says "Already bandaged".
- The Fur Parka's hood shows over the head while no hat is worn, the Headlamp on top of it.

### Changed

- Animals to eat come half as often again, loons a quarter as often.
- Fish come a quarter as often: gill nets and tip-ups catch about one every 2 days, the fish wheel a salmon a day in the run and a whitefish or grayling every 4 days otherwise, and a rod waits four times as long for a bite.
- Birds give more feathers: grouse and ptarmigan 8, ducks 16, geese and loons 32.
- Rendered Fat needs no water in the Cooking Pot: every 2 Animal Fat give 1.
- Akutaq holds what goes into it: 960 kcal and 100 g fat.
- Every condition on the body panel wears spirits down, scurvy and wounds included.
- The Headlamp winds twice as fast: a full charge in 16 s.
- The stomach growls at most every 2 minutes.
- Middle-click sorting orders a container by item, the oldest food first, and comes out the same whoever sorts it.
- Lying in a bed is always seen in first person.
- Things weigh their own weight: a fish what it weighs, the Hide Pack 2 kg, a moose head 16 kg, the Sled 16 kg, the canoe 32 kg.
- The moose rut's alert reads "Moose rut begun: bulls are fat and may charge".
- Mittens sit on the hands as mitts, and the Fur Parka's icon shows its fur ruff.

### Fixed

- A wounded animal runs from its hunter instead of standing where it was hit.
- Hopping no longer outpaces walking under an overload.
- Smoke and pot steam leave at a Stone Chimney's top with a pot or rack between fire and chimney, and a Smoker's smoke does too.
- A moose head's tooltip says when it spoils.

### Removed

- Bear Spray: it is no longer issued, and cans already carried are gone. Standing still, a tree and the bow answer a charge.
- Wire Mesh, which nothing used.

## [3.9.0] - 2026-12-02

### Highlights

- **Shut the cellar door** - a Food Cache in a room closed on every side is out of bears' and wolverines' reach, and a dug cellar stays cool while you stand in it.
- **Carry what you find** - nothing stops at 32 kg any more: above it you walk slower the heavier the load, and can't sprint.
- **Rations that mind the body** - the dawn and dusk rations take fat when the day runs lean and something with vitamin C when it runs low.

### Added

- A cache shut in a room reads "Shut in a room: bears stay out"; bears and wolverines can't raid it, mice still can.
- Over 32 kg you walk slower, to three quarters at 48 kg, half at 64 kg and a quarter from 80 kg, and can't sprint; the body panel shows "Overloaded · 41 kg".
- JEI's Hunting page names where and when each animal lives, and its Gathering page where clay lies.
- Arrows say what each is for: broadheads kill cleanest, bone arrows need no flint, blunt arrows take small game and always come back.
- Killing an animal that gives nothing says so: "Nothing to take from the Sea Otter".

### Changed

- Rations eat food with vitamin C first while you run low, then fat until the day is a quarter fat, then what spoils soonest.
- The animals you eat come half as often: moose, caribou, goats, bears, beavers, marmots, porcupines, seals, hares, squirrels, grouse, ptarmigan, ducks, geese and loons.
- Handwork takes half the hours: a Fur Parka 4, mittens half an hour.
- A root cellar may be lined with cobblestone, stone bricks, planks or logs where the ground lies right behind them.
- Calcite, sandstone and dripstone break as slowly as stone; cobblestone stays quick.
- Raw Game cooks straight to Cooked Game on a fire and in the Smoker, and makes you sick only through parasites.
- A raid's chat counts all the meat the raider ate.
- The Camp Pot's crane, the Drying Rack, snares, deadfalls, nets and Tip-Ups turn to face you when set, and a Drying Rack over a fire stands on posts beside it.
- A teammate off to the side shows as a full dot at the locator bar's end.
- The heartbeat at low health is gone.

### Fixed

- A cellar no longer warms to 30 °C with two survivors standing in it: the ground takes their heat.
- The Stone Chimney closes flush with the roof, keeps rain off the fire and you, and lets the smoke out at its top.
- A stack held on the cursor goes into the pack's rows when the hotbar is full instead of falling to the ground.
- A carcass weighs what its animal weighs.
- A kill in water floats its carcass at the surface, and a kill in the air drops it to the ground.
- Looking up a carcass or a dried, smoked or salted food in JEI shows its own pages only.
- Holding right-click on unfinished handwork keeps the item still in hand.

### Removed

- Par-cooked Game.

## [3.8.1] - 2026-12-01

### Fixed

- Shift-clicking into a full pack moves what fits and says "Pack full · 32 kg" instead of freezing the game.
- Shift-clicking onto a stack already carried stops at 32 kg.
- A woodpile with a row only partly laid leaves no hole in the floor or the wall beside it, and its outline follows its pieces.

## [3.8.0] - 2026-12-01

### Highlights

- **Handwork** - clothing, packs, bows, snowshoes, boats and the camp's builds come out of the crafting grid unfinished and are worked on in hand over game hours, by daylight, a fire or the Headlamp, with a Handcraft skill that speeds it.
- **Windows in the weather** - rain runs down the glass, and frost, snow and fog gather on it in the cold.

### Added

- Big crafts take work: hide and fur clothing, mittens, the Hide Pack, the Sleeping Bag, the Gill Net, snowshoes, the hunting bows, the Moose Call, the Sled, the canoe, the Raft and the camp's builds come out of the crafting grid unfinished. Right-click one in hand to work on it in daylight, by a fire or lamp, or under the Headlamp; moving stops the work, and it carries on where it left off.
- The Handcraft skill, rising with every hour of handwork.
- Rain runs down windows, and frost, snow and fog gather on them in the cold.

### Changed

- The Bow Saw splits firewood and cuts planks for half the work, and only cuts wood faster than an axe.

### Removed

- Mending two worn tools into one in the crafting grid.

## [3.7.0] - 2026-12-01

### Highlights

- **Fly out** - once a survivor has lived a whole year, Fly out… under Live a whole year on the Messenger's Tasks page takes them off the island on a floatplane: the way to win.
- **Spring greens** - fiddleheads, fireweed shoots, spruce tips and dandelions carry vitamin C through May and June, before the berries ripen.
- **A winter trapline** - a Large Snare baited with Game Guts catches foxes and a Deadfall stoats, for Fur Mittens and the Fur Hat.
- **New neighbours** - sea otters float off the coast and stoats turn white in the taiga's winter.

### Added

- Fly out: once a survivor has lived a whole year on the island, Fly out… under Live a whole year on the Messenger's Tasks page takes them off on a floatplane, the run's summary reading "Flew out". The Messenger alerts on the day it becomes possible.
- Spring greens in May and June: fiddleheads from ferns, which make you sick 1 time in 2 raw and cook on a campfire, fireweed shoots picked from fireweed, and spruce tips from spruce leaves cut with a knife. Dandelions are food all year.
- Fireweed in the meadows, birch forests and taiga, young shoots in spring and magenta spikes in July and August.
- The Large Snare catches foxes, so a line of them through the winter gives Fox Pelts. The Winter task Trap a fox leads to Fur Mittens.
- Sea otters off the coast, and stoats in the taiga, brown in summer and white in winter. A Deadfall catches stoats, and 2 Stoat Pelts and a Cured Hide make Fur Mittens.
- The Messenger's Year page shows the spring greens and the shellfish blooms from June to August.
- The Food task Eat spring greens.

### Changed

- The Large Snare sets on any ground and takes Game Guts as bait. Beavers come only to one within 2 blocks of water.
- The rabbit is the Snowshoe Hare, and a snare's catch the Snowshoe Hare Carcass.
- The year's task is each survivor's own, Live a whole year, counting their days on the island.

### Removed

- Blisters and Exhausted: wet boots and long days awake no longer stop sprinting or cap energy, and the Body page no longer counts hours awake.

### Fixed

- A Tip-Up stands on a hole cut by the Ice Auger, and the hole stays open under it.
- The year's summary opens at the next join when the game closed before it showed.
- Large ferns drop crickets from June to August, as JEI says.
- A killed whale leaves no empty carcass.

## [3.6.0] - 2026-11-30

### Highlights

- **Builds that teach** - the Messenger's Guide lists each topic's builds beneath it, 19 in all from the Camp Pot over a fire to the Fish Wheel, each on its own page beside its steps and the blocks they need.
- **A closer look** - a step's new blocks drop in outlined, a build tilts and zooms as it turns, and Inside opens a cabin, a cellar or a snow shelter with your survivor standing in it.

### Added

- The Messenger's Guide shows 12 more builds: the Mouse Trap by a cache, the Camp Pot over a fire, the Birch Tap, a roof for the night, the Cooking Pot, the Small Snare on a hare run, the Large Snare by water, the Tip-Up on the ice, the Gill Net, the Fish Wheel, the cairn and the blaze.
- Task steps that make one of the Guide's builds have a Show the build button.

### Changed

- The Guide lists each topic's builds beneath it. A build fills the page beside its steps, with each step's blocks and what you hold of them, and opens finished.
- A step's new blocks drop into place outlined in green.
- You can tilt and zoom a build as well as turn it, Space and Enter step through it, and Inside opens the cabin, the fireplace, the root cellar and the snow shelter to show your survivor in them.
- The snow shelter is 2 by 2 inside, as small as it has to be to keep warm, the root cellar is dug into a hillside, and the Stone Fireplace stands in a cabin with its chimney through the roof.
- The Food Cache's lines point to the Guide's Tall cache and Root cellar.
- The Guide, the smoky-room help and the cabin task say a Stone Chimney vents a campfire too.

### Fixed

- A Camp Pot on a lit Stone Fireplace boils, and a Cooking Pot on one shows as lit and keeps its foods.
- The tall cache task ticks only once no ladder stands beside the poles.

## [3.5.0] - 2026-11-30

### Highlights

- **Builds in the Guide** - the Messenger's Guide shows the tall cache, the woodpile, the rack over a fire, the cabin, the fireplace, the root cellar and the snow shelter in the game's own blocks, step by step.
- **Tuned from the team's play** - a pack is full at 32 kg, bears swipe for 2 hearts, the Camp Pot holds 8 L and firewood burns twice as long.
- **Fish that keep** - fish on a Drying Rack over a fire don't spoil and dry in a day, and the Smoker cooks everything it smokes.
- **The island on the title screen** - a lake below a cliff wall, from a May dawn to a January night under the northern lights.

### Added

- Report a Bug, on the title screen and in the pause menu beside Mods, opens Backcountry's bug form on GitHub with your version, day, task and place filled in, and the logs folder to drag latest.log from.
- The Messenger's Guide shows its builds in the game's own blocks, step by step with ◀ ▶ and turned by dragging: the tall cache, the woodpile, the Drying Rack over a fire, the cabin, the Stone Fireplace, the root cellar and the snow shelter.
- A blackout says why on the black screen for as long as it lasts, and a thirst blackout says it in chat too.
- Parasites and a gut infection name the food or water they came from, in chat and on the body panel.
- Rabbit starvation's hover and the Food page count the fat days toward its cure.
- Unboiled water's tooltip says how often it makes you ill.
- Hovering a Food Cache line says what to do about it and where the Guide shows it.
- The title screen shows the island: a lake below a cliff wall at a May dawn, an autumn dawn and noon, a snowy January noon or a January night under the northern lights, one at random each start.

### Changed

- A pack is full at 32 kg: what would take you past it stays where it is ("Pack full · 32 kg"), and the repeating "Pack too full" is gone.
- The Camp Pot holds 8 L and boils in the same time.
- One drink from a bottle or pot takes what you are missing, up to all it holds.
- Grizzlies and black bears swipe for 2 hearts instead of 4.
- Meat and fish on a Drying Rack over a lit fire don't spoil and dry in a day; its screen shows a bar under each piece and fits the panel.
- The Smoker cooks everything it smokes, fish and offal too, so nothing smoked carries parasites.
- Firewood burns twice as long: a softwood piece 2 hours at Steady, hardwood 4.
- The stomach growls only while it is empty on a day you have eaten less than you burned.
- A felled tree falls from the ground up and leaves no stump.
- Sand no longer wears into eroded sand under your steps.
- A fish on the ground lies at the size of any dropped item.
- A night's sleep heals for the hours your water and energy lasted above a quarter.
- Cabins and cellars warm and cool through a slept night.
- A Cooking Pot cooks only the hours its fire burned, and its waiting foods age steadily.
- The northern lights show on nights with nothing falling where it is cold enough to snow, and lift spirits on exactly those nights.

### Fixed

- Opening a Drying Rack or hanging a piece no longer ages everything on it again.
- "Too tired to sprint" shows when you try to sprint.
- The Food Cache's lines no longer run over its buttons.
- The Cooking Pot's outline wraps the pot.
- The dawn ration always counts for the day it starts.

### Removed

- The pause menu's Give Feedback and Report Bugs, which led to Mojang.

## [3.4.0] - 2026-11-29

### Highlights

- **Simpler fishing** - what bites depends on the water, season, hour and bait, not an angler level, and every catch, through the ice too, is one strike and one click on the pull bar.

### Added

- The Messenger's Guide has a Fishing topic: which fish live where, which bait and hook take them, and when they bite.
- A whole fish cooks on the campfire, not only its strips.

### Changed

- Ice fishing: hold right-click to jig, click on "Bite! Strike!", then click on the pull bar; the jig bar, its combos and the long fight with the arrow keys are gone, and River Fishing's arrow keys are unbound.
- The island's fish live in every water that suits them, wherever it lies on the island.
- Chum salmon take fish strip, lake trout and pike take Game Guts, and pike bite as readily as other fish, biting through the line one time in 4.
- The fish card shows the island's date the fish was landed.
- Nelma are called Sheefish.

### Removed

- River Fishing's angler XP, levels and perks.
- The Fishing Journal; journals already made still open.
- River Fishing's update check, daily fish orders, the "Poaching!" message on nets, and its own worm drop when digging.

## [3.3.0] - 2026-11-29

### Highlights

- **New land grows only what the island keeps** - no volcanic rock, dripstone, moss beds, mud, lily pads or deep ore veins, and the forests' azalea, acacia and dark oak grow as birch and spruce.

### Changed

- The Bamboo Raft with Chest is the Raft with Chest, built of logs and drawn like the Raft.
- In new land, trees and bushes grow birch leaves where they had azalea and acacia leaves, spruce where they had dark oak, and dirt where they had rooted dirt.

### Removed

- Iron doors, iron trapdoors and iron bars; ones already placed stay.
- River Fishing's journal quests with their rewards, and the junk and treasure its bycatch hooked.
- From new land: volcanic basalt, blackstone and lava pools, dripstone, moss beds and carpets, mud, dead bushes, lily pads, Wilder Nature's hollow caches, and the iron and copper ore veins deep in the rock.

### Fixed

- The gravel pits no longer hold gold-flecked gravel, and the hot springs no longer grow amethyst.
- Two Messenger tasks no longer show a cut item: Field Notes shows the Binoculars, and the year's end a dandelion.

## [3.2.1] - 2026-11-28

### Fixed

- Cut items no longer show in the creative menu or its search.

## [3.2.0] - 2026-11-28

### Highlights

- **Everything in vanilla's look** - River Fishing's fish and tackle, the ground cover, the pack's own items and blocks, and every animal and bird are redrawn in vanilla's style, and River Fishing's screens use vanilla's grey panels.
- **Only what a survivor's year needs** - 293 items are gone: dyes and dyed blocks, decorative stone, decoration, and the lures and lines the island's rods can't take.

### Added

- Dandelions, poppies and alliums grow in the taiga, the birch forests and the meadows.

### Changed

- River Fishing's 22 fish, raw and cooked, their fillets and fish strip, and the Fishing Journal's pictures are drawn at vanilla's 16 pixels.
- River Fishing's rods, rigs, hooks, lines, bait, nets, keepnets, ice auger and ice hole are redrawn; the ice hole is see-through, and the tackle box and bait trap have new models.
- The pack's tools, weapons, clothing, gear and materials are redrawn; the hide clothing and the Hide Pack share one buckskin colour, and the knives and the bow saw are held like vanilla's tools.
- The pack's food, organs, fat, shellfish, berries, pelts and hides, the mods' meats and the pemmican are redrawn.
- The pots, the fireplace, the woodpile, the traps, the birch tap and the carcass are simpler models, and the berry bushes, the smoker and the cache are redrawn.
- Project: Vibrant Journeys' rocks, twigs, pinecones, bones, bark mushrooms, cattails and iron-flecked gravel are redrawn with simpler models.
- Every animal and bird is redrawn; the grouse, loon and ptarmigan are no longer tinted chickens.
- River Fishing's journal, keepnet, tackle box, rod and rig screens, fish cards, cast bar and jigging bar use vanilla's grey panels, slots, labels and tooltip frame.

### Removed

- Dyes and everything dyed: wool other than white, carpets, beds, banners and the loom, stained glass and panes, terracotta and glazed terracotta.
- Decorative stone: polished, chiseled, cut and cracked stone, bricks and tiles, clay bricks, smooth sandstone, and the slabs, stairs and walls of every rock but stone and cobblestone.
- Paintings, armour stands, decorated and flower pots, chains, hanging signs and River Fishing's trophy stand.
- Iron, raw iron, bone and dried kelp blocks, the lava and powder snow buckets, obsidian, bone meal, farmland, fish meal and fish oil, and the recipe for black dye from charcoal.
- River Fishing's artificial lures, tied lures and mormyshka, braided and fluorocarbon lines, the two largest hooks and the rod pods, which the stick and winter rods can't use.
- Foreign flowers, huge mushroom blocks, sea oats, seashells and sandy sprouts, and Wythers' farm fields and terracotta pools no longer generate.

### Fixed

- White and mixed wildflowers have green stems instead of grey.
- River Fishing's jigging bar shows its target zones and the moving marker in full.
- River Fishing's tackle box no longer shows "[Air]" above its screen, the keepnet's rotate hint fits its panel, and the journal's search box shows its cursor.

## [3.1.0] - 2026-11-27

### Highlights

- **Sleep anywhere** - At night, sneak and right-click the ground to lie down; the Sleeping Bag and Pad now decide how warm the night is, and a night too cold to survive is refused.
- **Every working block explains itself** - The Cooking Pot, Drying Rack and Woodpile open screens like the campfire's, and sneaking at any working block shows its progress.
- **Tougher bears** - A bear takes 3 arrows to the chest, 2 from the heavy bow, and charges whoever hit it.
- **Fat and food that make sense** - Fat roasts on the fire, the pot renders it in pairs, fish dries outdoors in summer, and food that made you sick says so.

### Added

- Sleep without gear: at night, sneak and right-click the ground with an empty hand to lie down where you stand. The Sleeping Bag keeps you warm while asleep and the Sleeping Pad keeps off the cold ground; when it's too cold to sleep through the night, lying down is refused.
- The Cooking Pot, the Drying Rack and the Woodpile open a screen like the campfire's, and sneaking at any working block shows its progress: pots, the rack, the woodpile, the smoker, the cache, traps and the fish wheel.
- Roasted Fat: Animal Fat roasts on a campfire in 30 seconds, with no parasites.
- Game Guts bait River Fishing's hooks and the Tip-Up, which catches twice as often baited.
- JEI shows each gathering entry's tool, sharpening, copying a map and lighting a fire, each animal's months and where it lives, and an information page for gear whose use isn't a recipe.
- A smoky room shows on the body panel, with how to clear it.
- Food poisoning names the food that caused it, and that food reads "Made you sick before" afterwards; a noted plant that poisons reads "Poisonous".

### Changed

- Bears take 3 arrows to the chest to drop, 2 from the heavy bow, and charge whoever hit them; an axe or a stray arrow only angers them.
- Meat, fish, offal and fat stack to 16.
- A brush with a campfire no longer burns you: only standing in it for a second does.
- Comforts hold spirits at the middle and good events lift them higher, settling back over days; illness wears them down.
- The Sleeping Bag is sewn from 3 cured hides and 2 cordage.
- Drying slows spoiling, so fish dries outdoors in summer, and the rack warns when a piece will spoil first.
- The Cooking Pot cooks a recipe's foods twice or three times over in one go, and says when a mix cooks nothing.
- The Moose Head spoils like raw meat.
- The Food Cache screen counts the days for everyone online and says how to keep raiders off and the food cool.
- Blacking out from exhaustion says why in chat, and a bear's raid says how to keep it off.

### Fixed

- Bear meat counts as meat: it smokes, dries and scents a cache.
- A Camp Pot lifted off the fire keeps how far it boiled.
- JEI's search box no longer covers the body panel.
- Voice chat connects on exaroton.
- Grass no longer drops barley, corn or pea seeds.

## [3.0.0] - 2026-11-27

### Highlights

- **Ten items of your own** - You arrive with the safety gear and choose ten items of eighteen, as on *Alone*; every new survivor chooses again.
- **A homestead for winter** - Sealed rooms hold a fire's heat, tall caches keep raiders out, and drying racks, salt and pemmican store the summer's food; lean meat alone now brings rabbit starvation.
- **Spirits and winter** - Spirits rise and fall with the day's comforts, and winter brings thin ice, numb hands, smothered fires and charging moose.
- **Knowing the island** - The Messenger's Year page shows the seasons ahead and its Notes page what you have found; draw a birch-bark map, blaze your trails, paddle a canoe and set a fish wheel among new animals and a coast full of food.

### Added

- A ten-items screen on arrival: the Satellite Messenger, Bear Spray, Med Kit, Water Bottle, Binoculars, Canvas Pack and Headlamp are issued, and you pick up to ten of 18 items, among them an Axe, a Bow Saw, a Ferro Rod, a Gill Net, a Hunting Bow, Tarps, a Sleeping Pad and Pemmican.
- G opens the worn slots for the back, neck and hands, and the pack, binoculars and mittens show on your body.
- JEI pages for every way the island gives things: gathering, dressing, the pots, the smoker, the drying rack, salting, the birch tap, the woodpile, traps and the fish wheel.
- Sealed rooms hold a fire's heat, and the Warmth page names the room and its air; a fire inside needs a smoke hole straight above it, or the room fills with smoke.
- The Stone Fireplace burns half the wood and the Stone Chimney carries its smoke; a snow shelter keeps you alive on your own heat, and a cellar dug into the ground stays near 4 °C.
- Rabbit starvation from lean meat without fat, with animals fattest in their season; Bone Marrow, Akutaq and Pemmican make up the fat.
- The Drying Rack dries meat and fish to keep for months, faster over a fire; sea water boils down to Salt in the Camp Pot, and salted meat keeps 8 times as long.
- Spirits, with a body line when high or low, a meter on the Body page and an SOS button that glows at the bottom.
- Bears and wolverines raid caches on the ground; a cache on 3 stripped logs is out of their reach and the mice's.
- Moose cows with calves in May and June and bulls in the rut may charge, mostly bluffing; a tree between you stops them.
- New ice is thin and breaks under a heavy load or a sled until it thickens; overflow slush on rivers, and breakup in April with an alert.
- Bare hands go numb in hard cold; Hide and Fur Mittens keep them warm.
- Snow sliding off spruce branches can smother a fire beneath them.
- The Fur Parka, its hood warm under a headlamp, the Fur Hat, and Fox and Wolverine Pelts.
- The Messenger's Year page: the usual temperatures, daylight and wet days for the months around now, and when berries, salmon, bears, the rut, mosquitoes, lake ice, migrations and birch sap come.
- The Messenger's Notes page keeps your field notes of animals watched through the binoculars or taken, fish landed and plants picked; sneaking at something not yet noted names it only "Unknown animal", "Unknown berries" or "Unknown mushroom".
- The Birch-Bark Map draws what you can see when you survey with charcoal in daylight, and copies share the drawing.
- Blaze trees with an axe while sneaking and pile rocks into cairns up to 3 high; a spruce blaze weeps Spruce Pitch for Pitch Tinder that catches in rain, torches, and Pitch Salve that heals a wound or burns within a day.
- Mountain goats, hoary marmots, red and Arctic foxes, coyotes, porcupines whose quills punish a bare hand, robins, sparrows, crows and sperm whales.
- Driftwood on the beaches, already seasoned; clams dug from sand and mussels on stony shores, which can poison, most in summer; goose nests by the lakes in May.
- A bark mushroom held to a fire smoulders for 2 hours and lights a cold fire without the bow drill.
- The Birch-Bark Canoe, faster than the raft, from birch bark, spruce roots and pitch.
- The Fish Wheel catches fish in a stream two blocks deep, up to 4 salmon a day in the run.
- Caribou migrate in big herds in late April and September with an alert, geese come twice as often in May and September, and hares follow a 4-year cycle.
- The Camp Pot is also made from 3 iron ingots and a stick.
- A Homestead chapter of tasks, and Guide topics on fat, spirits, shelter, ice, finding the way and the coast.

### Changed

- Start a new world for 3.0.0: survivors in an older world lose what they wore on the back and at the neck, and its land keeps the old iron ore and gold.
- The arrival kit is the issued gear and your picks; the Camp Pot, Pilot Bread, Sleeping Bag, line and hooks no longer come to everyone.
- Iron is dug, not mined: a shovel in iron-flecked gravel in birch pits and stream beds turns up Raw Iron.
- Light things weigh what they do: a hook 4 g, an arrow about 30 g, a square of Tarp 125 g.
- The moose rut lasts through October.
- Rabbit stew is cooked rabbit and a brown mushroom.
- Item frames and River Fishing's small tackle box and fishing journal take Scraped Hide.
- The first task is "Get an axe", and the kit's Axe counts.

### Removed

- Farming: seeds, crops, bread, hay, beetroot, potatoes, carrots, hoes and the composter.
- Sugar cane, paper, books, bookshelves and the lectern.
- The compass, the clock, vanilla's maps and the cartography table; the Birch-Bark Map replaces them.
- Gold, and leather with its armour.

### Fixed

- The Messenger's Tasks and Guide lists scroll to keep the chosen line in sight on small screens.

## [2.6.0] - 2026-11-26

### Highlights

- **Tracking game** - Big game leaves prints and droppings that lead to it: sneak and look at sign to read whose it is and how old, and stalk moose and caribou into the wind, which Plant Fibre shows.
- **A guide in the Messenger** - The Satellite Messenger's Guide page explains rations, caches, wolves and bears, water, fire, cold and the rest, and messages say why when something goes wrong.
- **Wolves and cold as in Alaska** - Wolves keep their distance unless you hit one, and a cold core is hypothermia, with frostbite only from hard frost.
- **The pack keeps your things** - Items thrown from the pack stay on the ground, and nothing shift-clicked, crafted or smelted into it vanishes.

### Added

- Big game leaves prints in snow, mud, sand and dirt and droppings on any ground; sneaking and looking at sign tells whose it is and how old, and each animal arrives with the trail it came by.
- Moose and caribou smell you from downwind and walk off; sneak and right-click with Plant Fibre to see which way the wind blows.
- A Small Snare on fresh hare prints in snow catches twice as often.
- The Satellite Messenger has a Guide page explaining rations, caches, wolves and bears, water, fire, cold, health, food, hunting and rock.
- Heart, liver, tongue and kidney cook on the campfire, and the Cooking Pot turns a Moose Head into 8 bowls of Moose Head Soup.
- Sneak and right-click pours a Water Bottle or Camp Pot out.
- Sneaking and looking at water names it sea, lake or stream water, and at a carcass tells how long scavengers leave it.
- The Messenger has two new tasks, Track an animal and Cook a stew.

### Changed

- Wolves keep their distance and never hunt survivors; a wolf you hit fights back with its pack.
- A cold core is hypothermia, and only bare skin in hard frost gets frostbite.
- The Camp Pot holds 4 L, and a hotter fire boils it sooner: 8 minutes on Low, 4 on Steady, 2 on Hot.
- Every food carries the water it really holds, so berries and meat count towards the day's water.
- Big game gives its share of meat: a timber wolf 12 pieces, a caribou 19, a black bear 19, a grizzly 48.
- A woodpile holds 16 pieces and fills a block, and full piles stack.
- Rock breaks slowly wherever it sits.
- The headlamp lights only in the dark, so its charge lasts the night.
- A night slept by the fire cooks what lies on it and boils the pot above it.
- Scavengers take an undressed carcass 2 days after it fell.
- Snare Wire is twisted from 2 iron nuggets, and the Hide Poncho takes 5 cured hides.
- Messages say why: an empty ration names where rations eat from, firewood says what seasoning does, raw food warns of parasites, and the Med Kit says what brings hearts back.

### Fixed

- Items thrown from the pack stay on the ground instead of jumping straight back in.
- Shift-clicking onto a stack in the pack keeps every item; crafted items and smelted ingots no longer vanish.
- Eating while too full stops at once instead of chewing on and on.
- Snare Wire and the Hide Poncho can be crafted: each shared its grid with another recipe.

## [2.5.0] - 2026-11-26

### Highlights

- **Finding your teammates** - While you both carry a Satellite Messenger, a bar at the top of the screen shows which way each teammate is, and facing them shows their name and distance.

### Added

- A locator bar at the top of the screen shows where each teammate is while you both carry a Satellite Messenger: a dot in their colour, an arrow when they are above or below, and their name and distance when you face them.

## [2.4.0] - 2026-11-26

### Highlights

- **Walking you can afford** - Walking, running, swimming and climbing cost what the same distance costs a person, so exploring no longer starves a survivor or empties their energy into blackouts.
- **Water you can trust** - Lake water makes you ill 1 time in 4 a litre and stream water 1 in 16, a day after the drink; boiled water is never topped up with lake water, and the Camp Pot shows when it is safe.
- **A fire you can tend** - A fire with nothing cooking on it burns down as it should, and its coals catch the firewood you lay in.

### Added

- Sneaking and looking at the Camp Pot shows how long it has left to boil, or "Boiled water · safe to drink"; looking at a campfire shows its burning time and how long each piece cooking on it has left.
- The Camp Pot shows its water, steams while it heats and rolls at a boil once safe.
- Every condition says in chat as it begins what it does and what cures it.
- The Food page shows how far you walked today beside Move.
- Land a fish has a Bait the hook step, and worms turn up on one dig in 8 on dry days too.
- A swing passes through grass and ferns to hit the animal behind them.

### Changed

- Unboiled water is lake water or stream water, its risk counted per litre and showing a day after the drink.
- A bottle holding boiled water drinks when aimed at a lake or stream, and refuses water from a pot that has not boiled.
- The first day's tasks start with the stone axe; Refill the Water Bottle comes after Boil water and fills from the boiled pot.
- Each ration says in chat what it ate.
- Food of one kind picked within a quarter day stacks.
- A hare gives 800 kcal, a duck 1,000, a goose or loon 3,000, a grouse 280 and a squirrel 240; rabbit stew holds its rabbit's kcal.
- Berry bushes bear as the date stands: on arrival only lingonberry bushes hold a few berries from last autumn.
- "You blacked out" says whether thirst or tiredness did it, and wood too green to catch says to dry it on a woodpile.

### Fixed

- The server no longer crashes when a player leaves, and joining players get the far land's seed again.
- Coals catch queued firewood, and a lit fire burns down, even with nothing cooking on it.

## [2.3.0] - 2026-11-26

### Highlights

- **Arriving on the coast** - Every survivor arrives on the island's ocean shore, facing the sea, and the sea is salt, so the first fresh water is a walk inland. Start a new world to see it.

### Changed

- Survivors arrive on the main island's ocean coast, facing the sea, at a spot each world draws from its seed. A new world is needed to see it.
- The sea is salt: the Water Bottle and the Camp Pot fill only at lakes and rivers.

## [2.2.1] - 2026-11-26

### Fixed

- Prism launches the pack again; 2.2.0 needed a NeoForge Prism could not download yet.

## [2.2.0] - 2026-11-26

### Highlights

- **Broad mountain ranges** - The island's mountains stand in a few broad ranges with rolling lowland full of rivers and lakes between them; start a new world to see them.
- **Binoculars** - Worn in a neck slot above the pack: hold C to see 8 times closer.
- **Tapping out** - SOS on the Satellite Messenger ends a survivor's year as on Alone, with the summary headed "Tapped out".
- **Graphics presets** - Video Settings opens on a Backcountry page whose Preset, from Low to Ultra, sets the shader, the draw distance and the far view together.

### Added

- SOS on the Satellite Messenger taps a survivor out, as on Alone: after one question the survivor leaves with the summary headed "Tapped out", and a new survivor arrives at the drop-off.
- Hovering over the hearts, the energy, the water or a line of the body panel with the inventory open names it and says what fills it.
- Frost creeps in from the screen's edges as the body grows cold.
- Video Settings opens on a Backcountry page: a Preset from Low to Ultra sets the shader's profile, the draw and simulation distance and the far view together, and Shaders switches the shader on or off.
- Binoculars, worn in a neck slot above the pack: hold C, or hold use with them in hand, to see 8 times closer. The empty neck and back slots show the outline of what they take.

### Changed

- Water is a row of droplets above the energy, and the hearts and energy sit where the XP bar was.
- The body panel reads "Body 35.5 °C · feels cold", and wetness wears a wet shirt instead of a drop.
- A, D, W, S and Space move through the Messenger's pages and tasks, beside the arrow keys and Enter.
- The shader is Complementary Reimagined; the Headlamp lights the way under it too.
- Save Hotbar Activator is unbound, so C is the binoculars' key.
- The island's mountains stand in a few broad ranges, with rolling lowland full of rivers and lakes between them. A new world is needed to see it.

### Removed

- Vanilla's tutorial hints, such as "Punch a tree".
- The recipe book's button.

## [2.1.0] - 2026-11-26

### Highlights

- **A Messenger that fills the screen** - Five named pages, Tasks, Weather, Warmth, Food and Body, the time of day in its header, and a line under every warning saying what helps.
- **A year of tasks, step by step** - 27 tasks in seven chapters walk a survivor from the first fire to 3 May, each step naming the items it needs and how to get them; the next step shows at the top left, and a finished task shows a toast.
- **Arriving as a survivalist would** - A Canvas Pack with a Sleeping Bag, fishing line and hooks; stone tools lashed from one rock, planks hewn with an axe, and bulky things taking more room.

### Added

- The next step of the tracked task shows at the top left, with the items it needs and how many you hold; a click on a task's Track button on the Tasks page follows it instead.
- A toast in vanilla's look for every task done, a team goal reached included.
- The Canvas Pack, worn on arrival, opens the row above the hotbar; the Supply Crate hands one to a survivor wearing no pack.
- The kit's Sleeping Bag, Mono Line and 4 hooks, so a Stick Rod fishes and a survivor sleeps from the first day.
- A click on an item a task needs opens its recipe in JEI.

### Changed

- The Satellite Messenger fills the screen: Forecast joins Weather, Nutrition and Rations become Food, Vitals and the conditions become Body, each condition shows what cures it, and the time of day replaces the signal bars.
- The Tasks page lists the year's chapters, First day, Camp, Food, Hunting, Before snow, Winter and The year, every one from the first day, beside the chosen task's steps; a task out of season reads "From June".
- The Hide Pack opens two rows.
- How many of an item fit in one slot follows its bulk: logs 4, cobblestone and firewood 8, planks, rocks and cordage 16, sticks 32, plant fibre, hooks and pilot bread 64, raw meat and fish 4.
- The stone axe, pickaxe, shovel and hoe are a Rock, a Stick and a Cordage.
- Planks come from a log stripped with the axe and the axe in the crafting grid; a log with its bark and the axe still split into firewood.
- Create New World offers Survival and Creative, shows Difficulty at Normal, keeps only the seed on the World tab and no Experiments, and goes straight to loading without the experimental-settings warning.
- The survivor stands still while the Messenger is open.
- Sneaking shows the mod under the name of what you look at, and every item's tooltip ends with its mod.

### Removed

- The "New tasks" alert.

## [2.0.1] - 2026-11-26

### Highlights

- **One address to import** - Import `https://roman-16.github.io/backcountry/Backcountry.zip` in Prism once more; from then on the instance follows every release by itself.

### Changed

- Prism imports the pack from `https://roman-16.github.io/backcountry/Backcountry.zip`, and the instance follows every release, majors included. An instance imported from `/1/` or `/2/` no longer updates: import the new address once.

## [2.0.0] - 2026-11-26

### Highlights

- **Alaska's island** - No caves, ore in the rock, Nether, XP, magic or machines; instead bears that act their season and mostly bluff, sows with cubs, the salmon run, new berries, spruce tea, birch syrup and a sled.
- **Tasks** - The Satellite Messenger opens on Tasks, walking each survivor through their first days, then setting the team's goals for winter and the year.
- **Real work, real calories** - Every activity burns what it would burn a real person, skills make work cheaper with practice, and the Nutrition page shows where the day's kcal went.
- **Company** - Voice chat between teammates within 48 blocks (V opens its menu), and teammates seen typing, sitting and moving with animations.

### Added

- Torches and lanterns burn down: a torch lasts 30 minutes and a lantern an hour, in hand too, with a bar on the slot; charcoal tops up a torch, Rendered Fat a lantern, and a spent lantern hangs dark until refilled.
- A search box in Controls, team marks on mouse button 5, and dark nights without the shader that step aside when it draws.
- The compass is made from iron and a glass pane and points north; the clock is gold and a glass pane; the lead is made from rope, and black dye from charcoal.
- Voice chat between teammates within 48 blocks, open from the first join; V opens its menu.
- Teammates show when they are typing, in a screen or idle, and survivors move, eat and drink with animations, their skins in 3D.
- Sit on slabs and stairs; F5 steps through an over-the-shoulder view, and U swaps the shoulder.
- What you pick up is listed at the top right, the hotbar bounces as items come and go, and sneaking shows the name of what you look at.
- Drag and scroll items between slots, sort a chest, a cache or your pack with a middle click, and keep walking with a screen open.
- Footprints in snow and sand, paths that wear where you walk and grow back, wakes behind the raft, and thunder that arrives after its flash.
- New sounds for screens, items and blocks, music that follows place, time and weather, sparks from fires and lamps, breath in cold air and a growling empty stomach.
- The far land fills in faster, and the game loads, draws and generates faster.
- The Satellite Messenger opens on a Tasks page: each survivor's first days, then the team's goals for winter and the year.
- Fire-making, Woodcutting, Butchering and Archery rise with use, each level making that work quicker and cheaper; the Vitals page shows them, and a new survivor starts over.
- Salmonberries in June and July, highbush cranberries from September into March, and white baneberries that poison.
- Spruce Tea against scurvy, from needles cut off spruce leaves with the knife and boiled in the Camp Pot.
- A Birch Tap gathers sap in April and May that drinks like water and boils down to Birch Syrup.
- Dead spruces in the taiga split into Softwood dry enough to burn from the first day.
- Fish frozen through at -16 °C or colder for a day carries no parasites raw.
- Sows with one or two cubs that charge anyone near them, and bears fishing the rivers from July that leave half-eaten salmon on the bank and defend it.
- The Sled, pulled on a lead, carries 27 stacks or a whole moose, gliding on snow and dragging on bare ground.

### Changed

- The island is a survivalist's: no caves, no ore in the rock but surface iron and gold-flecked gravel in the birch forests, no wild pumpkins, surface lava, honeybees or hazelnuts.
- River Fishing catches only Alaska's fish, with the stick rod in open water and the winter rod through the ice.
- Logs need an axe; the first is the stone axe from loose rocks and twigs.
- The water bar sits where the XP bar was.
- The pack's items and blocks are drawn in vanilla's style: outlines in their own darker colour, light from the top left, and bows, arrows and bottles that keep vanilla's string, feathers and glass.
- The shader is on from the first launch, with the pack's keys and settings: Shift sprints, Ctrl sneaks, FOV 80, GUI scale 3, Bright, full screen.
- The difficulty stays Normal, and F3 shows no coordinates.
- Every activity burns what the same time of it burns a real person, with load, snow, slope, wind and cold counted; snowshoes and a lighter pack save kcal, and the Nutrition page splits the day's burn by cause.
- Rations are larger to match, Lean 1,280, Normal 1,600 and Feast 2,048 kcal a meal, and the stomach holds twice as much.
- Grizzlies come at survivors in spring and autumn and otherwise only when surprised, most charges stop short with a roar unless you run or strike, and black bears flee except at food.
- Mushroom stew takes two brown mushrooms; with a red one it comes out Poisoned.
- Distant Horizons draws 1,024 chunks out, with no warnings in chat.

### Removed

- The Nether can no longer be reached, and dungeons, infested stone and every way to XP, enchanting, potions, redstone machines, swords, shields, metal armour, boats, breeding, taming and bone meal's growth are gone.
- JEI lists only what the island gives: no Nether, End, structure or exotic mod items, no spawn eggs, no Ecliptic Seasons gadgets, no River Fishing electronics, ponds or contracts.
- Advancements are hidden: L is unbound and the pause menu has no Advancements button.

## [1.0.0] - 2026-11-24

### Highlights

- **A year counted in calories** - Every survivor's body burns what a real day burns, shown by the energy bolts, the water bar and the conditions beside the hotbar, until extraction at BMI 17 ends the run with its summary.
- **Alaska's own weather** - Days, rain, snow and blizzards follow Anchorage's year, and the Satellite Messenger forecasts them three days ahead and alerts what is coming.
- **Living off the land** - Fires lit with a bow drill, food that spoils unless it is cached or smoked, bows, carcasses and hides, and traps and nets that work while you are away.

### Added

- The body counts every kcal: energy bolts take the hunger bar's place, a water bar sits above the XP bar, and conditions show their names right of the hotbar.
- Every food shows its kcal and fat, and eating stops when the stomach is full.
- The Water Bottle and the Camp Pot fill at any water, and the Camp Pot boils it on a lit campfire.
- Air temperature follows the season, the weather and the hour; shelter, wind, fire, wetness and the Hide Hat, Poncho, Coat and Pants set how cold the survivor gets.
- The weather is the pack's own: days warmer or colder than the season, rain where the air is above freezing and snow where it is not, thunderstorms in summer whose lightning starts no fires, and blizzards that close the view in, as often as Anchorage has them; `/weather` is refused.
- Infected wounds, blisters, frostbite, burns, scurvy, food poisoning, gut infection, parasites and exhaustion, cured with bandages from plant fibre and the Med Kit.
- The inventory is the hotbar alone; a Hide Pack worn on the back opens a row.
- The Satellite Messenger shows the Weather, a three-day Forecast, Warmth, Body, Nutrition and Vitals, and beeps and lights up with alerts for snow, thunderstorms and frost ahead, lost weight and a wasting body.
- At BMI 17 the survivor is extracted; extraction or death shows the run's summary with its weight curve, and a new survivor arrives at the drop-off with the kit, where the Supply Crate replaces a lost Satellite Messenger.
- The year runs 48 days from 3 May with Anchorage's daylight, and each 3 May shows the team's year.
- The Bear Spray drives off what attacks.
- Fire is made and kept: birch bark, tinder, cordage and a bow drill light a campfire that burns a queue of firewood on Low, Steady or Hot, banks coals for a relight, burns faster in the rain and can set a shelter alight when packed too full; a shovel or water puts it out.
- Logs split into softwood and hardwood with an axe; green wood is too green to catch until it has dried on a woodpile.
- The Headlamp arrives in the kit: wound by hand, worn on the head, dimming in deep cold.
- Food spoils by the temperature where it lies, telling how many days it has left here; spoiled food poisons.
- The Food Cache keeps the team's food, shows its kcal, days and scent, and feeds every survivor a Lean, Normal or Feast ration at dawn and dusk; mice raid it at night.
- The Smoker smokes meat and fish over dry firewood for 12 hours to keep them for months, and the Cooking Pot on a campfire cooks stews that also quench thirst.
- Mushrooms are food, blueberries and lingonberries ripen in their season, and crops grow only in the short summer, killed by frost.
- The Satellite Messenger has a Rations page with the next meal and the team's food stores in days.
- The spawn director places every animal out of sight in its habitat and season, fewer in the rain; no monster spawns.
- Hunting with the Knife, the Light and Heavy Hunting Bow and blunt, bone and broadhead arrows: only a hit to the chest kills big game outright, others wound it into a blood trail; the Moose Call works in the rut, and the Messenger alerts when the rut begins and the bears feed.
- Every animal leaves a carcass to carry or dress with the knife into meat, organs, fat, pelts and the moose's head; pelts become scraped and cured hides and rawhide strips for the hide clothing, the Hide Pack and snowshoes for deep snow.
- Grouse, ptarmigan white in winter, loons calling at dusk, and summer mosquitoes by the water that cost sleep.
- Rope, snare wire, wire mesh, stakes and crossbeams build snares, deadfalls, mouse traps that keep mice off caches, gill nets and tip-ups that catch while the survivor is away; crickets and worms for bait.
- River Fishing's catches give kcal by their weight, follow the island's seasons and sky, count in the summary, and late salmon are spawned out.
- A raft of logs and rope that can pitch its rider off in the wind, and lakes that freeze in the cold and thaw in spring.
- Under the shader, a blizzard whites out the view as it closes in without it.
