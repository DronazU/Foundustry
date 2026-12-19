package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.graphics.Fonts;
import foundustry.types.Block;
import foundustry.types.Category;
import foundustry.types.item.Item;
import foundustry.types.item.ItemStack;
import foundustry.world.contentRegister.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Draws the stack held on the mouse pointer and an item information tooltip
 * for the hovered slot. Rendered last, above every other UI panel.
 */
public class CursorOverlay {

    private static final float CURSOR_SLOT_SIZE = 46f;

    private static final float MAX_CONTENT_WIDTH = 340f;
    private static final float LABEL_VALUE_GAP = 12f;

    private static final float TITLE_BASELINE = 22f;
    private static final float SECTION_GAP = 20f;
    private static final float AFTER_DESCRIPTION_GAP = 34f;
    private static final float DESC_LINE_HEIGHT = 16f;

    private static final float ROW_LINE_HEIGHT = 17f;
    private static final float TEXT_BASELINE_IN_ROW = 12f;

    private static final float ICON_SLOT_SIZE = 36f;
    private static final float ICON_GAP = 8f;
    private static final float ICON_ROW_HEIGHT = 42f;
    private static final float ICON_TOP_PADDING = 3f;
    private static final float ICON_LABEL_BASELINE = 26f;

    private static final float BOTTOM_PADDING = 10f;

    private static final class PropertyRow {
        final String label;
        final String value;
        final List<String> valueLines = new ArrayList<>();
        final List<ItemStack> recipeItems = new ArrayList<>();
        float topOffset;
        float height;

        PropertyRow(String label, String value) {
            this.label = label;
            this.value = value;
        }

        PropertyRow(String label, List<ItemStack> recipeItems) {
            this.label = label;
            this.value = null;
            this.recipeItems.addAll(recipeItems);
        }

        boolean isRecipeRow() {
            return !recipeItems.isEmpty();
        }
    }

    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shape = new ShapeRenderer();

    private final List<PropertyRow> rows = new ArrayList<>();
    private final List<String> descriptionLines = new ArrayList<>();

