package foundustry.world.contentType.block.environment;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import foundustry.core.Vars;
import foundustry.graphics.Atlas;
import foundustry.types.item.Item;

public class Ore extends Floor {
    public Item itemDrop;
    public TextureRegion region;

    public int amount;

    public Ore(String name) {
        this(name, true);
    }

    public Ore(String name, boolean register) {
        super(name);
        region = Atlas.find(name);

        if (register) Vars.ores.add(this);
    }

    public boolean isDepleted() {
        return amount <= 0;
    }

    public int extract(int requestedAmount) {
        if (requestedAmount <= 0 || isDepleted()) return 0;

        int extracted = Math.min(requestedAmount, amount);
        amount -= extracted;

        return extracted;
    }
}