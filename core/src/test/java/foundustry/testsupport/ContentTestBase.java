package foundustry.testsupport;

import foundustry.core.Vars;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.types.recipe.Recipe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/**
 * Snapshots the global content registries so that temporary test items,
 * blocks and recipes do not leak between tests.
 */
public abstract class ContentTestBase {

    private int itemsSize;
    private int blocksSize;
    private int recipesSize;
    private int soundsSize;

    @BeforeEach
    void snapshotContent() {
        itemsSize = Vars.items.size;
        blocksSize = Vars.blocks.size;
        recipesSize = Vars.recipes.size;
        soundsSize = Vars.sounds.size;
    }

    @AfterEach
    void restoreContent() {
        truncate(Vars.items, itemsSize);
        truncate(Vars.blocks, blocksSize);
        truncate(Vars.recipes, recipesSize);
        truncate(Vars.sounds, soundsSize);
    }

    private static void truncate(com.badlogic.gdx.utils.Array<?> array, int size) {
        while (array.size > size) {
            array.removeIndex(array.size - 1);
        }
    }

    protected static Item newItem(String name) {
        return new Item(name);
    }

    protected static Block newBlock(String name) {
        return new Block(name);
    }

    protected static Recipe newRecipe(String name, float craftTime) {
        return new Recipe(name, craftTime);
    }
}
