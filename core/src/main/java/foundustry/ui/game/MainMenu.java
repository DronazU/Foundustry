package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.core.EventType;
import foundustry.core.Events;
import foundustry.core.game.GameState;
import foundustry.graphics.Fonts;
import foundustry.ui.UI;
import foundustry.ui.uiItems.Button;
import foundustry.ui.uiItems.Label;

public class MainMenu extends UI {

    private static final float BUTTON_WIDTH = 300f;
    private static final float BUTTON_HEIGHT = 55f;
    private static final float BUTTON_GAP = 12f;

    private static final Color BACKGROUND_COLOR = Color.BLACK;
    private static final Color HOVER_COLOR = new Color(0.65f, 0.65f, 0.65f, 1f);
    private static final Color MUTED_COLOR = Color.GRAY;

    private final ShapeRenderer shape = new ShapeRenderer();
    private final GameState state;

    public MainMenu(GameState state, boolean hasSave) {
        this.state = state;

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();

        float centerX = screenWidth / 2f;
        float firstButtonY = screenHeight / 2f + 70f;

        Label title = new Label(
                centerX,
                firstButtonY + 110f,
                "FOUNDustry",
                Fonts.Style.TITLE,
                true
        );

        Button continueButton = createButton(
                centerX - BUTTON_WIDTH / 2f,
                firstButtonY,
                "ПРОДОЛЖИТЬ ИГРУ"
        );

        Button newGameButton = createButton(
                centerX - BUTTON_WIDTH / 2f,
                firstButtonY - BUTTON_HEIGHT - BUTTON_GAP,
                "НОВАЯ ИГРА"
        );

        Button settingsButton = createButton(
                centerX - BUTTON_WIDTH / 2f,
                firstButtonY - (BUTTON_HEIGHT + BUTTON_GAP) * 2f,
                "НАСТРОЙКИ"
        );

        Button exitButton = createButton(
                centerX - BUTTON_WIDTH / 2f,
                firstButtonY - (BUTTON_HEIGHT + BUTTON_GAP) * 3f,
                "ВЫХОД"
        );

        continueButton.setEnabled(hasSave);

        if (hasSave) {
            continueButton.onClick(button -> state.requestContinueGame());
        }

        newGameButton.onClick(button -> state.requestNewWorld());
        settingsButton.onClick(button -> state.requestSettings());

        exitButton.onClick(button -> {
            Events.go(new EventType.GameExitEvent());
            Gdx.app.exit();
        });

        Label version = new Label(
                20f,
                20f,
                "v1.0-SNAPSHOT",
                Fonts.Style.SMALL
        );

        version.setColor(MUTED_COLOR);

        items.add(title);
        items.add(continueButton);
        items.add(newGameButton);
        items.add(settingsButton);
        items.add(exitButton);
        items.add(version);
    }

    private Button createButton(float x, float y, String text) {
        Button button = new Button(
                x,
                y,
                BUTTON_WIDTH,
                BUTTON_HEIGHT,
                text
        );

        button.setTextCentered(true);
        button.onHover(b -> b.setFillColor(HOVER_COLOR));

        return button;
    }

    @Override
    public void update() {
        super.update();

        if (Gdx.input.isKeyJustPressed(Input.Keys.N)) {
            state.requestNewWorld();
        }
    }

    @Override
    public void render() {
        shape.begin(ShapeRenderer.ShapeType.Filled);
        shape.setColor(BACKGROUND_COLOR);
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