package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import foundustry.core.audio.Audio;
import foundustry.core.game.GameState;
import foundustry.core.game.Settings;
import foundustry.graphics.Fonts;
import foundustry.ui.UI;
import foundustry.ui.uiItems.Button;

public class SettingsMenu extends UI {

    private static final float VOLUME_STEP = 0.1f;
    private static final float VOLUME_ROW_GAP = 35f;
    private static final int KEY_COLUMNS = 2;

    private static final float PANEL_WIDTH = 780f;
    private static final float PANEL_HEIGHT = 740f;

    private static final float VOLUME_BUTTON_WIDTH = 55f;
    private static final float VOLUME_BUTTON_HEIGHT = 28f;
    private static final float KEY_BUTTON_WIDTH = 110f;
    private static final float KEY_BUTTON_HEIGHT = 27f;
    private static final float ACTION_BUTTON_WIDTH = 240f;
    private static final float ACTION_BUTTON_HEIGHT = 45f;

    private final GameState state;
    private final Settings settings;

    private final MenuBackground background = new MenuBackground();
    private final SpriteBatch batch = new SpriteBatch();

    private final Button[][] volumeButtons = new Button[3][2];
    private final Button[] assignButtons;
    private final Button backButton;
    private final Button resetButton;

    private Settings.Action waitingAction;
    private String status = "";

    private int screenWidth = -1;
    private int screenHeight = -1;
    private float panelX;
    private float panelY;
    private float panelWidth;
    private float panelHeight;
    private float titleCenterY;
    private final float[] volumeRowCenters = new float[3];
    private float volumeNameX;
    private float volumeValueCenterX;
    private float statusCenterY;
    private final float[] columnX = new float[KEY_COLUMNS];
    private float columnWidth;
    private float keyStartCenterY;
    private float keyRowGap;

    public SettingsMenu(GameState state, Settings settings) {
        this.state = state;
        this.settings = settings;

        for (int type = 0; type < 3; type++) {
            final int volumeType = type;

            Button minus = createButton("-");
            Button plus = createButton("+");
            minus.setFont(Fonts.small);
            plus.setFont(Fonts.small);

            minus.onClick(b -> changeVolume(volumeType, -VOLUME_STEP));
            plus.onClick(b -> changeVolume(volumeType, VOLUME_STEP));

            volumeButtons[type][0] = minus;
            volumeButtons[type][1] = plus;

            items.add(minus);
            items.add(plus);
        }

        Settings.Action[] actions = Settings.Action.values();
        assignButtons = new Button[actions.length];

        for (int i = 0; i < actions.length; i++) {
            final Settings.Action action = actions[i];

            Button assign = createButton("НАЗНАЧИТЬ");
            assign.setFont(Fonts.small);
            assign.onClick(b -> {
                waitingAction = action;
                status = "Нажмите новую клавишу";
            });

            assignButtons[i] = assign;
            items.add(assign);
        }

        backButton = createButton("НАЗАД");
        resetButton = createButton("ПО УМОЛЧАНИЮ");

        backButton.onClick(b -> {
            settings.save();
            Audio.updateVolumes();
            waitingAction = null;
            status = "";
            state.closeSettings();
        });

        resetButton.onClick(b -> {
            settings.resetDefaults();
            Audio.updateVolumes();
            waitingAction = null;
            status = "Настройки сброшены";
        });

        items.add(backButton);
        items.add(resetButton);

        layout();
    }

    private Button createButton(String text) {
        Button button = new Button(0f, 0f, 0f, 0f, text);

        button.setTextCentered(true);
        UiStyle.styleButton(button, false);

        return button;
    }

    private int getKeyRows() {
        int actions = Settings.Action.values().length;
        return (actions + KEY_COLUMNS - 1) / KEY_COLUMNS;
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

        for (int i = 0; i < volumeRowCenters.length; i++) {
            volumeRowCenters[i] = panelTop - 106f - i * VOLUME_ROW_GAP;
        }

        volumeNameX = panelX + 70f;

        float plusX = panelX + panelWidth - 100f - VOLUME_BUTTON_WIDTH;
        float minusX = plusX - 145f;
        volumeValueCenterX =
                (minusX + VOLUME_BUTTON_WIDTH + plusX) / 2f;

        for (int type = 0; type < 3; type++) {
            float buttonY = volumeRowCenters[type] - VOLUME_BUTTON_HEIGHT / 2f;

            volumeButtons[type][0].setBounds(
                    minusX,
                    buttonY,
                    VOLUME_BUTTON_WIDTH,
                    VOLUME_BUTTON_HEIGHT
            );
            volumeButtons[type][1].setBounds(
                    plusX,
                    buttonY,
                    VOLUME_BUTTON_WIDTH,
                    VOLUME_BUTTON_HEIGHT
            );
        }

        float actionY = panelY + 18f;
        float actionGap = 40f;

        backButton.setBounds(
                centerX - actionGap / 2f - ACTION_BUTTON_WIDTH,
                actionY,
                ACTION_BUTTON_WIDTH,
                ACTION_BUTTON_HEIGHT
        );
        resetButton.setBounds(
                centerX + actionGap / 2f,
                actionY,
                ACTION_BUTTON_WIDTH,
                ACTION_BUTTON_HEIGHT
        );

        statusCenterY = actionY + ACTION_BUTTON_HEIGHT + 22f;

        int rows = getKeyRows();
        float sideMargin = 30f;
        float columnGap = 20f;

        columnWidth =
                (panelWidth - sideMargin * 2f - columnGap) / KEY_COLUMNS;
        columnX[0] = panelX + sideMargin;
        columnX[1] = columnX[0] + columnWidth + columnGap;

        keyStartCenterY = panelTop - 230f;
        float keyBottomCenterY = panelY + 126f;

        keyRowGap = rows > 1
                ? (keyStartCenterY - keyBottomCenterY) / (rows - 1)
                : 0f;

        Settings.Action[] actions = Settings.Action.values();

        for (int i = 0; i < actions.length; i++) {
            int column = i / rows;
            int row = i % rows;

            float rowCenter = keyStartCenterY - row * keyRowGap;
            float assignX = columnX[column] + columnWidth - KEY_BUTTON_WIDTH;

            assignButtons[i].setBounds(
                    assignX,
                    rowCenter - KEY_BUTTON_HEIGHT / 2f,
                    KEY_BUTTON_WIDTH,
                    KEY_BUTTON_HEIGHT
            );
        }
    }

