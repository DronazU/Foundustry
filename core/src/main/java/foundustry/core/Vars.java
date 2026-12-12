package foundustry.core;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import foundustry.core.audio.Sound;
import foundustry.core.audio.Soundtrack;
import foundustry.graphics.Atlas;
import foundustry.graphics.particle.Particle;
import foundustry.types.item.Item;
import foundustry.types.UnitType;
import foundustry.types.Block;
import foundustry.types.recipe.Recipe;
import foundustry.world.contentType.block.environment.Ore;

public class Vars {
    public static final int tileSize = 32;

    public static Array<UnitType> units = new Array<>();
    public static Array<Block> blocks = new Array<>();
    public static Array<Item> items = new Array<>();
    public static Array<Recipe> recipes = new Array<>();
    public static Array<Particle> particles = new Array<>();
    public static Array<Ore> ores = new Array<>();
    public static Array<Sound> sounds = new Array<foundustry.core.audio.Sound>();
    public static Array<Soundtrack> soundtracks = new Array<foundustry.core.audio.Soundtrack>();


    public static class Shadow {
        public static TextureRegion circleShadow = Atlas.find("circle-shadow");
        public static TextureRegion squareShadow = Atlas.find("square-shadow");
    }
}