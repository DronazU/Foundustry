package foundustry.world.contentType.block.logistics;

import foundustry.types.Block;
import foundustry.types.Category;

public class LogisticBlock extends Block {

    public LogisticBlock(String name) {
        super(name);
        category = Category.LOGISTICS;
        solid = false;
    }
}
