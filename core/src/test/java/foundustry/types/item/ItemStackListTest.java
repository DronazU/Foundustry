package foundustry.types.item;

import foundustry.testsupport.ContentTestBase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemStackListTest extends ContentTestBase {

    @Test
    void withAddsValidStacksInOrder() {
        Item coal = newItem("coal");
        Item iron = newItem("iron");
        ItemStackList list = new ItemStackList();

        list.with(coal, 5).with(iron, 2);

        assertEquals(2, list.getItems().size);
        assertEquals(coal, list.getItems().get(0).item);
        assertEquals(5, list.getItems().get(0).amount);
        assertEquals(iron, list.getItems().get(1).item);
        assertEquals(2, list.getItems().get(1).amount);
    }

    @Test
    void withIgnoresNullItemsAndNonPositiveAmounts() {
        Item coal = newItem("coal");
        ItemStackList list = new ItemStackList();

        list.with(null, 5)
                .with(coal, 0)
                .with(coal, -3);

        assertTrue(list.getItems().isEmpty());
    }

    @Test
    void withReturnsSameInstanceForChaining() {
        ItemStackList list = new ItemStackList();

        assertEquals(list, list.with(newItem("coal"), 1));
    }

    @Test
    void clearRemovesAllStacks() {
        ItemStackList list = new ItemStackList();
        list.with(newItem("coal"), 5);

        list.clear();

        assertTrue(list.getItems().isEmpty());
    }
}
