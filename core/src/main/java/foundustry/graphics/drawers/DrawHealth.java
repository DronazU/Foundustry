package foundustry.graphics.drawers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.core.Init;
import foundustry.core.Vars;
import foundustry.world.Building;
import foundustry.world.World;
import foundustry.world.player.Player;

public class DrawHealth {
    private static final float BAR_HEIGHT = 4f; /* Health bar height */

    private final ShapeRenderer renderer = new ShapeRenderer(); /* Bar renderer */

    // Draws bars only for damaged buildings and the player.
    public void render(World world, Player player) {
        if (world == null) return;

        renderer.setProjectionMatrix(Init.camera.combined);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        renderer.begin(ShapeRenderer.ShapeType.Filled);

        world.forEachTile(tile -> {
            if (!tile.isBuildingAnchor() || tile.build == null) return;

            Building building = tile.build;

            if (!building.isDamaged() || building.isDestroyed()) return;

            float maxHealth = building.getMaxHealth();
            if (maxHealth <= 0f) return;

            float size = building.getSize() * Vars.tileSize;
            float width = Math.max(24f, size * 0.8f);
            float x = building.tileX * Vars.tileSize + (size - width) / 2f;
            float y = (building.tileY + building.getSize()) * Vars.tileSize + 4f;

            drawBar(x, y, width, building.health / maxHealth);
        });

        if (player != null && player.health < Player.MAX_HEALTH) {
            float width = 32f;
            float x = player.unit.x - width / 2f;
            float y = player.unit.y + 20f;

            drawBar(x, y, width, player.health / Player.MAX_HEALTH);
        }

        renderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawBar(float x, float y, float width, float fraction) {
        float clamped = Math.max(0f, Math.min(1f, fraction));

        renderer.setColor(0f, 0f, 0f, 0.7f);
        renderer.rect(x - 1f, y - 1f, width + 2f, BAR_HEIGHT + 2f);

        renderer.setColor(1f - clamped, clamped, 0.1f, 0.95f);
        renderer.rect(x, y, width * clamped, BAR_HEIGHT);
    }

    public void dispose() {
        renderer.dispose();
    }
}
