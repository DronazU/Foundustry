package foundustry.world.contentRegister;

import com.badlogic.gdx.utils.Array;
import foundustry.core.Vars;
import foundustry.types.recipe.ProductionType;
import foundustry.types.recipe.Recipe;

public class Recipes {
    public static Recipe
    /** furnace */
    copperIngot, ironIngot,
    /** assembler */
    conveyor, unloader, router, tier1_assembler, lantern, solidFuelDrill, stoneFurnace
    ;

    public static void load() {
        copperIngot = new Recipe("Медный слиток", 2.5f)
                .input(Items.unrefinedCopper, 2)
                .output(Items.copperIngot, 1)
                .forType(ProductionType.FURNACE);

        ironIngot = new Recipe("Железный слиток", 2.5f)
                .input(Items.unrefinedIron, 2)
                .output(Items.ironIngot, 1)
                .forType(ProductionType.FURNACE);

        // assembler region
        conveyor = new Recipe("Конвейер", 0.5f)
                .input(Items.copperIngot, 1)
                .input(Items.ironIngot, 1)
                .output(Items.conveyor, 2)
                .forType(ProductionType.ASSEMBLER);

        unloader = new Recipe("Разгрузчик", 3f)
                .input(Items.copperIngot, 5)
                .input(Items.ironIngot, 8)
                .output(Items.unloader, 1)
                .forType(ProductionType.ASSEMBLER);

        router = new Recipe("Маршрутизатор", 1f)
                .input(Items.copperIngot, 2)
                .input(Items.ironIngot, 2)
                .output(Items.router, 1)
                .forType(ProductionType.ASSEMBLER);

        tier1_assembler = new Recipe("Сборщик первого уровня", 8f)
                .input(Items.copperPlate, 12)
                .input(Items.ironPlate, 15)
                .input(Items.stoneBrick, 10)
                .output(Items.tier1_assembler, 1)
                .forType(ProductionType.ASSEMBLER);

        lantern = new Recipe("Фонарь", 1f)
                .input(Items.copperIngot, 2)
                .input(Items.ironIngot, 1)
                .input(Items.coal, 1)
                .input(Items.glass, 3)
                .output(Items.lantern, 1)
                .forType(ProductionType.ASSEMBLER);

        solidFuelDrill = new Recipe("Твёрдотопливный бур", 10f)
                .input(Items.ironPlate, 12)
                .input(Items.copperPlate, 6)
                .input(Items.stoneBrick, 8)
                .output(Items.solidFuelDrill, 1)
                .forType(ProductionType.ASSEMBLER);

        stoneFurnace = new Recipe("Каменная печь", 4f)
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
