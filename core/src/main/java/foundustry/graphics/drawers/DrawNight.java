package foundustry.graphics.drawers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;

public class DrawNight {

    private final ShapeRenderer renderer = new ShapeRenderer();
    private final Matrix4 projection = new Matrix4();

    public void render(float darkness) {
        if (darkness <= 0f) return;

        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();

        projection.setToOrtho2D(0f, 0f, width, height);
        renderer.setProjectionMatrix(projection);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(
                GL20.GL_SRC_ALPHA,
                GL20.GL_ONE_MINUS_SRC_ALPHA
        );

        renderer.begin(ShapeRenderer.ShapeType.Filled);

        renderer.setColor(
                0.035f,
                0.045f,
                0.12f,
                darkness
        );

        renderer.rect(0f, 0f, width, height);

        renderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    public void dispose() {
        renderer.dispose();
    }
}