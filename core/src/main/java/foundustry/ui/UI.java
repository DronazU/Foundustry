package foundustry.ui;

import com.badlogic.gdx.utils.Array;

public abstract class UI {
    private boolean visible = true;

    protected final Array<UIItem> items = new Array<>();
    protected final Array<UI> children = new Array<>();

    public void update() {
        if (!visible) return;
        for (UIItem item : items) {
            if (item.isVisible()) item.update();
        }
        for (UI ui : children) ui.update();
    }

    public void render() {
        if (!visible) return;
        for (UIItem item : items) {
            if (item.isVisible()) item.render();
        }
        for (UI ui : children) ui.render();
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public boolean isVisible() {
        return visible;
    }

    public void dispose() {
        for (UIItem item : items) item.dispose();
        for (UI ui : children) ui.dispose();
    }
}