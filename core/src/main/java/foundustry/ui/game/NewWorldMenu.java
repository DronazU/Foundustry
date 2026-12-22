package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import foundustry.core.game.GameState;
import foundustry.graphics.Fonts;
import foundustry.ui.UI;
import foundustry.ui.uiItems.Button;
import foundustry.world.GameMode;
import foundustry.world.WorldGenerationSettings;

import java.util.Locale;

public class NewWorldMenu extends UI {

    private static final float PANEL_WIDTH = 620f;
    private static final float PANEL_HEIGHT = 470f;
    private static final float STEP_BUTTON_WIDTH = 55f;
    private static final float STEP_BUTTON_HEIGHT = 45f;
    private static final float ACTION_BUTTON_WIDTH = 150f;
    private static final float ACTION_BUTTON_HEIGHT = 55f;
    private static final float ACTION_BUTTON_GAP = 20f;
    private static final float MIN_VALUE = 0.5f;
    private static final float MAX_VALUE = 2f;
    private static final float STEP = 0.1f;

    private final GameState state;
    private final MenuBackground background = new MenuBackground();
    private final SpriteBatch batch = new SpriteBatch();

    private final Button frequencyMinus;
    private final Button frequencyPlus;
    private final Button veinSizeMinus;
    private final Button veinSizePlus;
    private final Button gameModeMinus;
    private final Button gameModePlus;
    private final Button createButton;
    private final Button backButton;

    private float oreFrequency = 1f;
    private float oreVeinSize = 1f;
    private GameMode gameMode = GameMode.NORMAL;

    private boolean createRequested;

    private int screenWidth = -1;
    private int screenHeight = -1;
    private float panelX;
    private float panelY;
    private float panelWidth;
    private float panelHeight;
    private float titleCenterY;
    private float firstRowCenterY;
    private float secondRowCenterY;
    private float thirdRowCenterY;
    private float modeInfoCenterY;
    private float labelX;
    private float valueCenterX;

    public NewWorldMenu(GameState state) {
        this.state = state;

        frequencyMinus = createButton("-");
        frequencyPlus = createButton("+");
        veinSizeMinus = createButton("-");
        veinSizePlus = createButton("+");
        gameModeMinus = createButton("<");
        gameModePlus = createButton(">");

        frequencyMinus.onClick(button ->
                oreFrequency = Math.max(MIN_VALUE, oreFrequency - STEP)
        );

        frequencyPlus.onClick(button ->
                oreFrequency = Math.min(MAX_VALUE, oreFrequency + STEP)
        );

        veinSizeMinus.onClick(button ->
                oreVeinSize = Math.max(MIN_VALUE, oreVeinSize - STEP)
        );

        veinSizePlus.onClick(button ->
                oreVeinSize = Math.min(MAX_VALUE, oreVeinSize + STEP)
        );

        gameModeMinus.onClick(button -> cycleGameMode(-1));
        gameModePlus.onClick(button -> cycleGameMode(1));

        createButton = new Button(
                0f,
                0f,
                ACTION_BUTTON_WIDTH,
                ACTION_BUTTON_HEIGHT,
                "СОЗДАТЬ"
        );
        backButton = new Button(
                0f,
                0f,
                ACTION_BUTTON_WIDTH,
                ACTION_BUTTON_HEIGHT,
                "НАЗАД"
        );

        createButton.setTextCentered(true);
        backButton.setTextCentered(true);
        UiStyle.styleButton(createButton, true);
        UiStyle.styleButton(backButton, false);

        createButton.onClick(button -> createRequested = true);
        backButton.onClick(button -> state.setState(GameState.State.MENU));

        items.add(frequencyMinus);
        items.add(frequencyPlus);
        items.add(veinSizeMinus);
        items.add(veinSizePlus);
        items.add(gameModeMinus);
        items.add(gameModePlus);
        items.add(createButton);
        items.add(backButton);

        applyOreSettingsState();
        layout();
    }

    private void cycleGameMode(int direction) {
        GameMode[] modes = GameMode.values();
        int index = gameMode.ordinal() + direction;
        index = Math.floorMod(index, modes.length);
        gameMode = modes[index];
        applyOreSettingsState();
    }

    private void applyOreSettingsState() {
        boolean editable = gameMode.oreSettingsEditable;

        frequencyMinus.setEnabled(editable);
        frequencyPlus.setEnabled(editable);
        veinSizeMinus.setEnabled(editable);
        veinSizePlus.setEnabled(editable);

        if (!editable) {
            oreFrequency = 1f;
            oreVeinSize = 1f;
        }
    }

