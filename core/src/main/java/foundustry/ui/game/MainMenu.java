package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import foundustry.core.EventType;
import foundustry.core.Events;
import foundustry.core.game.GameState;
import foundustry.graphics.Fonts;
import foundustry.ui.UI;
import foundustry.ui.uiItems.Button;

public class MainMenu extends UI {

    private static final float PANEL_WIDTH = 460f;
    private static final float PANEL_HEIGHT = 440f;
    private static final float BUTTON_WIDTH = 300f;
    private static final float BUTTON_HEIGHT = 55f;
    private static final float BUTTON_GAP = 12f;
    private static final float TITLE_GAP = 42f;

    private final GameState state;

    private final MenuBackground background = new MenuBackground();
    private final SpriteBatch batch = new SpriteBatch();

    private final Button continueButton;
    private final Button newGameButton;
    private final Button settingsButton;
    private final Button exitButton;

    private Boolean hasSave;

    private int screenWidth = -1;
    private int screenHeight = -1;
    private float panelX;
    private float panelY;
    private float panelWidth;
    private float panelHeight;
    private float titleCenterY;

    public MainMenu(GameState state, boolean hasSave) {
        this.state = state;

        continueButton = createButton("ПРОДОЛЖИТЬ ИГРУ", true);
        newGameButton = createButton("НОВАЯ ИГРА", false);
        settingsButton = createButton("НАСТРОЙКИ", false);
        exitButton = createButton("ВЫХОД", false);

        continueButton.onClick(button -> state.requestContinueGame());
        newGameButton.onClick(button -> state.requestNewWorld());
        settingsButton.onClick(button -> state.requestSettings());

        exitButton.onClick(button -> {
            Events.go(new EventType.GameExitEvent());
            Gdx.app.exit();
        });

        items.add(continueButton);
        items.add(newGameButton);
        items.add(settingsButton);
        items.add(exitButton);

        layout();
        setHasSave(hasSave);
    }

    public void setHasSave(boolean hasSave) {
        if (this.hasSave != null && this.hasSave == hasSave) return;

        this.hasSave = hasSave;

        if (continueButton != null) {
            continueButton.setEnabled(hasSave);
        }
    }

    private Button createButton(String text, boolean primary) {
        Button button = new Button(0f, 0f, BUTTON_WIDTH, BUTTON_HEIGHT, text);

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
        float buttonsHeight = BUTTON_HEIGHT * 4f + BUTTON_GAP * 3f;
        float contentHeight = titleCapHeight + TITLE_GAP + buttonsHeight;
        float contentTop = panelTop - Math.max(
                24f,
                (panelHeight - contentHeight) / 2f
        );

        titleCenterY = contentTop - titleCapHeight / 2f;

        float stackTop = contentTop - titleCapHeight - TITLE_GAP;
        float buttonX = centerX - BUTTON_WIDTH / 2f;
        float buttonY = stackTop - BUTTON_HEIGHT;

        continueButton.setBounds(
                buttonX,
                buttonY,
                BUTTON_WIDTH,
                BUTTON_HEIGHT
        );

        buttonY -= BUTTON_HEIGHT + BUTTON_GAP;
        newGameButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);

        buttonY -= BUTTON_HEIGHT + BUTTON_GAP;
        settingsButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);

        buttonY -= BUTTON_HEIGHT + BUTTON_GAP;
        exitButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    @Override
    public void update() {
        ensureLayout();
        super.update();

        if (Gdx.input.isKeyJustPressed(Input.Keys.N)) {
            state.requestNewWorld();
        }
    }

    @Override
    public void render() {
        ensureLayout();

        background.render(panelWidth, panelHeight);
        super.render();

        batch.begin();

        UiStyle.drawTextCentered(
                batch,
                Fonts.title,
                "FOUNDustry",
                panelX + panelWidth / 2f,
                titleCenterY,
                UiStyle.TEXT,
                true
        );

        UiStyle.drawText(
                batch,
                Fonts.small,
                "v1.0-SNAPSHOT",
                20f,
                30f,
                UiStyle.TEXT_MUTED,
                false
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
