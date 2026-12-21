package foundustry.types;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import foundustry.core.Vars;
import foundustry.core.audio.Sound;
import foundustry.graphics.Atlas;
import foundustry.types.item.ItemStackList;

public class Block {
    public String name;
    public String localizedName;
    public int size = 1;
    public boolean canRotate = false;
    public boolean solid = true;
    public Category category = null;
    public boolean hasShadow = true;
    public boolean canFlip = false;
    public float maxHealth = 100f; /* Base health for buildings of this block */
    public float moveSpeedMultiplier = 1f;
    public float fuelConsumption = 0f;
    public ItemStackList consumes = new ItemStackList();
    public ItemStackList output = new ItemStackList();
    public TextureRegion region;
    public Color color = new Color(Color.WHITE);
    public Sound loopSound;
    public float loopSoundVolume = 1f;

    public Block(String name) {
        this.name = name;
        Vars.blocks.add(this);
    }

    public void load() {
        this.region = Atlas.find(this.name);
    }

    public void update(float delta) { }

    public TextureRegion getRegion() {
        return region;
    }
}
