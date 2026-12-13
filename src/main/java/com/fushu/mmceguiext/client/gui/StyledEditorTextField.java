package com.fushu.mmceguiext.client.gui;

import com.fushu.mmceguiext.client.config.TextAppearanceStyle;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.math.MathHelper;

/** Single-line editor. Use the same glyph positions for drawing, selection and clicks. */
final class StyledEditorTextField extends GuiTextField {
    private final FontRenderer font;
    private final TextAppearanceStyle style;
    private final float scale;
    private final float spacing;
    private int first;
    private int ticks;

    StyledEditorTextField(FontRenderer font, int x, int y, int width, int height,
                          TextAppearanceStyle style, float defaultSpacing) {
        super(0, font, x, y, width, height);
        this.font = font;
        this.style = TextAppearanceStyle.copyOf(style);
        this.style.wrap = false;
        this.scale = GuiRenderUtils.getEffectiveScale(style, 1);
        this.spacing = GuiRenderUtils.getEffectiveCharSpacing(style, defaultSpacing);
    }

    @Override
    public void updateCursorCounter() {
        super.updateCursorCounter();
        ticks++;
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        if (!super.mouseClicked(mouseX, mouseY, button)) {
            return false;
        }
        first = Math.min(first, getText().length());
        int end = visibleEnd();
        int left = leftEdge(end);
        int index = first;
        while (index < end && mouseX - left >= (width(first, index) + width(first, index + 1)) / 2.0F) {
            index++;
        }
        setCursorPosition(index);
        ticks = 0;
        return true;
    }

    private int width(int from, int to) {
        return Math.round(GuiRenderUtils.getStringWidth(font, getText().substring(from, to), spacing) * scale);
    }

    private int visibleEnd() {
        int end = first;
        while (end < getText().length() && width(first, end + 1) <= getWidth()) {
            end++;
        }
        return end;
    }

    private int leftEdge(int end) {
        int padding = getEnableBackgroundDrawing() ? 4 : 0;
        int free = Math.max(0, getWidth() - width(first, end));
        int offset = "right".equals(style.align) ? free : "center".equals(style.align) ? free / 2 : 0;
        return x + padding + offset;
    }

    @Override
    public void drawTextBox() {
        if (!getVisible()) {
            return;
        }
        if (getEnableBackgroundDrawing()) {
            drawRect(x - 1, y - 1, x + width + 1, y + height + 1, 0xFFA0A0A0);
            drawRect(x, y, x + width, y + height, 0xFF000000);
        }
        int focus = getSelectionEnd();
        first = Math.min(first, focus);
        while (first < focus && width(first, focus) > getWidth()) {
            first++;
        }
        while (first > 0 && width(first - 1, getText().length()) <= getWidth()) {
            first--;
        }
        int end = visibleEnd();
        int left = leftEdge(end);
        int textHeight = Math.round((font.FONT_HEIGHT - 1) * scale);
        int top = y + (height - textHeight) / 2;
        int cursor = left + width(first, MathHelper.clamp(getCursorPosition(), first, end));
        int selection = left + width(first, focus);
        if (selection != cursor) {
            drawRect(Math.min(cursor, selection), top - 1, Math.max(cursor, selection), top + textHeight + 1, 0xAA3366CC);
        }
        String visible = getText().substring(first, end);
        int anchor = left - GuiRenderUtils.resolveAlignedTextX(0, width(first, end), style.align);
        GuiRenderUtils.drawTextWithStyle(font, visible, anchor, top, style, 0xE0E0E0, true, spacing);
        if (isFocused() && ticks / 6 % 2 == 0) {
            drawRect(selection, top - 1, selection + 1, top + textHeight + 1, 0xFFD0D0D0);
        }
    }
}
