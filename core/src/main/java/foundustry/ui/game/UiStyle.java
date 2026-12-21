package foundustry.ui.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.graphics.Fonts;
import foundustry.types.item.Item;
import foundustry.ui.uiItems.Button;

import java.util.List;

public final class UiStyle {

    public static final Color PANEL_SHADOW = new Color(0f, 0f, 0f, 0.45f);
    public static final Color PANEL_BORDER = new Color(0.02f, 0.025f, 0.03f, 1f);
    public static final Color PANEL_BORDER_LIGHT = new Color(0.32f, 0.35f, 0.38f, 1f);
    public static final Color PANEL_BG = new Color(0.075f, 0.082f, 0.09f, 0.97f);
    public static final Color PANEL_HEADER = new Color(0.14f, 0.15f, 0.165f, 1f);
    public static final Color PANEL_ACCENT = new Color(0.93f, 0.58f, 0.16f, 1f);

    public static final Color SLOT_SHADOW = new Color(0f, 0f, 0f, 0.55f);
    public static final Color SLOT_BORDER = new Color(0.035f, 0.04f, 0.045f, 1f);
    public static final Color SLOT_BG = new Color(0.16f, 0.17f, 0.185f, 1f);
    public static final Color SLOT_BG_DARK = new Color(0.10f, 0.11f, 0.12f, 1f);
    public static final Color SLOT_BG_HOVER = new Color(0.21f, 0.225f, 0.245f, 1f);
    public static final Color SLOT_BG_SELECTED = new Color(0.28f, 0.205f, 0.09f, 1f);
    public static final Color SLOT_BEVEL_LIGHT = new Color(0.43f, 0.46f, 0.50f, 0.65f);
    public static final Color SLOT_BEVEL_DARK = new Color(0.02f, 0.02f, 0.025f, 0.8f);

    public static final Color HOVER_BORDER = new Color(0.68f, 0.82f, 0.96f, 1f);
    public static final Color SELECTED_BORDER = new Color(1f, 0.72f, 0.22f, 1f);
    public static final Color VALID_BORDER = new Color(0.32f, 0.88f, 0.45f, 1f);
    public static final Color INVALID_BORDER = new Color(0.96f, 0.27f, 0.24f, 1f);
    public static final Color PARTIAL_ACCENT = new Color(1f, 0.80f, 0.30f, 1f);

    public static final Color TEXT = new Color(0.94f, 0.95f, 0.96f, 1f);
    public static final Color TEXT_MUTED = new Color(0.62f, 0.66f, 0.70f, 1f);
    public static final Color COUNT_COLOR = new Color(1f, 0.94f, 0.78f, 1f);
    public static final Color ACCENT_TEXT = new Color(1f, 0.74f, 0.30f, 1f);
    public static final Color SUCCESS_TEXT = new Color(0.55f, 0.95f, 0.62f, 1f);
    public static final Color ERROR_TEXT = new Color(1f, 0.47f, 0.42f, 1f);
    public static final Color PROGRESS_BG = new Color(0.09f, 0.10f, 0.11f, 1f);
    public static final Color PROGRESS_FILL = new Color(0.96f, 0.62f, 0.18f, 1f);

    private static final GlyphLayout LAYOUT = new GlyphLayout();

    private UiStyle() {
    }

    public static void drawPanel(
            ShapeRenderer shape,
            float x,
            float y,
            float width,
            float height
    ) {

        shape.setColor(PANEL_SHADOW);
        shape.rect(x + 5f, y - 5f, width, height);

        shape.setColor(PANEL_BORDER);
        shape.rect(x - 2f, y - 2f, width + 4f, height + 4f);

        shape.setColor(PANEL_BORDER_LIGHT);
        shape.rect(x - 1f, y - 1f, width + 2f, height + 2f);

        shape.setColor(PANEL_BG);
        shape.rect(x, y, width, height);

        shape.setColor(PANEL_HEADER);
        shape.rect(x, y + height - 8f, width, 8f);

        shape.setColor(PANEL_ACCENT);
        shape.rect(x, y + height - 10f, width, 2f);

        shape.setColor(0.22f, 0.24f, 0.27f, 1f);
        shape.rect(x + 8f, y + height - 5f, 4f, 4f);
        shape.rect(x + width - 12f, y + height - 5f, 4f, 4f);
        shape.rect(x + 8f, y + 5f, 4f, 4f);
        shape.rect(x + width - 12f, y + 5f, 4f, 4f);
    }