    public void render(CursorStack cursor) {
        if (cursor == null) return;

        CursorStack.HoverInfo hover = cursor.getHover();
        boolean hasCursor = cursor.hasItems();

        if (!hasCursor && hover == null) return;

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float mouseX = Gdx.input.getX();
        float mouseY = screenHeight - Gdx.input.getY();

        float cursorSlotX = mouseX + 7f;
        float cursorSlotY = mouseY - CURSOR_SLOT_SIZE - 7f;

        // Tooltip layout
        float tooltipX = 0f;
        float tooltipY = 0f;
        float tooltipWidth = 0f;
        float tooltipHeight = 0f;
        float labelColumnWidth = 0f;
        float descLastOffset = 0f;
        float rowsTopOffset = 0f;
        int iconsPerLine = 1;
        String tooltipTitle = "";
        boolean hasDescription = false;
        boolean hasRows = false;

        rows.clear();
        descriptionLines.clear();

        if (hover != null) {
            Item item = hover.item;

            tooltipTitle = displayName(item);
            if (hover.amount > 0) {
                tooltipTitle += "  ×" + hover.amount;
            }

            UiStyle.wrapText(
                    Fonts.small,
                    item.description,
                    MAX_CONTENT_WIDTH,
                    descriptionLines
            );
            hasDescription = !descriptionLines.isEmpty();

            collectProperties(item);
            hasRows = !rows.isEmpty();

            for (PropertyRow row : rows) {
                labelColumnWidth = Math.max(
                        labelColumnWidth,
                        UiStyle.measure(Fonts.small, row.label)
                );
            }

            float valueColumnWidth = Math.max(
                    60f,
                    MAX_CONTENT_WIDTH - labelColumnWidth - LABEL_VALUE_GAP
            );
            iconsPerLine = Math.max(
                    1,
                    (int) ((valueColumnWidth + ICON_GAP)
                            / (ICON_SLOT_SIZE + ICON_GAP))
            );

            for (PropertyRow row : rows) {
                if (row.isRecipeRow()) continue;

                UiStyle.wrapText(
                        Fonts.small,
                        row.value,
                        valueColumnWidth,
                        row.valueLines
                );
                if (row.valueLines.isEmpty()) {
                    row.valueLines.add("");
                }
            }

            float contentWidth = UiStyle.measure(Fonts.ui, tooltipTitle);

            for (String line : descriptionLines) {
                contentWidth = Math.max(
                        contentWidth,
                        UiStyle.measure(Fonts.small, line)
                );
            }

            for (PropertyRow row : rows) {
                if (row.isRecipeRow()) {
                    int visibleIcons = Math.min(
                            row.recipeItems.size(),
                            iconsPerLine
                    );
                    float iconsWidth = visibleIcons * ICON_SLOT_SIZE
                            + Math.max(0, visibleIcons - 1) * ICON_GAP;

                    contentWidth = Math.max(
                            contentWidth,
                            labelColumnWidth + LABEL_VALUE_GAP + iconsWidth
                    );
                    continue;
                }

                float maxValueWidth = 0f;
                for (String line : row.valueLines) {
                    maxValueWidth = Math.max(
                            maxValueWidth,
                            UiStyle.measure(Fonts.small, line)
                    );
                }
                contentWidth = Math.max(
                        contentWidth,
                        labelColumnWidth + LABEL_VALUE_GAP + maxValueWidth
                );
            }

            if (hasDescription) {
                float descFirstOffset = TITLE_BASELINE + SECTION_GAP;
                descLastOffset = descFirstOffset
                        + (descriptionLines.size() - 1) * DESC_LINE_HEIGHT;
                rowsTopOffset = descLastOffset
                        + AFTER_DESCRIPTION_GAP
                        - TEXT_BASELINE_IN_ROW;
            } else {
                rowsTopOffset = TITLE_BASELINE
                        + SECTION_GAP
                        - TEXT_BASELINE_IN_ROW;
            }

            float currentTop = rowsTopOffset;

            for (PropertyRow row : rows) {
                row.topOffset = currentTop;

                if (row.isRecipeRow()) {
                    int lines = (row.recipeItems.size() + iconsPerLine - 1)
                            / iconsPerLine;
                    row.height = Math.max(1, lines) * ICON_ROW_HEIGHT;
                } else {
                    int lines = Math.max(1, row.valueLines.size());
                    row.height = lines * ROW_LINE_HEIGHT;
                }

                currentTop += row.height;
            }

            float contentBottom;
            if (hasRows) {
                contentBottom = currentTop;
            } else if (hasDescription) {
                contentBottom = descLastOffset;
            } else {
                contentBottom = TITLE_BASELINE;
            }

            tooltipHeight = contentBottom + BOTTOM_PADDING;
            tooltipWidth = Math.max(160f, contentWidth) + 26f;

            tooltipX = mouseX + (hasCursor ? 62f : 20f);
            if (tooltipX + tooltipWidth > screenWidth - 6f) {
                tooltipX = mouseX - tooltipWidth - 16f;
            }
            tooltipX = Math.max(6f, tooltipX);

            tooltipY = mouseY - tooltipHeight + 12f;
            if (tooltipY < 6f) {
                tooltipY = 6f;
            }
            tooltipY = Math.min(tooltipY, screenHeight - tooltipHeight - 6f);
        }

        // Cursor stack background
        shape.begin(ShapeRenderer.ShapeType.Filled);
        if (hasCursor) {
            UiStyle.drawSlot(
                    shape,
                    cursorSlotX,
                    cursorSlotY,
                    CURSOR_SLOT_SIZE,
                    true,
                    false,
                    false,
                    false,
                    cursor.getAmount() > 1
            );
        }

        if (hover != null) {
            shape.setColor(0f, 0f, 0f, 0.45f);
            shape.rect(tooltipX + 3f, tooltipY - 3f, tooltipWidth, tooltipHeight);

            shape.setColor(UiStyle.PANEL_BORDER);
            shape.rect(tooltipX - 2f, tooltipY - 2f, tooltipWidth + 4f, tooltipHeight + 4f);
            shape.setColor(UiStyle.PANEL_BORDER_LIGHT);
            shape.rect(tooltipX - 1f, tooltipY - 1f, tooltipWidth + 2f, tooltipHeight + 2f);
            shape.setColor(0.065f, 0.072f, 0.082f, 0.98f);
            shape.rect(tooltipX, tooltipY, tooltipWidth, tooltipHeight);
            shape.setColor(UiStyle.PANEL_ACCENT);
            shape.rect(tooltipX, tooltipY, 3f, tooltipHeight);

            if (hasDescription && hasRows) {
                float separatorOffset = descLastOffset
                        + AFTER_DESCRIPTION_GAP * 0.5f;
                shape.setColor(0.24f, 0.26f, 0.29f, 1f);
                shape.rect(
                        tooltipX + 12f,
                        tooltipY + tooltipHeight - separatorOffset,
                        tooltipWidth - 24f,
                        1f
                );
            }

            float valueX = tooltipX + 12f
                    + labelColumnWidth
                    + LABEL_VALUE_GAP;

            for (PropertyRow row : rows) {
                if (!row.isRecipeRow()) continue;

                for (int i = 0; i < row.recipeItems.size(); i++) {
                    int line = i / iconsPerLine;
                    int column = i % iconsPerLine;
                    float slotX = valueX + column * (ICON_SLOT_SIZE + ICON_GAP);
                    float slotTop = row.topOffset
                            + ICON_TOP_PADDING
                            + line * ICON_ROW_HEIGHT;
                    float slotY = tooltipY
                            + tooltipHeight
                            - slotTop
                            - ICON_SLOT_SIZE;

                    UiStyle.drawSlot(
                            shape,
                            slotX,
                            slotY,
                            ICON_SLOT_SIZE,
                            false,
                            false,
                            false,
                            false,
                            false
                    );
                }
            }
        }
        shape.end();

        batch.begin();

        if (hasCursor) {
            float iconSize = CURSOR_SLOT_SIZE - 10f;
            UiStyle.drawItem(
                    batch,
                    cursor.getItem(),
                    cursorSlotX + 5f,
                    cursorSlotY + 5f,
                    iconSize,
                    0.96f
            );
            UiStyle.drawCount(
                    batch,
                    cursor.getAmount(),
                    cursorSlotX,
                    cursorSlotY,
                    CURSOR_SLOT_SIZE,
                    true
            );

            if (cursor.getAmount() > 1) {
                String transfer = "×" + cursor.getTransferAmount();
                UiStyle.drawText(
                        batch,
                        Fonts.small,
                        transfer,
                        cursorSlotX + 2f,
                        cursorSlotY - 5f,
                        UiStyle.ACCENT_TEXT,
                        true
                );
            }
        }

        if (hover != null) {
            float textX = tooltipX + 12f;
            float valueX = textX + labelColumnWidth + LABEL_VALUE_GAP;
            float top = tooltipY + tooltipHeight;
            float titleY = top - TITLE_BASELINE;

            UiStyle.drawText(
                    batch,
                    Fonts.ui,
                    tooltipTitle,
                    textX,
                    titleY,
                    UiStyle.TEXT,
                    true
            );

            if (hasDescription) {
                float lineY = top - (TITLE_BASELINE + SECTION_GAP);

                for (String line : descriptionLines) {
                    UiStyle.drawText(
                            batch,
                            Fonts.small,
                            line,
                            textX,
                            lineY,
                            UiStyle.TEXT_MUTED,
                            true
                    );
                    lineY -= DESC_LINE_HEIGHT;
                }
            }

            if (hasRows) {
                for (PropertyRow row : rows) {
                    if (row.isRecipeRow()) {
                        float labelY = top
                                - row.topOffset
                                - ICON_LABEL_BASELINE;

                        UiStyle.drawText(
                                batch,
                                Fonts.small,
                                row.label,
                                textX,
                                labelY,
                                UiStyle.TEXT_MUTED,
                                true
                        );

                        for (int i = 0; i < row.recipeItems.size(); i++) {
                            ItemStack stack = row.recipeItems.get(i);
                            int line = i / iconsPerLine;
                            int column = i % iconsPerLine;
                            float slotX = valueX
                                    + column * (ICON_SLOT_SIZE + ICON_GAP);
                            float slotTop = row.topOffset
                                    + ICON_TOP_PADDING
                                    + line * ICON_ROW_HEIGHT;
                            float slotY = top - slotTop - ICON_SLOT_SIZE;

                            UiStyle.drawItem(
                                    batch,
                                    stack.item,
                                    slotX + 4f,
                                    slotY + 4f,
                                    ICON_SLOT_SIZE - 8f,
                                    1f
                            );
                            UiStyle.drawCount(
                                    batch,
                                    stack.amount,
                                    slotX,
                                    slotY,
                                    ICON_SLOT_SIZE,
                                    false
                            );
                        }
                        continue;
                    }

                    float lineY = top
                            - row.topOffset
                            - TEXT_BASELINE_IN_ROW;

                    for (int i = 0; i < row.valueLines.size(); i++) {
                        if (i == 0) {
                            UiStyle.drawText(
                                    batch,
                                    Fonts.small,
                                    row.label,
                                    textX,
                                    lineY,
                                    UiStyle.TEXT_MUTED,
                                    true
                            );
                        }

                        UiStyle.drawText(
                                batch,
                                Fonts.small,
                                row.valueLines.get(i),
                                valueX,
                                lineY,
                                UiStyle.TEXT,
                                true
                        );

                        lineY -= ROW_LINE_HEIGHT;
                    }
                }
            }
        }

        batch.end();
    }

