package foundustry.ui.uiItems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.graphics.Fonts;
import foundustry.ui.UIItem;
import foundustry.ui.UiLayout;
import foundustry.ui.game.UiStyle;

public class TextField extends UIItem {

    private static final float PADDING_X = 12f;
    private static final float BORDER_THICKNESS = 2f;

    private final String placeholder;
    private final boolean password;
    private final int maxLength;

    private final StringBuilder text = new StringBuilder();
    private final ShapeRenderer shape = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final GlyphLayout layout = new GlyphLayout();

    private boolean focused;
    private BitmapFont font = Fonts.ui;

    public TextField(
            float x,
            float y,
            float width,
            float height,
            String placeholder,
            boolean password,
            int maxLength
    ) {
        super(x, y, width, height);
        this.placeholder = placeholder;
        this.password = password;
        this.maxLength = maxLength;
    }

    public String getText() {
        return text.toString();
    }

    public void clear() {
        text.setLength(0);
    }

    public boolean isFocused() {
        return focused;
    }

    public void setFocused(boolean focused) {
        this.focused = focused;
    }

    public boolean isHovered() {
        return UiLayout.mouseOver(x, y, width, height);
    }

    @Override
    public void update() {
    }

    public boolean handleKeyDown(int keycode) {
        if (!focused) return false;

        if (keycode == Input.Keys.BACKSPACE) {
            if (text.length() > 0) {
                text.setLength(text.length() - 1);
            }
            return true;
        }

        if (keycode == Input.Keys.V
                && (Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
                || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT))) {
            pasteClipboard();
            return true;
        }

        return false;
    }

    public boolean handleTyped(char character) {
        if (!focused) return false;
        if (character < 32 || character == 127) return false;
        if (text.length() >= maxLength) return true;

        text.append(character);
        return true;
    }

    private void pasteClipboard() {
        String clipboard = Gdx.app.getClipboard().getContents();
        if (clipboard == null) return;

        for (int i = 0; i < clipboard.length() && text.length() < maxLength; i++) {
            char c = clipboard.charAt(i);
            if (c >= 32 && c != 127) {
                text.append(c);
            }
        }
    }

    @Override
    public void render() {
        if (font == null) return;

        String display = password ? maskText() : text.toString();
        float maxTextWidth = Math.max(0f, width - PADDING_X * 2f);
        display = fitDisplay(display, maxTextWidth);

        layout.setText(font, display);
        float textX = x + PADDING_X;
        float textY = UiStyle.centeredTextY(font, y + height / 2f);
        float caretX = textX + (display.isEmpty() ? 0f : layout.width);

        boolean hovered = isHovered();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        Color border = focused
                ? UiStyle.PANEL_ACCENT
                : (hovered ? UiStyle.HOVER_BORDER : UiStyle.SLOT_BORDER);

        shape.setColor(border);
        shape.rect(
                x - BORDER_THICKNESS,
                y - BORDER_THICKNESS,
                width + BORDER_THICKNESS * 2f,
                height + BORDER_THICKNESS * 2f
        );

        shape.setColor(focused ? UiStyle.SLOT_BG : UiStyle.SLOT_BG_DARK);
        shape.rect(x, y, width, height);

        shape.setColor(UiStyle.SLOT_BEVEL_LIGHT);
        shape.rect(x + 4f, y + height - 4f, width - 8f, 1.5f);

        if (focused && (System.currentTimeMillis() / 500L) % 2 == 0) {
            shape.setColor(UiStyle.PANEL_ACCENT);
            shape.rect(caretX, y + 10f, 2f, height - 20f);
        }

        shape.end();

        batch.begin();

        if (display.isEmpty()) {
            if (placeholder != null && !placeholder.isEmpty()) {
                String shown = fitDisplay(placeholder, maxTextWidth);
                font.setColor(UiStyle.TEXT_MUTED);
                font.draw(batch, shown, textX, textY);
                font.setColor(Color.WHITE);
            }
        } else {
            font.setColor(UiStyle.TEXT);
            font.draw(batch, display, textX, textY);
            font.setColor(Color.WHITE);
        }

        batch.end();
    }

    private String maskText() {
        return "•".repeat(text.length());
    }

    private String fitDisplay(String value, float maxWidth) {
        if (value == null || value.isEmpty()) return "";
        if (maxWidth <= 0f) return "";

        layout.setText(font, value);
        if (layout.width <= maxWidth) {
            return value;
        }

        int start = 0;
        String shown = value;

        while (start < value.length() - 1) {
            start++;
            shown = value.substring(start);
            layout.setText(font, shown);
            if (layout.width <= maxWidth) {
                return shown;
            }
        }

        return shown;
    }

    public void setFont(BitmapFont font) {
        this.font = font;
    }

    @Override
    public void dispose() {
        shape.dispose();
        batch.dispose();
    }
}
