package foundustry.world.contentRegister;

import com.badlogic.gdx.utils.Array;
import foundustry.core.Vars;
import foundustry.types.recipe.ProductionType;
import foundustry.types.recipe.Recipe;

public class Recipes {
    public static Recipe
    /** furnace */
    copperIngot, ironIngot, glass, stoneBrick,
    /** assembler */
    copperPlate, ironPlate, sand,
    conveyor, unloader, router, tier1_assembler, lantern, solidFuelDrill, stoneFurnace
    ;

    public static void load() {
        // furnace region
        copperIngot = new Recipe("Медный слиток", 2f)
                .input(Items.unrefinedCopper, 2)
                .output(Items.copperIngot, 1)
                .forType(ProductionType.FURNACE);

        ironIngot = new Recipe("Железный слиток", 2f)
                .input(Items.unrefinedIron, 2)
                .output(Items.ironIngot, 1)
                .forType(ProductionType.FURNACE);

        glass = new Recipe("Стекло", 1.5f)
                .input(Items.sand, 3)
                .output(Items.glass, 1)
                .forType(ProductionType.FURNACE);

        stoneBrick = new Recipe("Кирпич", 1.5f)
                .input(Items.stone, 2)
                .output(Items.stoneBrick, 1)
                .forType(ProductionType.FURNACE);
        // furnace endregion

        // assembler region
        copperPlate = new Recipe("Медная пластина", 0.5f)
                .input(Items.copperIngot, 1)
                .output(Items.copperPlate, 2)
                .forType(ProductionType.ASSEMBLER);

        ironPlate = new Recipe("Железная пластина", 0.5f)
                .input(Items.ironIngot, 1)
                .output(Items.ironPlate, 2)
                .forType(ProductionType.ASSEMBLER);

        sand = new Recipe("Песок", 0.4f)
                .input(Items.stone, 1)
                .output(Items.sand, 3)
                .forType(ProductionType.ASSEMBLER);

        conveyor = new Recipe("Конвейер", 0.5f)
                .input(Items.copperPlate, 2)
                .input(Items.ironPlate, 2)
                .output(Items.conveyor, 2)
                .forType(ProductionType.ASSEMBLER);

        unloader = new Recipe("Разгрузчик", 2.5f)
                .input(Items.copperPlate, 10)
                .input(Items.ironPlate, 16)
                .output(Items.unloader, 1)
                .forType(ProductionType.ASSEMBLER);

        router = new Recipe("Маршрутизатор", 1f)
                .input(Items.copperPlate, 4)
                .input(Items.ironPlate, 4)
                .output(Items.router, 1)
                .forType(ProductionType.ASSEMBLER);

        tier1_assembler = new Recipe("Сборщик первого уровня", 7f)
                .input(Items.copperPlate, 12)
                .input(Items.ironPlate, 15)
                .input(Items.stoneBrick, 10)
                .output(Items.tier1_assembler, 1)
                .forType(ProductionType.ASSEMBLER);

        lantern = new Recipe("Фонарь", 1.2f)
                .input(Items.copperPlate, 4)
                .input(Items.ironPlate, 2)
                .input(Items.coal, 1)
                .input(Items.glass, 3)
                .output(Items.lantern, 1)
                .forType(ProductionType.ASSEMBLER);

        solidFuelDrill = new Recipe("Твёрдотопливный бур", 8f)
                .input(Items.ironPlate, 12)
                .input(Items.copperPlate, 6)
                .input(Items.stoneBrick, 8)
                .output(Items.solidFuelDrill, 1)
                .forType(ProductionType.ASSEMBLER);

        stoneFurnace = new Recipe("Каменная печь", 3f)
                .input(Items.stone, 5)
                .output(Items.stoneFurnace, 1)
                .forType(ProductionType.ASSEMBLER);
        // assembler endregion
    }

    public static Array<Recipe> getByType(ProductionType type) {
        Array<Recipe> result = new Array<>();
        for (Recipe recipe : Vars.recipes) {
            if (recipe.canCraftIn(type) && recipe.isValid()) {
                result.add(recipe);
            }
        }
        return result;
    }
}
