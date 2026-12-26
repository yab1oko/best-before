# Best Before — Canned Food & Drinks

Open a tin of beans, pull the tab on a soda, or fill a canteen at the river. Best Before adds packaged food, drinks and thirst to Minecraft. You can see the lid lift and the water move as you tilt a bottle.

## Food and drinks

- Small, medium and large cans, from sardines to spaghetti.
- Chips, cereal, crackers, jerky, chocolate, cookies, mint gum, smoked sausage and energy bars.
- Sodas, juice, milk, coffee and energy drinks, sparkling mineral water, plus kvass and berry juice in glass bottles.
- Reusable bottles, a canteen and empty tins. Medium and large tins can hold water.

## Staying hydrated

Drink straight from a water source or fill a container. Untreated water can cause dysentery. Boil water in a furnace or over a campfire, or use a filter. The thirst bar turns yellow-green during dysentery. Brew tea or coffee directly in a medium or large can. Unwrap the tea bag or tear open the instant coffee first. Hold the opened ingredient and at least four units of clean water in the can, then hold right-click to brew. Drinking returns the same type of container.

Tea and coffee steep in three minutes, or ten seconds on a lit campfire. Hover over the item to see how much time is left. The tea bag stays in the can until your last sip. You can drink early for less hydration. Larger servings and hot drinks restore more water. Coffee only grants caffeine once brewed.

For instant noodles, oatmeal and vegetable soup, hold the dry packet and an empty medium or large can in separate hands. Hold right-click to add the mix. Repeat with clean water from an open bottle, canteen or another can. This takes four units of water. Place the filled can on a lit campfire for ten seconds. Eating returns the empty can.

Four portions fit on one campfire. Each drops separately and steams for a minute. To reheat a cooled meal or drink, put it back on the fire for five seconds. Change steeping, cooking, reheating and cooling times in `config/bestbefore.json`.

Pour water between vessels or hold up an empty bottle in the rain. Heat opened cans on a campfire for more saturation.

## For modpack authors

Supplies can appear in village, mineshaft and shipwreck chests. Disable this in `config/bestbefore.json` if you manage loot yourself. The same file controls thirst, biome risks, HUD position, recipes and custom drinks. On supported loaders KubeJS startup scripts can register additional drinks and set individual biome risks. Custom drinks can use glass or plastic bottles with moving liquid, a custom color and optional bubbles.

Use `#bestbefore:provisions` for the general supply pool. For separate chances, choose groups such as `#bestbefore:small_cans`, `#bestbefore:snacks` or `#bestbefore:canned_drinks`. Pet food, questionable food and dirty water have separate tags. The tags work with Custom Loot System and vanilla datapacks.

## Installation

Install the matching file on the server and each client. Choose Forge or Fabric for Minecraft 1.20.1, and NeoForge or Fabric for Minecraft 1.21.1. Fabric requires Fabric API.

Upgrading from Survival Provisions? Back up the world and replace the old JAR. Use `bestbefore` for new item and tag IDs. Previous item tags under `tinandtide` still refer to the same groups.
