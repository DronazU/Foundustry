package foundustry.world.contentType.block.logistics;

public class Unloader extends Conveyor {

    public Unloader(String name) {
        super(name);
        speed = 1.5f;
    }

    @Override
    protected boolean usesCornerSprites() {
        return false;
    }
}
