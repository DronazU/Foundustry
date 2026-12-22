package foundustry.ui.uiItems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.core.audio.Sounds;
import foundustry.graphics.Fonts;
import foundustry.ui.UIItem;
import foundustry.ui.UiLayout;

import java.util.function.Consumer;

public class Button extends UIItem {

    private static final Color DEFAULT_COLOR = Color.GRAY;

    private static final float ICON_MAX_SIZE = 40f;
    private static final float TEXT_INSET_X = 20f;

    private static final GlyphLayout layout = new GlyphLayout();
    private static long lastClickFrame = -1L;

    private final String text;
    private final TextureRegion icon;

    private boolean enabled = true;

    private final ShapeRenderer shape;
    private final SpriteBatch batch;

    private Color defaultColor = DEFAULT_COLOR;
    private Color defaultBorderColor = null;
    private Color disabledColor = Color.DARK_GRAY;
    private Color disabledBorderColor = null;
    private Color borderColor = null;
    private Color hoverColor = null;
    private Color hoverBorderColor = null;
    private Color textColor = Color.WHITE;
    private Color disabledTextColor = new Color(0.55f, 0.55f, 0.55f, 1f);
    private float borderThickness = 2f;

    private Color color = DEFAULT_COLOR;
    private boolean textCentered;
    private BitmapFont font;

    private Consumer<Button> hoverListener;
    private Consumer<Button> clickListener;

    public Button(float x, float y, float width, float height, String text) {
        this(x, y, width, height, text, null);
    }

    public Button(float x, float y, float width, float height, TextureRegion icon) {
        this(x, y, width, height, null, icon);
    }

    private Button(float x, float y, float width, float height,
                   String text, TextureRegion icon) {
        super(x, y, width, height);

        this.text = text;
        this.icon = icon;

        shape = new ShapeRenderer();
        batch = new SpriteBatch();
    }

    @Override
    public void update() {
        boolean hovered = enabled && isHovered();

        if (hovered) {
            if (hoverColor != null) {
                setFillColor(hoverColor);
                setBorderColor(hoverBorderColor);
            }

            if (hoverListener != null) {
                hoverListener.accept(this);
            }

            if (hoverColor == null && hoverListener == null) {
                setDefaultButtonState();
            }
        } else {
            setDefaultButtonState();
        }

        long frameId = Gdx.graphics.getFrameId();
        if (enabled && hovered && Gdx.input.justTouched()
                && clickListener != null && lastClickFrame != frameId) {
            lastClickFrame = frameId;
            Sounds.buttonClick.play();
            clickListener.accept(this);
        }
    }

    @Override
    public void render() {
        shape.begin(ShapeRenderer.ShapeType.Filled);

        if (borderColor != null) {
            shape.setColor(borderColor);
            shape.rect(
                    x - borderThickness,
                    y - borderThickness,
                    width + borderThickness * 2f,
                    height + borderThickness * 2f
            );
        }

        shape.setColor(color);
        shape.rect(x, y, width, height);
        shape.end();

        batch.begin();

        if (icon != null) {
            drawIcon();
        } else if (text != null) {
            drawText();
        }

        batch.end();
    }

    private void drawText() {
        BitmapFont font = getFont();
        float textX = x + TEXT_INSET_X;

        if (textCentered) {
            layout.setText(font, text);
            textX = x + (width - layout.width) / 2f;
        }

        float textY = y + height / 2f
                + font.getAscent()
                + font.getCapHeight() / 2f;

        font.setColor(enabled ? textColor : disabledTextColor);
        font.draw(batch, text, textX, textY);
        font.setColor(Color.WHITE);
    }

    private BitmapFont getFont() {
        return font != null ? font : Fonts.ui;
    }

    public void setFont(BitmapFont font) {
        this.font = font;
    }

    private void drawIcon() {
        float scale = Math.min(
                ICON_MAX_SIZE / icon.getRegionWidth(),
                ICON_MAX_SIZE / icon.getRegionHeight()
        );

        float iconWidth = icon.getRegionWidth() * scale;
        float iconHeight = icon.getRegionHeight() * scale;

        batch.draw(
                icon,
                x + (width - iconWidth) / 2f,
                y + (height - iconHeight) / 2f,
                iconWidth,
                iconHeight
        );
    }

    public boolean isHovered() {
        return UiLayout.mouseOver(x, y, width, height);
    }

    public void onHover(Consumer<Button> listener) {
        this.hoverListener = listener;
    }

    public void onClick(Consumer<Button> listener) {
        this.clickListener = listener;
    }

    public void setFillColor(Color color) {
        this.color = color;
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
    }

    public void setBorderThickness(float borderThickness) {
        this.borderThickness = Math.max(0f, borderThickness);
    }

    public void setTextColor(Color textColor) {
        this.textColor = textColor == null ? Color.WHITE : textColor;
    }

    public void setDefaultStyle(
            Color defaultFill,
            Color defaultBorder,
            Color hoverFill,
            Color hoverBorder,
            Color text
    ) {
        defaultColor = defaultFill == null ? DEFAULT_COLOR : defaultFill;
        defaultBorderColor = defaultBorder;
        hoverColor = hoverFill;
        hoverBorderColor = hoverBorder;
        textColor = text == null ? Color.WHITE : text;

        setDefaultButtonState();
    }

    public void setDisabledStyle(
            Color disabledFill,
            Color disabledBorder,
            Color disabledText
    ) {
        disabledColor = disabledFill == null ? Color.DARK_GRAY : disabledFill;
        disabledBorderColor = disabledBorder;
        disabledTextColor = disabledText == null
                ? new Color(0.55f, 0.55f, 0.55f, 1f)
                : disabledText;

        if (!enabled) {
            setDefaultButtonState();
        }
    }

    public void setTextCentered(boolean textCentered) {
        this.textCentered = textCentered;
    }

    public void setDefaultButtonState() {
        color = enabled ? defaultColor : disabledColor;
        borderColor = enabled ? defaultBorderColor : disabledBorderColor;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        setDefaultButtonState();
    }

    @Override
    public void dispose() {
        shape.dispose();
        batch.dispose();
    }
}
