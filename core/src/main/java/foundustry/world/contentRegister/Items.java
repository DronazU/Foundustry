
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
            copperIngot, ironIngot,
            /** items */
            conveyor, cornerConveyor, unloader, stoneFurnace, solidFuelDrill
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
        // materials endregion

        // items region
        conveyor = new Item("conveyor") {{
            localizedName = Blocks.conveyor.localizedName;
            requirements
                    .with(unrefinedCopper, 1)
                    .with(unrefinedIron, 1);
            craftTime = 0.5f;
            craftAmount = 2;
        }};

        cornerConveyor = new Item("conveyor_corner") {{
            localizedName = Blocks.cornerConveyor.localizedName;
            requirements
                    .with(unrefinedCopper, 1)
                    .with(unrefinedIron, 1);
            craftTime = 0.5f;
            craftAmount = 2;
        }};

        unloader = new Item("unloader") {{
            localizedName = Blocks.unloader.localizedName;
            requirements
                    .with(unrefinedCopper, 5)
                    .with(unrefinedIron, 4);
            craftTime = 3f;
            craftAmount = 1;
        }};

        stoneFurnace = new Item("stone-furnace") {{
            localizedName = Blocks.stoneFurnace.localizedName;
            requirements.with(stone, 5);
            craftTime = 1f;
        }};

        solidFuelDrill = new Item("solid-fuel-drill") {{
            localizedName = Blocks.solidFuelDrill.localizedName;
            requirements
                    .with(stone, 5)
                    .with(unrefinedIron, 9);
            craftTime = 10f;
            category = Category.PRODUCTION;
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