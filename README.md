# Best Before — Canned Food & Drinks

**Canned food, drinks and campfire cooking for survival worlds and adventure maps.**

`Minecraft 1.20.1 · Forge & Fabric` · `1.21.1 · NeoForge & Fabric` · `Client & Server`

[Download 1.0](https://github.com/yab1oko/best-before/releases/tag/1.0) · [MPL-2.0 for code and CC BY 4.0 for original assets](LICENSING.md) · [Руководство на русском](README.ru.md) · [KubeJS example](examples/kubejs/startup_scripts/best_before.js)

---

## ✨ Overview

Best Before adds 15 kinds of canned food, packaged snacks, drinks and a configurable thirst bar. You can find supplies in villages, mineshafts, shipwrecks and outposts, or craft your own. Once you finish a can of spaghetti, you can use the same can to collect rainwater, brew tea or cook your next meal.

![Canned food and drinks](curseforge/gallery/01-best-before.png)

## 🧩 Features

**Food and drinks.** Cans come in three sizes, from a small tin of sardines to a large can of beef stew. You’ll also find chips, cereal, jerky, crackers, chocolate, gum and smoked sausage. Drinks include canned soda, bottled juice, kvass, milk and energy drinks.

<img src="curseforge/gallery/04-pantry.png" width="49%" alt="Packaged food"> <img src="curseforge/gallery/02-supper.png" width="49%" alt="Dinner by the campfire">

**3D models and animations.** Pull the tab on a soda, peel back a lid or tear open a bag of chips. Your character takes food out of a can with their free hand. If that hand is busy, they lift the can to their mouth. Both animations work in first and third person. In first person, liquid moves with the bottle and the bubbles in mineral water and lemonade rise faster when you open it.

<img src="curseforge/gallery/05-unwrapping.png" width="49%" alt="Opening a bag of chips"> <img src="curseforge/gallery/03-sparkling.png" width="49%" alt="Sparkling drinks">

**Thirst and dysentery.** Sprinting, desert heat and the Nether make you thirsty faster. Eating melon, berries or stew restores some water. Untreated water restores only half a drop and can give you dysentery. By default the risk is 40% in rivers, 100% in swamps and 80% elsewhere. A bottle keeps the risk of its original water source. The drops on your thirst bar turn yellow-green and drain faster while you’re sick. If you run out of water, you start losing health.

<img src="curseforge/gallery/06-water.png" width="49%" alt="Thirst and the canteen"> <img src="curseforge/gallery/07-dysentery.png" width="49%" alt="Dysentery">

**Reusable containers.** Carry four sips in a metal canteen, refill glass and plastic bottles or use a medium or large can as a cooking pot. You can heat up to four portions on one campfire. Each one comes off the fire when it’s ready. Heating an open can gives you extra saturation. You can reheat cold meals and drinks, too.

<img src="curseforge/gallery/10-campfire.png" width="49%" alt="Campfire cooking"> <img src="curseforge/gallery/08-tea.png" width="49%" alt="Brewing tea">

**Pet food and questionable supplies.** An open can of dog food heals your wolf for three hearts. Cat food does the same for your cat. You can eat it yourself if you’re desperate. Watch out for unmarked cans, moldy bread and sour milk. Spoiled items appear separately in loot. Fresh food keeps indefinitely.

<details>
<summary>Feeding a tamed wolf</summary>

![Feeding a wolf](curseforge/gallery/11-wolf.png)

</details>

## 🎮 How to use

**Opening and eating.** Hold right-click to open the package, release, then hold again to eat or drink. In Creative, look under Food & Drinks.

**Getting water.** Right-click a water source with an open bottle, canteen or empty medium or large can. To drink straight from the source, empty both hands, look down at the water and sneak for 1.5 seconds. To collect clean rainwater, look up outdoors and hold right-click with an open empty bottle or a suitable can for five seconds.

**Purifying and pouring.** Boil dirty water in a Best Before bottle or can over a campfire or in a furnace. You can also combine the filled bottle or can with paper and charcoal in a crafting grid. For a canteen or vanilla water bottle, carry paper and charcoal and sneak-right-click. To pour water, hold the receiving container in your offhand and sneak-right-click with the other one.

**Tea and coffee.** Start with clean water in a medium or large can. Unwrap the tea bag or open the coffee sachet, hold it in your other hand and hold right-click. Check the tooltip for the time left. A drink takes three minutes to brew or ten seconds on a campfire. The tea bag stays in the can until you drink. Larger servings, a full brew and heat all increase how much water you get back.

**Noodles, oatmeal and vegetable soup.** Start with the dry mix. Hold it in one hand and an empty medium or large can in the other, then hold right-click. Switch the packet for clean water and repeat. One sip from a canteen is enough. Right-click a lit campfire with the can and your meal will be ready in ten seconds.

<img src="curseforge/gallery/09-noodles.png" width="49%" alt="Instant noodles"> <img src="curseforge/gallery/12-inventory.png" width="49%" alt="Brewing time">

**Installation.** Install the mod on both the client and server. Use Forge or Fabric for 1.20.1 and NeoForge or Fabric for 1.21.1. Fabric also requires [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api).

| Minecraft | Java | Downloads |
| --- | --- | --- |
| 1.20.1 | 17 | [Forge](https://github.com/yab1oko/best-before/releases/download/1.0/best-before-forge-1.20.1-1.0.jar) · [Fabric](https://github.com/yab1oko/best-before/releases/download/1.0/best-before-fabric-1.20.1-1.0.jar) |
| 1.21.1 | 21 | [NeoForge](https://github.com/yab1oko/best-before/releases/download/1.0/best-before-neoforge-1.21.1-1.0.jar) · [Fabric](https://github.com/yab1oko/best-before/releases/download/1.0/best-before-fabric-1.21.1-1.0.jar) |

**Optional integrations.** With [Moves](https://www.curseforge.com/minecraft/mc-mods/moves), heavy stamina use drains more water. Brewed coffee and energy drinks speed up stamina regeneration. A [Cold Weapons](https://www.curseforge.com/minecraft/mc-mods/cold-weapons) kitchen or military knife in your offhand opens cans. Install [Roleplay Materials](https://www.curseforge.com/minecraft/mc-mods/roleplay-materials) as well to cut empty cans into scrap by sneak-right-clicking. The animations also work with Real First Person from [YBLK Features](https://www.curseforge.com/minecraft/mc-mods/yblk-features).

**For modpack authors.** Use `config/bestbefore.json` to adjust thirst, biome risks, brewing times and loot, or disable thirst altogether. [Custom Loot System](https://www.curseforge.com/minecraft/mc-mods/custom-loot-system) can use `#bestbefore:provisions` or smaller groups such as `#bestbefore:canned_food`. Set up custom drinks with colored liquid, bubbles and your own hydration values through JSON or [KubeJS](https://www.curseforge.com/minecraft/mc-mods/kubejs). For Fabric 1.21.1, use JSON.

*Opening sounds by [KALeigh0218](https://freesound.org/people/KALeigh0218/sounds/655921/) and [Sadiquecat](https://freesound.org/people/Sadiquecat/sounds/789028/) · CC0.*

[![Join Discord](https://media.forgecdn.net/attachments/description/1724512/description_d6ea1e33-5f50-48cf-bd13-42e59dbece97.png)](https://discord.gg/tXMBWwSuRp)

## More mods by yab1oko

- [Cold Weapons](https://www.curseforge.com/minecraft/mc-mods/cold-weapons)
- [Custom Loot System (CTS)](https://www.curseforge.com/minecraft/mc-mods/custom-loot-system)
- [Moves](https://www.curseforge.com/minecraft/mc-mods/moves)
- [Roleplay Materials](https://www.curseforge.com/minecraft/mc-mods/roleplay-materials)
- [YBLK Fashion](https://www.curseforge.com/minecraft/mc-mods/yblk-fashion)
- [YBLK Features](https://www.curseforge.com/minecraft/mc-mods/yblk-features)
- [YBLK NPC](https://www.curseforge.com/minecraft/mc-mods/yblk-npc)
- [YBLK Ships](https://www.curseforge.com/minecraft/mc-mods/yblk-ships)
- [YBLK Zones](https://www.curseforge.com/minecraft/mc-mods/yblk-zones)

## Feedback

Found a bug or have an idea for a new food or drink? Let me know on Discord at [yab1oko mods](https://discord.gg/tXMBWwSuRp).
