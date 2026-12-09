package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.core.game.GameState;
import foundustry.graphics.Fonts;
import foundustry.ui.UI;
import foundustry.ui.uiItems.Button;
import foundustry.ui.uiItems.Label;

public class SettingsMenu extends UI {

    private static final float BUTTON_WIDTH = 300f;
    private static final float BUTTON_HEIGHT = 55f;

    private final ShapeRenderer shape = new ShapeRenderer();

    public SettingsMenu(GameState state) {
        float centerX = Gdx.graphics.getWidth() / 2f;
        float centerY = Gdx.graphics.getHeight() / 2f;

        Label description = new Label(
                centerX,
                centerY + 30f,
                "Настройки будут добавлены в M3",
                Fonts.Style.UI,
                true
        );

        description.setColor(Color.GRAY);

        Button back = new Button(
                centerX - BUTTON_WIDTH / 2f,
                centerY - 80f,
                BUTTON_WIDTH,
                BUTTON_HEIGHT,
                "НАЗАД"
        );

        back.setTextCentered(true);
        back.onHover(button ->
                button.setFillColor(Color.LIGHT_GRAY)
        );
        back.onClick(button -> state.setState(GameState.State.MENU));

        items.add(description);
        items.add(back);
    }

    @Override
    public void render() {
        shape.begin(ShapeRenderer.ShapeType.Filled);
        shape.setColor(Color.BLACK);
        shape.rect(0f, 0f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        shape.end();

        super.render();
    }

    @Override
    public void dispose() {
        super.dispose();
        shape.dispose();
    }
}