    private void collectProperties(Item item) {
        rows.clear();
        if (item == null) return;

        Category category = item.category == null
                ? Category.OTHER
                : item.category;

        rows.add(new PropertyRow("Категория", category.localizedName));

        if (item.fuelEnergy > 0) {
            rows.add(new PropertyRow("Топливо", item.fuelEnergy + " ед."));
        }
        if (item.flammability > 0f) {
            rows.add(new PropertyRow("Горючесть", percent(item.flammability)));
        }
        if (item.explosiveness > 0f) {
            rows.add(new PropertyRow("Взрывчатость", percent(item.explosiveness)));
        }
        if (item.radioactivity > 0f) {
            rows.add(new PropertyRow(
                    "Радиоактивность",
                    percent(item.radioactivity)
            ));
        }

        Block block = item.placeableBlock;
        if (block != null && block != Blocks.nothing && block.size > 1) {
            rows.add(new PropertyRow(
                    "Размер",
                    block.size + "×" + block.size
            ));
        }

        if (item.inventoryCraftable
                && item.craftTime > 0f
                && item.requirements.getItems().size > 0) {
            List<ItemStack> recipeItems = new ArrayList<>();
            for (ItemStack stack : item.requirements.getItems()) {
                recipeItems.add(stack);
            }
            rows.add(new PropertyRow("Рецепт", recipeItems));
            rows.add(new PropertyRow(
                    "Крафт",
                    String.format(
                            Locale.ROOT,
                            "%.1f с, выход ×%d",
                            item.craftTime,
                            item.craftAmount
                    )
            ));
        }
    }

    private static String percent(float value) {
        return Math.round(value * 100f) + "%";
    }

    public static String displayName(Item item) {
        if (item == null) return "";

        if (item.localizedName != null && !item.localizedName.isBlank()) {
            return item.localizedName;
        }

        return item.name;
    }

    public void dispose() {
        batch.dispose();
        shape.dispose();
    }
}
