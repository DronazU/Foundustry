
package foundustry.world.contentRegister;

import foundustry.core.Vars;
import foundustry.graphics.Atlas;
import foundustry.log.Log;
import foundustry.types.Block;
import foundustry.types.Category;
import foundustry.types.item.Item;

public class Items {
    public static Item
            /** environment */
            unrefinedCopper, unrefinedIron, stone, coal,
            /** materials region */
            copperIngot, ironIngot, copperPlate, ironPlate, stoneBrick, glass, sand,
            /** items */
            conveyor, cornerConveyor, unloader, stoneFurnace, solidFuelDrill, tier1_assembler, lantern
                    ;

    public static void load() {
        // environment region
        unrefinedCopper = new Item("unrefined-copper") {{
            localizedName = "Необработанная медь";
            inventoryCraftable = false;
        }};

        unrefinedIron = new Item("unrefined-iron") {{
            localizedName = "Необработанное железо";
            inventoryCraftable = false;
        }};

        stone = new Item("item-stone") {{
            localizedName = "Камень";
            inventoryCraftable = false;
        }};

        coal = new Item("coal") {{
            localizedName = "Уголь";
            inventoryCraftable = false;
            flammability = 0.9f;
            explosiveness = 0.02f;
            fuelEnergy = 4000;
        }};
        // environment endregion

        // materials region
        copperIngot = new Item("copper-ingot") {{
            localizedName = "Медный слиток";
            inventoryCraftable = false;
        }};

        ironIngot = new Item("iron-ingot") {{
            localizedName = "Железный слиток";
            inventoryCraftable = false;
        }};

        copperPlate = new Item("copper-plate") {{
            localizedName = "Медная пластина";
            inventoryCraftable = false;
        }};

        ironPlate = new Item("iron-plate") {{
            localizedName = "Железная пластина";
            inventoryCraftable = false;
        }};

        stoneBrick = new Item("stone-brick") {{
            localizedName = "Кирпич";
            inventoryCraftable = false;
        }};

        glass = new Item("glass") {{
            localizedName = "Стекло";
            inventoryCraftable = false;
        }};

        sand = new Item("item-sand") {{
            localizedName = "Песок";
            inventoryCraftable = false;
        }};
        // materials endregion

        // items region
        conveyor = new Item("conveyor") {{
            requirements
                    .with(unrefinedCopper, 1)
                    .with(unrefinedIron, 1);
            craftTime = 0.5f;
            craftAmount = 2;
        }};

        cornerConveyor = new Item("conveyor_corner") {{
            requirements
                    .with(unrefinedCopper, 1)
                    .with(unrefinedIron, 1);
            craftTime = 0.5f;
            craftAmount = 2;
        }};

        unloader = new Item("unloader") {{
            requirements
                    .with(unrefinedCopper, 5)
                    .with(unrefinedIron, 4);
            craftTime = 3f;
            craftAmount = 1;
        }};

        stoneFurnace = new Item("stone-furnace") {{
            requirements.with(stone, 5);
            craftTime = 1f;
        }};

        solidFuelDrill = new Item("solid-fuel-drill") {{
            requirements
                    .with(stone, 5)
                    .with(unrefinedIron, 9);
            craftTime = 10f;
            category = Category.PRODUCTION;
        }};

        tier1_assembler = new Item("tier1_assembler") {{
            requirements
                    .with(stone, 10)
                    .with(unrefinedCopper, 8)
                    .with(unrefinedIron, 12);
            craftTime = 8f;
            category = Category.PRODUCTION;
        }};

        lantern = new Item("lantern") {{
            localizedName = "Фонарь";
            inventoryCraftable = false;
            category = Category.POWER;
        }};
        // items endregion

        for (Item item : Vars.items) {
            item.region = Atlas.find(item.name);
        }

        Log.info("Items loaded.");
    }

    public static void init() {
        conveyor.placeableBlock = Blocks.conveyor;
        cornerConveyor.placeableBlock = Blocks.cornerConveyor;
        unloader.placeableBlock = Blocks.unloader;
        stoneFurnace.placeableBlock = Blocks.stoneFurnace;
        solidFuelDrill.placeableBlock = Blocks.solidFuelDrill;
        tier1_assembler.placeableBlock = Blocks.tier1_assembler;
        lantern.placeableBlock = Blocks.lantern;

        conveyor.localizedName = Blocks.conveyor.localizedName;
        cornerConveyor.localizedName = Blocks.cornerConveyor.localizedName;
        unloader.localizedName = Blocks.unloader.localizedName;
        stoneFurnace.localizedName = Blocks.stoneFurnace.localizedName;
        solidFuelDrill.localizedName = Blocks.solidFuelDrill.localizedName;
        tier1_assembler.localizedName = Blocks.tier1_assembler.localizedName;
        lantern.localizedName = Blocks.lantern.localizedName;
    }

    public static Item getByBlock(Block block) {
        for (Item item : Vars.items) {
            if (item.placeableBlock == block) {
                return item;
            }
        }
        return null;
    }
}