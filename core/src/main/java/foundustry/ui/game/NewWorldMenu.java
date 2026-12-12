package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.core.game.GameState;
import foundustry.graphics.Fonts;
import foundustry.ui.UI;
import foundustry.ui.uiItems.Button;
import foundustry.ui.uiItems.Label;
import foundustry.world.WorldGenerationSettings;

public class NewWorldMenu extends UI {

    private static final float BUTTON_WIDTH = 55f;
    private static final float BUTTON_HEIGHT = 45f;
    private static final float MIN_VALUE = 0.5f;
    private static final float MAX_VALUE = 2f;
    private static final float STEP = 0.1f;

    private final ShapeRenderer shape = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();

    private float oreFrequency = 1f;
    private float oreVeinSize = 1f;

    private boolean createRequested;

    public NewWorldMenu(GameState state) {
        float centerX = Gdx.graphics.getWidth() / 2f;
        float centerY = Gdx.graphics.getHeight() / 2f;

        Label title = new Label(
                centerX,
                centerY + 190f,
                "СОЗДАНИЕ МИРА",
                Fonts.Style.TITLE,
                true
        );

        Label frequencyLabel = new Label(
                centerX - 240f,
                centerY + 85f,
                "Частота генерации руды",
                Fonts.Style.UI
        );

        Label veinSizeLabel = new Label(
                centerX - 240f,
                centerY - 5f,
                "Размер рудных жил",
                Fonts.Style.UI
        );

        Button frequencyMinus = createButton(
                centerX + 40f,
                centerY + 60f,
                "-"
        );

        Button frequencyPlus = createButton(
                centerX + 180f,
                centerY + 60f,
                "+"
        );

        Button veinSizeMinus = createButton(
                centerX + 40f,
                centerY - 30f,
                "-"
        );

        Button veinSizePlus = createButton(
                centerX + 180f,
                centerY - 30f,
                "+"
        );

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

        Button create = new Button(
                centerX - 160f,
                centerY - 140f,
                150f,
                55f,
                "СОЗДАТЬ"
        );

        Button back = new Button(
                centerX + 10f,
                centerY - 140f,
                150f,
                55f,
                "НАЗАД"
        );

        create.setTextCentered(true);
        back.setTextCentered(true);

        create.onHover(button -> button.setFillColor(Color.LIGHT_GRAY));
        back.onHover(button -> button.setFillColor(Color.LIGHT_GRAY));

        create.onClick(button -> createRequested = true);
        back.onClick(button -> state.setState(GameState.State.MENU));

        items.add(title);
        items.add(frequencyLabel);
        items.add(veinSizeLabel);

        items.add(frequencyMinus);
        items.add(frequencyPlus);
        items.add(veinSizeMinus);
        items.add(veinSizePlus);

        items.add(create);
        items.add(back);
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
        button.onHover(b -> b.setFillColor(Color.LIGHT_GRAY));

        return button;
    }

    public boolean consumeCreateRequest() {
        if (!createRequested) return false;

        createRequested = false;
        return true;
    }

    public WorldGenerationSettings getSettings() {
        return new WorldGenerationSettings(
                oreFrequency,
                oreVeinSize
        );
    }

    @Override
    public void render() {
        shape.begin(ShapeRenderer.ShapeType.Filled);
        shape.setColor(Color.BLACK);
        shape.rect(0f, 0f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        shape.end();

        super.render();

        float centerX = Gdx.graphics.getWidth() / 2f;
        float centerY = Gdx.graphics.getHeight() / 2f;

        batch.begin();

        Fonts.ui.draw(
                batch,
                String.format(java.util.Locale.US, "%.1fx", oreFrequency),
                centerX + 105f,
                centerY + 88f
        );

        Fonts.ui.draw(
                batch,
                String.format(java.util.Locale.US, "%.1fx", oreVeinSize),
                centerX + 105f,
                centerY - 2f
        );

        batch.end();
    }

    @Override
    public void dispose() {
        super.dispose();
        shape.dispose();
        batch.dispose();
    }
}