    private Button createButton(String text) {
        Button button = new Button(
                0f,
                0f,
                STEP_BUTTON_WIDTH,
                STEP_BUTTON_HEIGHT,
                text
        );

        button.setTextCentered(true);
        UiStyle.styleButton(button, false);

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

        titleCenterY = panelTop - 44f - titleCapHeight / 2f;

        float titleBottom = titleCenterY - titleCapHeight / 2f;
        firstRowCenterY = titleBottom - 42f - STEP_BUTTON_HEIGHT / 2f;
        secondRowCenterY = firstRowCenterY - 60f;
        thirdRowCenterY = secondRowCenterY - 60f;
        modeInfoCenterY = thirdRowCenterY - 48f;

        labelX = panelX + 62f;

        float plusX = panelX + panelWidth - 75f - STEP_BUTTON_WIDTH;
        float minusX = plusX - 140f;
        valueCenterX = (minusX + STEP_BUTTON_WIDTH + plusX) / 2f;

        frequencyMinus.setBounds(
                minusX,
                firstRowCenterY - STEP_BUTTON_HEIGHT / 2f,
                STEP_BUTTON_WIDTH,
                STEP_BUTTON_HEIGHT
        );
        frequencyPlus.setBounds(
                plusX,
                firstRowCenterY - STEP_BUTTON_HEIGHT / 2f,
                STEP_BUTTON_WIDTH,
                STEP_BUTTON_HEIGHT
        );
        veinSizeMinus.setBounds(
                minusX,
                secondRowCenterY - STEP_BUTTON_HEIGHT / 2f,
                STEP_BUTTON_WIDTH,
                STEP_BUTTON_HEIGHT
        );
        veinSizePlus.setBounds(
                plusX,
                secondRowCenterY - STEP_BUTTON_HEIGHT / 2f,
                STEP_BUTTON_WIDTH,
                STEP_BUTTON_HEIGHT
        );
        gameModeMinus.setBounds(
                minusX,
                thirdRowCenterY - STEP_BUTTON_HEIGHT / 2f,
                STEP_BUTTON_WIDTH,
                STEP_BUTTON_HEIGHT
        );
        gameModePlus.setBounds(
                plusX,
                thirdRowCenterY - STEP_BUTTON_HEIGHT / 2f,
                STEP_BUTTON_WIDTH,
                STEP_BUTTON_HEIGHT
        );

        float totalActionWidth =
                ACTION_BUTTON_WIDTH * 2f + ACTION_BUTTON_GAP;
        float actionX = centerX - totalActionWidth / 2f;
        float actionY = panelY + 38f;

        createButton.setBounds(
                actionX,
                actionY,
                ACTION_BUTTON_WIDTH,
                ACTION_BUTTON_HEIGHT
        );
        backButton.setBounds(
                actionX + ACTION_BUTTON_WIDTH + ACTION_BUTTON_GAP,
                actionY,
                ACTION_BUTTON_WIDTH,
                ACTION_BUTTON_HEIGHT
        );
    }

    public boolean consumeCreateRequest() {
        if (!createRequested) return false;

        createRequested = false;
        return true;
    }

    public WorldGenerationSettings getSettings() {
        return new WorldGenerationSettings(
                oreFrequency,
                oreVeinSize,
                gameMode
        );
    }

    @Override
    public void update() {
        ensureLayout();

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            state.setState(GameState.State.MENU);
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
                "СОЗДАНИЕ МИРА",
                centerX,
                titleCenterY,
                UiStyle.TEXT,
                true
        );

        drawOreRow(
                "Частота генерации руды",
                String.format(Locale.US, "%.1fx", oreFrequency),
                firstRowCenterY
        );
        drawOreRow(
                "Размер рудных жил",
                String.format(Locale.US, "%.1fx", oreVeinSize),
                secondRowCenterY
        );
        drawRow(
                "Режим игры",
                gameMode.displayName,
                thirdRowCenterY,
                gameMode.color
        );

        UiStyle.drawTextCentered(
                batch,
                Fonts.small,
                modeDescription(gameMode),
                centerX,
                modeInfoCenterY,
                UiStyle.TEXT_MUTED,
                true
        );

        batch.end();
    }

    private String modeDescription(GameMode mode) {
        String oreSettings = mode.oreSettingsEditable
                ? "доступны"
                : "недоступны";
        String description = "Здоровье врагов x"
                + formatMultiplier(mode.enemyHealthMultiplier)
                + " • Частота и размер рудных жил: " + oreSettings;

        if (mode.enemySpeedMultiplier > 1f) {
            int percent = Math.round((mode.enemySpeedMultiplier - 1f) * 100f);
            description += " • Враги быстрее на " + percent + "%";
        }

        return description;
    }

    private String formatMultiplier(float value) {
        if (Math.abs(value - Math.round(value)) < 0.0001f) {
            return String.valueOf(Math.round(value));
        }
        String text = String.format(Locale.US, "%.2f", value);
        while (text.endsWith("0")) {
            text = text.substring(0, text.length() - 1);
        }
        return text;
    }

    private void drawOreRow(String label, String value, float centerY) {
        boolean editable = gameMode.oreSettingsEditable;
        Color labelColor = editable ? UiStyle.TEXT : UiStyle.TEXT_MUTED;
        Color valueColor = editable ? UiStyle.ACCENT_TEXT : UiStyle.TEXT_MUTED;
        drawRow(label, value, centerY, valueColor, labelColor);
    }

    private void drawRow(
            String label,
            String value,
            float centerY,
            Color valueColor
    ) {
        drawRow(label, value, centerY, valueColor, UiStyle.TEXT);
    }

    private void drawRow(
            String label,
            String value,
            float centerY,
            Color valueColor,
            Color labelColor
    ) {
        UiStyle.drawText(
                batch,
                Fonts.ui,
                label,
                labelX,
                UiStyle.centeredTextY(Fonts.ui, centerY),
                labelColor,
                true
        );

        UiStyle.drawTextCentered(
                batch,
                Fonts.ui,
                value,
                valueCenterX,
                centerY,
                valueColor,
                true
        );
    }

    @Override
    public void dispose() {
        super.dispose();
        background.dispose();
        batch.dispose();
    }
}
