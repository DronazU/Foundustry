
package foundustry.world.contentRegister;

import foundustry.core.Vars;
import foundustry.graphics.Atlas;
import foundustry.log.Log;
import foundustry.types.Block;
import foundustry.types.Category;
import foundustry.types.item.Item;

public class Items {
    public static Item

            unrefinedCopper, unrefinedIron, stone, coal,
            /** materials region */
            copperIngot, ironIngot, copperPlate, ironPlate, stoneBrick, glass, sand,

            conveyor, unloader, router, stoneFurnace, solidFuelDrill, tier1_assembler, lantern,

            itemDestroyer
                    ;

    public static void load() {
        // environment region
        unrefinedCopper = new Item("unrefined-copper") {{
            localizedName = "Необработанная медь";
            description = "Медная руда. Плавится в печи в медные слитки.";
            inventoryCraftable = false;
        }};

        unrefinedIron = new Item("unrefined-iron") {{
            localizedName = "Необработанное железо";
            description = "Железная руда. Плавится в печи в железные слитки.";
            inventoryCraftable = false;
        }};

        stone = new Item("item-stone") {{
            localizedName = "Камень";
            description = "Природный камень. Используется в строительстве и рецептах.";
            inventoryCraftable = false;
        }};

        coal = new Item("coal") {{
            localizedName = "Уголь";
            description = "Горючее ископаемое. Топливо для печей, буров и других машин.";
            inventoryCraftable = false;
            flammability = 0.9f;
            explosiveness = 0.02f;
            fuelEnergy = 3500;
        }};
        // environment endregion

        // materials region
        copperIngot = new Item("copper-ingot") {{
            localizedName = "Медный слиток";
            description = "Очищенная медь. Сырьё для медных пластин и механизмов.";
            inventoryCraftable = false;
        }};

        ironIngot = new Item("iron-ingot") {{
            localizedName = "Железный слиток";
            description = "Очищенное железо. Сырьё для железных пластин и конструкций.";
            inventoryCraftable = false;
        }};

        copperPlate = new Item("copper-plate") {{
            localizedName = "Медная пластина";
            description = "Тонкий медный лист. Применяется в точных механизмах и приборах.";
            requirements.with(copperIngot, 1);
            craftTime = 0.5f;
            craftAmount = 2;
        }};

        ironPlate = new Item("iron-plate") {{
            localizedName = "Железная пластина";
            description = "Тонкий железный лист. Используется в производстве машин.";
            requirements.with(ironIngot, 1);
            craftTime = 0.5f;
            craftAmount = 2;
        }};

        stoneBrick = new Item("stone-brick") {{
            localizedName = "Кирпич";
            description = "Обработанный камень. Прочный строительный материал.";
            inventoryCraftable = false;
        }};

        glass = new Item("glass") {{
            localizedName = "Стекло";
            description = "Прозрачный материал из песка. Нужен для ламп и приборов.";
            inventoryCraftable = false;
        }};

        sand = new Item("item-sand") {{
            localizedName = "Песок";
            description = "Мелкий песок. Используется для производства стекла.";
            inventoryCraftable = false;
        }};
        // materials endregion

        // items region
        conveyor = new Item("conveyor") {{
            localizedName = "Конвейер";
            description = "Ленточный транспортёр. Автоматически перемещает предметы и поворачивает поток по соседним конвейерам.";
            requirements
                    .with(copperPlate, 2)
                    .with(ironPlate, 2);
            craftTime = 0.5f;
            craftAmount = 2;
            category = Category.LOGISTICS;
        }};

        unloader = new Item("unloader") {{
            localizedName = "Разгрузчик";
            description = "Снимает предметы с конвейера и передаёт их дальше.";
            requirements
                    .with(copperPlate, 10)
                    .with(ironPlate, 16);
            craftTime = 2.5f;
            craftAmount = 1;
            category = Category.LOGISTICS;
        }};

        router = new Item("router") {{
            localizedName = "Маршрутизатор";
            description = "Распределяет предметы с конвейеров по соседним выходам по очереди.";
            requirements
                    .with(copperPlate, 4)
                    .with(ironPlate, 4);
            craftTime = 1f;
            craftAmount = 1;
            category = Category.LOGISTICS;
        }};

        stoneFurnace = new Item("stone-furnace") {{
            localizedName = "Каменная печь";
            description = "Плавильная печь. Перерабатывает руду в слитки на топливе.";
            requirements.with(stone, 5);
            craftTime = 3f;
            category = Category.PRODUCTION;
        }};

        solidFuelDrill = new Item("solid-fuel-drill") {{
            localizedName = "Твёрдотопливный бур";
            description = "Автоматический бур. Добывает руду под собой, расходуя топливо.";
            requirements
                    .with(ironPlate, 12)
                    .with(copperPlate, 6)
                    .with(stoneBrick, 8);
            craftTime = 8f;
            category = Category.PRODUCTION;
        }};

        tier1_assembler = new Item("tier1_assembler") {{
            localizedName = "Сборщик 1";
            description = "Сборочная машина. Производит предметы по выбранному рецепту.";
            requirements
                    .with(copperPlate, 12)
                    .with(ironPlate, 15)
                    .with(stoneBrick, 10);
            craftTime = 7f;
            category = Category.PRODUCTION;
        }};

        lantern = new Item("lantern") {{
            localizedName = "Фонарь";
            description = "Стеклянный фонарь. Даёт оранжевое освещение и расходует уголь (70 ед. энергии).";
            requirements
                    .with(copperPlate, 4)
                    .with(ironPlate, 2)
                    .with(coal, 1)
                    .with(glass, 3);
            craftTime = 1.2f;
            craftAmount = 1;
            category = Category.POWER;
        }};

        itemDestroyer = new Item("item-destroyer") {{
            localizedName = "Уничтожитель предметов";
            description = "Временный тестовый блок. Уничтожает предметы, поступающие в него.";
            category = Category.LOGISTICS;
            requirements.with(copperPlate, 1);
            craftTime = 1.2f;
            craftAmount = 1;
        }};
        // items endregion

        for (Item item : Vars.items) {
            if (item == itemDestroyer) {
                continue;
            }

            item.region = Atlas.find(item.name);
        }

        Log.info("Items loaded.");
    }

    public static void init() {
        conveyor.placeableBlock = Blocks.conveyor;
        unloader.placeableBlock = Blocks.unloader;
        router.placeableBlock = Blocks.router;
        stoneFurnace.placeableBlock = Blocks.stoneFurnace;
        solidFuelDrill.placeableBlock = Blocks.solidFuelDrill;
        tier1_assembler.placeableBlock = Blocks.tier1_assembler;
        lantern.placeableBlock = Blocks.lantern;
        itemDestroyer.placeableBlock = Blocks.itemDestroyer;

        itemDestroyer.region = Blocks.itemDestroyer.getRegion();

        conveyor.localizedName = Blocks.conveyor.localizedName;
        unloader.localizedName = Blocks.unloader.localizedName;
        router.localizedName = Blocks.router.localizedName;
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
