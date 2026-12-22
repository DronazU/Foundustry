package foundustry.types.recipe;

import foundustry.core.Vars;
import foundustry.testsupport.ContentTestBase;
import foundustry.types.item.Item;
import foundustry.types.item.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeTest extends ContentTestBase {

    @Test
    void constructorRegistersRecipeInVars() {
        Recipe recipe = newRecipe("test-recipe", 1f);

        assertTrue(Vars.recipes.contains(recipe, true));
    }

    @Test
    void buildersReturnSameRecipeAndPopulateLists() {
        Item input = newItem("input");
        Item output = newItem("output");
        Recipe recipe = newRecipe("test-recipe", 1f);

        assertSame(recipe, recipe.input(input, 2));
        assertSame(recipe, recipe.output(output, 1));
        assertSame(recipe, recipe.forType(ProductionType.FURNACE));

        assertEquals(1, recipe.inputs.getItems().size);
        assertEquals(input, recipe.inputs.getItems().first().item);
        assertEquals(2, recipe.inputs.getItems().first().amount);
        assertEquals(1, recipe.outputs.getItems().size);
        assertEquals(output, recipe.outputs.getItems().first().item);
        assertEquals(1, recipe.outputs.getItems().first().amount);
    }

    @Test
    void canCraftInChecksSpecificProductionType() {
        Recipe recipe = newRecipe("furnace", 1f)
                .input(newItem("in"), 1)
                .output(newItem("out"), 1)
                .forType(ProductionType.FURNACE);

        assertTrue(recipe.canCraftIn(ProductionType.FURNACE));
        assertFalse(recipe.canCraftIn(ProductionType.ASSEMBLER));
        assertFalse(recipe.canCraftIn(ProductionType.CHEMICAL_ASSEMBLER));
        assertFalse(recipe.canCraftIn(ProductionType.GENERAL));
    }

    @Test
    void generalProductionTypeAllowsAnyMachine() {
        Recipe recipe = newRecipe("general", 1f)
                .input(newItem("in"), 1)
                .output(newItem("out"), 1)
                .forType(ProductionType.GENERAL);

        assertTrue(recipe.canCraftIn(ProductionType.FURNACE));
        assertTrue(recipe.canCraftIn(ProductionType.ASSEMBLER));
        assertTrue(recipe.canCraftIn(ProductionType.CHEMICAL_ASSEMBLER));
        assertTrue(recipe.canCraftIn(ProductionType.GENERAL));
    }

    @Test
    void multipleProductionTypesAreSupported() {
        Recipe recipe = newRecipe("multi", 1f)
                .input(newItem("in"), 1)
                .output(newItem("out"), 1)
                .forType(ProductionType.FURNACE, ProductionType.ASSEMBLER);

        assertTrue(recipe.canCraftIn(ProductionType.FURNACE));
        assertTrue(recipe.canCraftIn(ProductionType.ASSEMBLER));
        assertFalse(recipe.canCraftIn(ProductionType.CHEMICAL_ASSEMBLER));
    }

    @Test
    void isValidReturnsTrueForCompleteRecipe() {
        Recipe recipe = newRecipe("valid", 1f)
                .input(newItem("in"), 1)
                .output(newItem("out"), 1)
                .forType(ProductionType.ASSEMBLER);

        assertTrue(recipe.isValid());
    }

    @Test
    void isValidRejectsInvalidNameAndTime() {
        Recipe nullNameRecipe = new Recipe(null, 1f)
                .input(newItem("in"), 1)
                .output(newItem("out"), 1)
                .forType(ProductionType.ASSEMBLER);
        Recipe blankName = new Recipe("   ", 1f)
                .input(newItem("in"), 1)
                .output(newItem("out"), 1)
                .forType(ProductionType.ASSEMBLER);
        Recipe zeroTime = newRecipe("zero", 0f)
                .input(newItem("in"), 1)
                .output(newItem("out"), 1)
                .forType(ProductionType.ASSEMBLER);
        Recipe negativeTime = newRecipe("negative", -1f)
                .input(newItem("in"), 1)
                .output(newItem("out"), 1)
                .forType(ProductionType.ASSEMBLER);

        assertFalse(nullNameRecipe.isValid());
        assertFalse(blankName.isValid());
        assertFalse(zeroTime.isValid());
        assertFalse(negativeTime.isValid());
    }

    @Test
    void isValidRejectsMissingInputsOutputsOrTypes() {
        Item in = newItem("in");
        Item out = newItem("out");

        Recipe noInputs = newRecipe("no-inputs", 1f)
                .output(out, 1)
                .forType(ProductionType.ASSEMBLER);
        Recipe noOutputs = newRecipe("no-outputs", 1f)
                .input(in, 1)
                .forType(ProductionType.ASSEMBLER);
        Recipe noTypes = newRecipe("no-types", 1f)
                .input(in, 1)
                .output(out, 1);

        assertFalse(noInputs.isValid());
        assertFalse(noOutputs.isValid());
        assertFalse(noTypes.isValid());
    }

    @Test
    void isValidRejectsInvalidStacks() {
        Item in = newItem("in");
        Item out = newItem("out");

        Recipe invalidInput = newRecipe("invalid-input", 1f)
                .output(out, 1)
                .forType(ProductionType.ASSEMBLER);
        invalidInput.inputs.getItems().add(new ItemStack(null, 1));

        Recipe zeroInput = newRecipe("zero-input", 1f)
                .output(out, 1)
                .forType(ProductionType.ASSEMBLER);
        zeroInput.inputs.getItems().add(new ItemStack(in, 0));

        Recipe invalidOutput = newRecipe("invalid-output", 1f)
                .input(in, 1)
                .forType(ProductionType.ASSEMBLER);
        invalidOutput.outputs.getItems().add(new ItemStack(null, 1));

        assertFalse(invalidInput.isValid());
        assertFalse(zeroInput.isValid());
        assertFalse(invalidOutput.isValid());
    }
}
