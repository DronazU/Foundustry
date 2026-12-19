package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import foundustry.core.game.GameState;
import foundustry.core.game.Settings;
import foundustry.graphics.Fonts;
import foundustry.ui.UI;
import foundustry.ui.uiItems.Button;

public class SettingsMenu extends UI {

    private static final float VOLUME_STEP = 0.1f;
    private static final float ROW_GAP = 34f;
    private static final int KEY_ROWS = 12;
    private static final float BUTTON_HEIGHT = 27f;

    private static final float PANEL_WIDTH = 780f;
    private static final float PANEL_HEIGHT = 770f;

    private final GameState state;
    private final Settings settings;

    private final MenuBackground background = new MenuBackground();
    private final SpriteBatch batch = new SpriteBatch();

    private Settings.Action waitingAction;
    private String status = "";

    private final float panelX;
    private final float panelY;

    public SettingsMenu(GameState state, Settings settings) {
        this.state = state;
        this.settings = settings;

        float width = Math.min(PANEL_WIDTH, Gdx.graphics.getWidth() - 20f);
        float height = Math.min(PANEL_HEIGHT, Gdx.graphics.getHeight() - 20f);

        panelX = (Gdx.graphics.getWidth() - width) / 2f;
        panelY = (Gdx.graphics.getHeight() - height) / 2f;

        float centerX = panelX + width / 2f;
        float centerY = panelY + height / 2f;

        addVolumeControls(centerX, centerY);
        addKeyControls(centerY);

        Button back = new Button(
                centerX - 260f,
                panelY + 15f,
                240f,
                45f,
                "НАЗАД"
        );

        Button reset = new Button(
                centerX + 20f,
                panelY + 15f,
                240f,
                45f,
                "ПО УМОЛЧАНИЮ"
        );

        back.setTextCentered(true);
        reset.setTextCentered(true);

        back.onHover(b -> b.setFillColor(Color.LIGHT_GRAY));
        reset.onHover(b -> b.setFillColor(Color.LIGHT_GRAY));

        back.onClick(b -> {
            settings.save();
            waitingAction = null;
            state.setState(GameState.State.MENU);
        });

        reset.onClick(b -> {
            settings.resetDefaults();
            waitingAction = null;
            status = "Настройки сброшены";
        });

        items.add(back);
        items.add(reset);
    }

    private void addVolumeControls(float centerX, float centerY) {
        addVolumeRow(centerX, centerY + 300f, 0);
        addVolumeRow(centerX, centerY + 255f, 1);
        addVolumeRow(centerX, centerY + 210f, 2);
    }

    private void addVolumeRow(float centerX, float y, int type) {
        Button minus = createButton(
                centerX + 90f,
                y - BUTTON_HEIGHT / 2f,
                55f,
                BUTTON_HEIGHT,
                "-"
        );

        Button plus = createButton(
                centerX + 235f,
                y - BUTTON_HEIGHT / 2f,
                55f,
                BUTTON_HEIGHT,
                "+"
        );

        minus.onClick(b -> changeVolume(type, -VOLUME_STEP));
        plus.onClick(b -> changeVolume(type, VOLUME_STEP));

        items.add(minus);
        items.add(plus);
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
    }

    private void addKeyControls(float centerY) {
        Settings.Action[] actions = Settings.Action.values();

        for (int i = 0; i < actions.length; i++) {
            int column = i / KEY_ROWS;
            int row = i % KEY_ROWS;

            float columnX = panelX + (column == 0 ? 30f : 405f);
            float y = centerY + 105f - row * ROW_GAP;

            Settings.Action action = actions[i];

            Button assign = createButton(
                    columnX + 245f,
                    y - BUTTON_HEIGHT / 2f,
                    110f,
                    BUTTON_HEIGHT,
                    "НАЗНАЧИТЬ"
            );

            assign.onClick(b -> {
                waitingAction = action;
                status = "Нажмите новую клавишу";
            });

            items.add(assign);
        }
    }

    private Button createButton(
            float x,
            float y,
            float width,
            float height,
            String text
    ) {
        Button button = new Button(x, y, width, height, text);

        button.setTextCentered(true);
        button.onHover(b -> b.setFillColor(Color.LIGHT_GRAY));

        return button;
    }

    @Override
    public void update() {
        super.update();

        if (waitingAction == null) return;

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
    }

    @Override
    public void render() {
        float centerX = panelX + Math.min(PANEL_WIDTH, Gdx.graphics.getWidth() - 20f) / 2f;
        float centerY = panelY + Math.min(PANEL_HEIGHT, Gdx.graphics.getHeight() - 20f) / 2f;

        background.render(
                Math.min(PANEL_WIDTH, Gdx.graphics.getWidth() - 20f),
                Math.min(PANEL_HEIGHT, Gdx.graphics.getHeight() - 20f)
        );

        super.render();

        batch.begin();

        Fonts.ui.draw(batch, "НАСТРОЙКИ", centerX - 75f, centerY + 365f);

        drawVolume(centerX, centerY + 300f, "Общая громкость", settings.masterVolume);
        drawVolume(centerX, centerY + 255f, "Громкость музыки", settings.musicVolume);
        drawVolume(centerX, centerY + 210f, "Громкость эффектов", settings.effectsVolume);

        Settings.Action[] actions = Settings.Action.values();

        for (int i = 0; i < actions.length; i++) {
            int column = i / KEY_ROWS;
            int row = i % KEY_ROWS;

            float columnX = panelX + (column == 0 ? 30f : 405f);
            float y = centerY + 105f - row * ROW_GAP;

            Fonts.small.draw(
                    batch,
                    getActionName(actions[i]),
                    columnX,
                    y + 5f
            );

            String keyName = settings.getKeyName(actions[i]);

            if (waitingAction == actions[i]) {
                keyName = "...";
            }

            Fonts.small.draw(
                    batch,
                    keyName,
                    columnX + 185f,
                    y + 5f
            );
        }

        if (!status.isEmpty()) {
            Fonts.small.draw(batch, status, centerX - 75f, panelY + 75f);
        }

        batch.end();
    }

    private void drawVolume(float centerX, float y, String name, float value) {
        Fonts.ui.draw(batch, name, centerX - 320f, y);

        Fonts.ui.draw(
                batch,
                Math.round(value * 100f) + "%",
                centerX + 150f,
                y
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