    private void changeVolume(int type, float amount) {
        switch (type) {
            case 0:
                settings.masterVolume = MathUtils.clamp(
                        settings.masterVolume + amount, 0f, 1f
                );
                break;

            case 1:
                settings.musicVolume = MathUtils.clamp(
                        settings.musicVolume + amount, 0f, 1f
                );
                break;

            case 2:
                settings.effectsVolume = MathUtils.clamp(
                        settings.effectsVolume + amount, 0f, 1f
                );
                break;
        }

        settings.save();
        Audio.updateVolumes();
    }

    @Override
    public void update() {
        ensureLayout();

        if (waitingAction != null) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                waitingAction = null;
                status = "Назначение отменено";
                return;
            }

            for (int key = 1; key < 256; key++) {
                if (!Gdx.input.isKeyJustPressed(key)) continue;

                if (settings.isKeyUsed(key, waitingAction)) {
                    status = "Эта клавиша уже используется";
                    return;
                }

                settings.setKey(waitingAction, key);
                settings.save();

                waitingAction = null;
                status = "Клавиша назначена";
                return;
            }

            return;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            settings.save();
            Audio.updateVolumes();
            status = "";
            state.closeSettings();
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
                "НАСТРОЙКИ",
                centerX,
                titleCenterY,
                UiStyle.TEXT,
                true
        );

        drawVolume(0, "Общая громкость", settings.masterVolume);
        drawVolume(1, "Громкость музыки", settings.musicVolume);
        drawVolume(2, "Громкость эффектов", settings.effectsVolume);

        Settings.Action[] actions = Settings.Action.values();
        int rows = getKeyRows();

        for (int i = 0; i < actions.length; i++) {
            int column = i / rows;
            int row = i % rows;

            float rowCenter = keyStartCenterY - row * keyRowGap;
            float baseline = UiStyle.centeredTextY(
                    Fonts.small,
                    rowCenter
            );

            UiStyle.drawText(
                    batch,
                    Fonts.small,
                    getActionName(actions[i]),
                    columnX[column],
                    baseline,
                    UiStyle.TEXT_MUTED,
                    true
            );

            String keyName = settings.getKeyName(actions[i]);

            if (waitingAction == actions[i]) {
                keyName = "...";
            }

            UiStyle.drawText(
                    batch,
                    Fonts.small,
                    keyName,
                    columnX[column] + columnWidth * 0.48f,
                    baseline,
                    waitingAction == actions[i]
                            ? UiStyle.ACCENT_TEXT
                            : UiStyle.TEXT,
                    true
            );
        }

        if (!status.isEmpty()) {
            UiStyle.drawTextCentered(
                    batch,
                    Fonts.small,
                    status,
                    centerX,
                    statusCenterY,
                    UiStyle.ACCENT_TEXT,
                    true
            );
        }

        batch.end();
    }

    private void drawVolume(int index, String name, float value) {
        float rowCenter = volumeRowCenters[index];

        UiStyle.drawText(
                batch,
                Fonts.ui,
                name,
                volumeNameX,
                UiStyle.centeredTextY(Fonts.ui, rowCenter),
                UiStyle.TEXT,
                true
        );

        String text = Math.round(value * 100f) + "%";

        UiStyle.drawTextCentered(
                batch,
                Fonts.ui,
                text,
                volumeValueCenterX,
                rowCenter,
                UiStyle.ACCENT_TEXT,
                true
        );
    }

    private String getActionName(Settings.Action action) {
        switch (action) {
            case MOVE_UP: return "Движение вверх";
            case MOVE_DOWN: return "Движение вниз";
            case MOVE_LEFT: return "Движение влево";
            case MOVE_RIGHT: return "Движение вправо";
            case ROTATE_BLOCK: return "Поворот блока";
            case FLIP_BLOCK: return "Отражение блока";
            case MINE_ORE: return "Добыча руды";
            case SHOOT: return "Стрельба";
            case TOGGLE_CURSOR: return "Скрыть курсор";
            case ZOOM_IN: return "Приблизить камеру";
            case ZOOM_OUT: return "Отдалить камеру";
            case OPEN_INVENTORY: return "Открыть инвентарь";
            case SAVE_GAME: return "Сохранить игру";
            case HOTBAR_1: return "Слот хотбара 1";
            case HOTBAR_2: return "Слот хотбара 2";
            case HOTBAR_3: return "Слот хотбара 3";
            case HOTBAR_4: return "Слот хотбара 4";
            case HOTBAR_5: return "Слот хотбара 5";
            case HOTBAR_6: return "Слот хотбара 6";
            case HOTBAR_7: return "Слот хотбара 7";
            case HOTBAR_8: return "Слот хотбара 8";
            case HOTBAR_9: return "Слот хотбара 9";
            case HOTBAR_10: return "Слот хотбара 10";
            default: return action.name();
        }
    }

    @Override
    public void dispose() {
        super.dispose();
        background.dispose();
        batch.dispose();
    }
}
