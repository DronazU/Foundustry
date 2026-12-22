package foundustry.ui;

public abstract class UIItem {

    protected float x;
    protected float y;
    protected float width;
    protected float height;
    protected boolean visible = true;

    public UIItem(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void setBounds(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public boolean isVisible() {
        return visible;
    }

    public abstract void update();

    public abstract void render();

    public void dispose() {}
}