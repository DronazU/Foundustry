package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import foundustry.core.game.GameState;
import foundustry.graphics.Fonts;
import foundustry.ui.UI;
import foundustry.ui.uiItems.Button;

import java.util.function.BooleanSupplier;

public class PauseMenu extends UI {

    private static final float PANEL_WIDTH = 500f;
    private static final float PANEL_HEIGHT = 480f;
    private static final float BUTTON_WIDTH = 360f;
    private static final float BUTTON_HEIGHT = 54f;
    private static final float BUTTON_GAP = 12f;

    private final GameState state;
    private final BooleanSupplier saveAction;
    private final Runnable exitAction;

    private final MenuBackground background = new MenuBackground();
    private final SpriteBatch batch = new SpriteBatch();

    private final Button continueButton;
    private final Button saveButton;
    private final Button settingsButton;
    private final Button exitButton;

    private String status = "";
    private boolean statusError;

    private int screenWidth = -1;
    private int screenHeight = -1;
    private float panelX;
    private float panelY;
    private float panelWidth;
    private float panelHeight;
    private float titleCenterY;
    private float statusCenterY;
    private float hintCenterY;

    public PauseMenu(
            GameState state,
            BooleanSupplier saveAction,
            Runnable exitAction
    ) {
        this.state = state;
        this.saveAction = saveAction;
        this.exitAction = exitAction;

        continueButton = createButton("ПРОДОЛЖИТЬ", true);
        saveButton = createButton("СОХРАНИТЬ", false);
        settingsButton = createButton("НАСТРОЙКИ", false);
        exitButton = createButton("ВЫЙТИ В ГЛАВНОЕ МЕНЮ", false);

        continueButton.onClick(button -> resume());
        saveButton.onClick(button -> saveGame());
        settingsButton.onClick(button -> {
            status = "";
            statusError = false;
            state.openSettings();
        });
        exitButton.onClick(button -> {
            status = "";
            statusError = false;
            exitAction.run();
        });

        items.add(continueButton);
        items.add(saveButton);
        items.add(settingsButton);
        items.add(exitButton);

        layout();
    }

    private Button createButton(String text, boolean primary) {
        Button button = new Button(
                0f,
                0f,
                BUTTON_WIDTH,
                BUTTON_HEIGHT,
                text
        );

        button.setTextCentered(true);
        UiStyle.styleButton(button, primary);

        return button;
    }

    private void ensureLayout() {
        if (Gdx.graphics.getWidth() == screenWidth
                && Gdx.graphics.getHeight() == screenHeight) {
            return;
        }

        layout();
    }

    private void layout() {
        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();

        panelWidth = Math.min(PANEL_WIDTH, screenWidth - 20f);
        panelHeight = Math.min(PANEL_HEIGHT, screenHeight - 20f);
        panelX = (screenWidth - panelWidth) / 2f;
        panelY = (screenHeight - panelHeight) / 2f;

        float centerX = panelX + panelWidth / 2f;
        float panelTop = panelY + panelHeight;
        float titleCapHeight = Fonts.title.getCapHeight();

        titleCenterY = panelTop - 42f - titleCapHeight / 2f;

        float titleBottom = titleCenterY - titleCapHeight / 2f;
        float buttonTop = titleBottom - 36f;
        float buttonX = centerX - BUTTON_WIDTH / 2f;
        float buttonY = buttonTop - BUTTON_HEIGHT;

        continueButton.setBounds(
                buttonX,
                buttonY,
                BUTTON_WIDTH,
                BUTTON_HEIGHT
        );

        buttonY -= BUTTON_HEIGHT + BUTTON_GAP;
        saveButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);

        buttonY -= BUTTON_HEIGHT + BUTTON_GAP;
        settingsButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);

        buttonY -= BUTTON_HEIGHT + BUTTON_GAP;
        exitButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);

        statusCenterY = panelY + 84f;
        hintCenterY = panelY + 48f;
    }

    private void resume() {
        status = "";
        statusError = false;
        state.setState(GameState.State.GAME);
    }

    private void saveGame() {
        boolean saved = saveAction != null && saveAction.getAsBoolean();

        status = saved
                ? "Игра сохранена"
                : "Не удалось сохранить игру";
        statusError = !saved;
    }

    public void resetStatus() {
        status = "";
        statusError = false;
    }

    @Override
    public void update() {
        ensureLayout();

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            resume();
            return;
        }

        super.update();
    }

    @Override
    public void render() {
        ensureLayout();

        background.render(panelWidth, panelHeight);
        super.render();

        float centerX = panelX + panelWidth / 2f;

        batch.begin();

        UiStyle.drawTextCentered(
                batch,
                Fonts.title,
                "ПАУЗА",
                centerX,
                titleCenterY,
                UiStyle.TEXT,
                true
        );

        if (!status.isEmpty()) {
            UiStyle.drawTextCentered(
                    batch,
                    Fonts.small,
                    status,
                    centerX,
                    statusCenterY,
                    statusError ? UiStyle.ERROR_TEXT : UiStyle.SUCCESS_TEXT,
                    true
            );
        }

        UiStyle.drawTextCentered(
                batch,
                Fonts.small,
                "ESC — вернуться в игру",
                centerX,
                hintCenterY,
                UiStyle.TEXT_MUTED,
                true
        );

        batch.end();
    }

    @Override
    public void dispose() {
        super.dispose();
        background.dispose();
        batch.dispose();
    }
}