    public static void drawSlot(
            ShapeRenderer shape,
            float x,
            float y,
            float size,
            boolean hovered,
            boolean selected,
            boolean validDrop,
            boolean invalidDrop,
            boolean partial
    ) {
        shape.setColor(SLOT_SHADOW);
        shape.rect(x + 2f, y - 2f, size, size);

        shape.setColor(SLOT_BORDER);
        shape.rect(x, y, size, size);

        Color frame = SLOT_BORDER;
        if (invalidDrop) {
            frame = INVALID_BORDER;
        } else if (selected) {
            frame = SELECTED_BORDER;
        } else if (validDrop) {
            frame = VALID_BORDER;
        } else if (hovered) {
            frame = HOVER_BORDER;
        }

        shape.setColor(frame);
        shape.rect(x + 2f, y + 2f, size - 4f, size - 4f);

        shape.setColor(SLOT_BG_DARK);
        shape.rect(x + 4f, y + 4f, size - 8f, size - 8f);

        Color fill = selected ? SLOT_BG_SELECTED : (hovered ? SLOT_BG_HOVER : SLOT_BG);
        shape.setColor(fill);
        shape.rect(x + 5f, y + 5f, size - 10f, size - 10f);

        shape.setColor(SLOT_BEVEL_LIGHT);
        shape.rect(x + 5f, y + size - 7f, size - 10f, 2f);
        shape.setColor(SLOT_BEVEL_DARK);
        shape.rect(x + 5f, y + 5f, size - 10f, 2f);

        if (partial) {
            shape.setColor(PARTIAL_ACCENT);
            shape.rect(x + 3f, y + 3f, size - 6f, 2f);
        }
    }

    public static void drawProgressBar(
            ShapeRenderer shape,
            float x,
            float y,
            float width,
            float height,
            float progress
    ) {
        shape.setColor(SLOT_BORDER);
        shape.rect(x - 2f, y - 2f, width + 4f, height + 4f);
        shape.setColor(PROGRESS_BG);
        shape.rect(x, y, width, height);

        float clamped = Math.max(0f, Math.min(1f, progress));
        if (clamped > 0f) {
            shape.setColor(PROGRESS_FILL);
            shape.rect(x, y, width * clamped, height);
            shape.setColor(1f, 0.85f, 0.50f, 0.8f);
            shape.rect(x, y + height - 3f, width * clamped, 2f);
        }
    }

    public static void drawItem(
            SpriteBatch batch,
            Item item,
            float x,
            float y,
            float size,
            float alpha
    ) {
        if (item == null || item.region == null) return;

        Color previous = batch.getColor();
        float r = previous.r;
        float g = previous.g;
        float b = previous.b;
        float a = previous.a;

        batch.setColor(1f, 1f, 1f, Math.max(0f, Math.min(1f, alpha)));
        batch.draw(item.region, x, y, size, size);
        batch.setColor(r, g, b, a);
    }

    public static void drawItemTinted(
            SpriteBatch batch,
            Item item,
            float x,
            float y,
            float size,
            Color tint,
            float alpha
    ) {
        if (item == null || item.region == null) return;

        Color previous = batch.getColor();
        float r = previous.r;
        float g = previous.g;
        float b = previous.b;
        float a = previous.a;

        batch.setColor(
                tint.r,
                tint.g,
                tint.b,
                Math.max(0f, Math.min(1f, alpha))
        );
        batch.draw(item.region, x, y, size, size);
        batch.setColor(r, g, b, a);
    }

