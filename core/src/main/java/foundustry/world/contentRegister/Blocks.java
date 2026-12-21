package foundustry.world.contentRegister;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Array;
import foundustry.core.Vars;
import foundustry.core.audio.Sounds;
import foundustry.log.Log;
import foundustry.types.Block;
import foundustry.types.Category;
import foundustry.types.item.Item;
import foundustry.types.recipe.ProductionType;
import foundustry.world.contentType.block.environment.Floor;
import foundustry.world.contentType.block.environment.Hive;
import foundustry.world.contentType.NothingBlock;
import foundustry.world.contentType.block.environment.Ore;
import foundustry.world.contentType.block.logistics.Conveyor;
import foundustry.world.contentType.block.logistics.ItemDestroyer;
import foundustry.world.contentType.block.logistics.Router;
import foundustry.world.contentType.block.logistics.Unloader;
import foundustry.world.contentType.block.power.Lantern;
import foundustry.world.contentType.block.production.Drill;
import foundustry.world.contentType.block.production.GenericCrafter;

public class Blocks {
    public static Block

    sandFloor, grass, stone, dirt, nothing, water, deepWater, sandWater, oreCoal, oreIron,
    oreCopper, oreStone,

    conveyor, unloader, router,

    itemDestroyer,

    stoneFurnace, solidFuelDrill, tier1_assembler, lantern,

    spawner
    ;

    public static void load() {
        // Environment region
        nothing = new NothingBlock("nothing");
        sandFloor = new Floor("sand-floor") {{
            color.set(0.76f, 0.70f, 0.50f, 1f);
            moveSpeedMultiplier = 0.9f;
        }};
        grass = new Floor("grass") {{
            color.set(0.36f, 0.50f, 0.26f, 1f);
        }};
        stone = new Floor("stone") {{
            color.set(0.45f, 0.45f, 0.47f, 1f);
            moveSpeedMultiplier = 1.1f;
        }};
        dirt = new Floor("dirt") {{
            color.set(0.47f, 0.35f, 0.23f, 1f);
        }};
        water = new Floor("water") {{
            color.set(0.22f, 0.40f, 0.63f, 1f);
        }};
        deepWater = new Floor("deep-water") {{
            color.set(0.12f, 0.24f, 0.45f, 1f);
        }};
        sandWater = new Floor("sand-water") {{
            color.set(0.55f, 0.54f, 0.43f, 1f);
            moveSpeedMultiplier = 0.75f;
        }};

        oreCoal = new Ore("ore-coal") {{
            localizedName = "Угольная руда";
            itemDrop = Items.coal;
        }};
        oreIron = new Ore("ore-iron") {{
            localizedName = "Железная руда";
           itemDrop = Items.unrefinedIron;
        }};
        oreCopper = new Ore("ore-copper") {{
            localizedName = "Медная руда";
           itemDrop = Items.unrefinedCopper;
        }};
        oreStone = new Ore("ore-stone") {{
            localizedName = "Камень";
            itemDrop = Items.stone;
        }};
        // Environment endregion

        // Logistic region
        conveyor = new Conveyor("conveyor") {{
            localizedName = "Конвейер";

            canRotate = true;
            speed = 1.5f;
        }};
        unloader = new Unloader("unloader") {{
            localizedName = "Разгрузчик";
        }};
        router = new Router("router") {{
            localizedName = "Маршрутизатор";
        }};

        itemDestroyer = new ItemDestroyer("item-destroyer") {{
            localizedName = "Уничтожитель предметов";
        }};
        // Logistic endregion

        // Production region
        stoneFurnace = new GenericCrafter("stone-furnace", ProductionType.FURNACE) {{
           localizedName = "Каменная печь";
           size = 2;
           fuelConsumption = 240f;
           loopSound = Sounds.loopFurnace;
           loopSoundVolume = 0.6f;
        }};
        solidFuelDrill = new Drill("solid-fuel-drill") {{
           localizedName = "Твёрдотопливный бур";
           drillSpeed = 0.45f;
           size = 3;
           fuelConsumption = 120f;
           category = Category.PRODUCTION;
           loopSound = Sounds.loopDrill;
           loopSoundVolume = 0.65f;
        }};
        tier1_assembler = new GenericCrafter("tier1_assembler", ProductionType.ASSEMBLER) {{
            localizedName = "Сборщик 1";
            size = 3;
            fuelConsumption = 160f;
        }};
        // Production endregion

        // Power region
        lantern = new Lantern("lantern") {{
            localizedName = "Фонарь";
            fuelConsumption = 70f;
            lightRadius = 14f * foundustry.core.Vars.tileSize;
            lightIntensity = 0.35f;
        }};
        // Power endregion

        // Enemies region
        spawner = new Hive("spawner") {{
            localizedName = "Улей";
            size = 4;
            maxHealth = 500f;
        }};
        // Enemies endregion

        for (Block block : Vars.blocks) {
            block.load();
        }
        Log.info("Blocks loaded.");
    }

    public static Array<Block> getByCategory(Category category) {
        Array<Block> output = new Array<>();
        for (Block block : Vars.blocks) {
            if (block.category == category) {
                output.add(block);
            }
        }
        return output;
    }
}