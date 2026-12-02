package foundustry.world.contentType.block.production;

import foundustry.types.Block;
import foundustry.types.Category;

public class Drill extends Block {

    public float drillSpeed = 1f;

    public Drill(String name) {
        super(name);
        category = Category.PRODUCTION;
    }
}