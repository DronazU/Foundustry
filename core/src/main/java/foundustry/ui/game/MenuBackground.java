package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

public class MenuBackground {

    private final ShapeRenderer shape = new ShapeRenderer();

    public void render(float panelWidth, float panelHeight) {
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();

        float panelX = (screenWidth - panelWidth) / 2f;
        float panelY = (screenHeight - panelHeight) / 2f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0f, 0f, 0f, 0.45f);
        shape.rect(0f, 0f, screenWidth, screenHeight);

        shape.setColor(0.32f, 0.32f, 0.32f, 0.78f);
        shape.rect(panelX, panelY, panelWidth, panelHeight);

        shape.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    public void dispose() {
        shape.dispose();
    }
}