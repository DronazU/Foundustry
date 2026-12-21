package foundustry.world.contentType.block.logistics;

import foundustry.graphics.Atlas;
import foundustry.types.item.Item;
import foundustry.world.Building;

public class ItemDestroyer extends LogisticBlock {

    public ItemDestroyer(String name) {
        super(name);
    }

    @Override
    public void load() {

        region = Atlas.find("router");
    }

    public boolean acceptItem(Building building, Item item, int fromX, int fromY) {
        return item != null;
    }
}