    public static void drawCount(
            SpriteBatch batch,
            int amount,
            float slotX,
            float slotY,
            float slotSize,
            boolean large
    ) {
        if (amount <= 0) return;

        BitmapFont font = large ? Fonts.ui : Fonts.small;
        String text = String.valueOf(amount);

        LAYOUT.setText(font, text);

        float padding = large ? 4f : 3f;
        float textX = slotX + slotSize - padding - LAYOUT.width;
        float textY = slotY + padding
                + font.getAscent()
                + font.getCapHeight();

        font.setColor(0f, 0f, 0f, 0.92f);
        font.draw(batch, text, textX + 1.2f, textY - 1.2f);
        font.draw(batch, text, textX - 1f, textY + 0.8f);
        font.draw(batch, text, textX + 1f, textY + 0.8f);
        font.setColor(COUNT_COLOR);
        font.draw(batch, text, textX, textY);

        font.setColor(Color.WHITE);
    }

    public static void drawText(
            SpriteBatch batch,
            BitmapFont font,
            String text,
            float x,
            float y,
            Color color,
            boolean shadow
    ) {
        if (text == null || text.isEmpty()) return;

        if (shadow) {
            font.setColor(0f, 0f, 0f, 0.8f);
            font.draw(batch, text, x + 1.2f, y - 1.2f);
        }

        font.setColor(color);
        font.draw(batch, text, x, y);
        font.setColor(Color.WHITE);
    }

    public static float measure(BitmapFont font, String text) {
        LAYOUT.setText(font, text);
        return LAYOUT.width;
    }

    public static float centeredTextY(
            BitmapFont font,
            float centerY
    ) {
        return centerY + font.getAscent() + font.getCapHeight() / 2f;
    }

    public static void drawTextCentered(
            SpriteBatch batch,
            BitmapFont font,
            String text,
            float centerX,
            float centerY,
            Color color,
            boolean shadow
    ) {
        if (text == null || text.isEmpty()) return;

        float x = centerX - measure(font, text) / 2f;
        float y = centeredTextY(font, centerY);
        drawText(batch, font, text, x, y, color, shadow);
    }

    public static void styleButton(Button button, boolean primary) {
        if (button == null) return;

        button.setBorderThickness(2f);

        if (primary) {
            button.setDefaultStyle(
                    new Color(PANEL_ACCENT),
                    new Color(0.20f, 0.12f, 0.03f, 1f),
                    new Color(1f, 0.70f, 0.26f, 1f),
                    new Color(1f, 0.86f, 0.55f, 1f),
                    new Color(0.08f, 0.07f, 0.05f, 1f)
            );
            button.setDisabledStyle(
                    new Color(SLOT_BG_DARK),
                    new Color(SLOT_BORDER),
                    new Color(TEXT_MUTED)
            );
        } else {
            button.setDefaultStyle(
                    new Color(SLOT_BG),
                    new Color(SLOT_BORDER),
                    new Color(SLOT_BG_HOVER),
                    new Color(SELECTED_BORDER),
                    new Color(TEXT)
            );
            button.setDisabledStyle(
                    new Color(SLOT_BG_DARK),
                    new Color(SLOT_BORDER),
                    new Color(TEXT_MUTED)
            );
        }
    }

    public static void wrapText(
            BitmapFont font,
            String text,
            float maxWidth,
            List<String> out
    ) {
        out.clear();
        if (text == null) return;

        String trimmed = text.trim();
        if (trimmed.isEmpty()) return;

        String[] words = trimmed.split("\\s+");
        StringBuilder line = new StringBuilder();

        for (String word : words) {
            if (line.length() == 0) {
                line.append(word);
                continue;
            }

            int previousLength = line.length();
            line.append(' ').append(word);

            if (measure(font, line.toString()) > maxWidth) {
                line.setLength(previousLength);
                out.add(line.toString());
                line.setLength(0);
                line.append(word);
            }
        }

        if (line.length() > 0) {
            out.add(line.toString());
        }
    }
}
