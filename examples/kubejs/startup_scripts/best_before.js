// KubeJS startup_scripts. Install on the server and all clients, then restart.
const BB = Java.loadClass('dev.yab1oko.bestbefore.BestBefore')
StartupEvents.registry('item', event => {
    event.create('pine_fizz').displayName('Хвойный лимонад').maxStackSize(1)
        .texture('bestbefore:item/pine_fizz')
    // Item ID, water, food, disease risk (%), glass/plastic, #RRGGBB, bubbles
    BB.physicalDrink('kubejs:pine_fizz', 7, 1, 5, 'glass', '#53BF80', true)
    BB.risks(40, 100, 80) // Rivers, swamps, other biomes
    BB.biomeRisk('minecraft:frozen_river', 25)
    BB.food('minecraft:apple', 2)
})
