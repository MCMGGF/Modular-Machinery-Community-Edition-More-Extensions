package com.fushu.mmceguiext.client.gui;

import com.fushu.mmceguiext.client.config.GlobalGuiStyleManager;
import com.fushu.mmceguiext.common.config.TextureLayerDef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedSet;

/** Shared style file for the three classic AE screens. Layout still belongs to the bus definition. */
final class AEBusGuiStyle {
    private final GlobalGuiStyleManager.StyleFile style;
    private final List<TextureLayerDef> layers;
    private final SortedSet<Integer> priorities;
    private final ResourceLocation background;
    private final int offsetX;
    private final int offsetY;
    private final float spacing;

    AEBusGuiStyle(@Nullable String file, List<TextureLayerDef> inlineLayers, ResourceLocation fallback) {
        style = GlobalGuiStyleManager.load(file);
        layers = new ArrayList<>(inlineLayers);
        layers.addAll(style.layers);
        priorities = GlobalTextureLayerConfig.collectPriorities(layers, true, 0);
        for (GlobalGuiStyleManager.TextDef text : style.texts) {
            if (text.priority != null) {
                priorities.add(text.priority);
            }
        }
        GlobalGuiStyleManager.Background bg = style.background;
        background = bg == null ? fallback : GuiRenderUtils.parseTexture(bg.texture, fallback);
        offsetX = bg == null || bg.offsetX == null ? 0 : bg.offsetX;
        offsetY = bg == null || bg.offsetY == null ? 0 : bg.offsetY;
        spacing = GuiRenderUtils.sanitizeCharSpacing(style.defaultCharSpacing);
    }

    void bindBackground() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(background);
    }

    void drawBackground(int left, int top, int width, int height, int textureWidth, int textureHeight) {
        GlStateManager.color(1, 1, 1, 1);
        bindBackground();
        GlobalGuiStyleManager.Background bg = style.background;
        int tw = bg != null && bg.textureWidth != null ? bg.textureWidth : textureWidth;
        int th = bg != null && bg.textureHeight != null ? bg.textureHeight : textureHeight;
        if (bg != null && Boolean.TRUE.equals(bg.useNineSlice)) {
            GuiRenderUtils.drawNineSlice(left - offsetX, top - offsetY, width, height, tw, th, bg.corner == null ? 4 : bg.corner);
        } else {
            Gui.drawModalRectWithCustomSizedTexture(left - offsetX, top - offsetY, 0, 0, width, height, tw, th);
        }
        GlobalTextureLayerConfig.drawLayers(layers, false, left, top, offsetX, offsetY);
        for (Integer priority : priorities.headSet(0)) {
            GlobalTextureLayerConfig.drawLayers(layers, true, left, top, offsetX, offsetY, priority);
        }
    }

    void drawLabel(FontRenderer font, String label, int x, int y) {
        GuiRenderUtils.drawTextWithStyle(font, label, x, y, style.textStyle, 0x404040, false, spacing);
    }

    void drawForeground(FontRenderer font, String title, int x, int y) {
        for (Integer priority : priorities) {
            if (priority == 0) {
                drawLabel(font, title, x, y);
            }
            for (GlobalGuiStyleManager.TextDef text : style.texts) {
                if (priority.intValue() == (text.priority == null ? 0 : text.priority)) {
                    GuiRenderUtils.drawTextWithStyle(font, text.value, text.x, text.y, text.textStyle,
                        0x404040, false, spacing);
                }
            }
            if (priority >= 0) {
                // AE has already translated the foreground matrix to the top left of the GUI.
                GlobalTextureLayerConfig.drawLayers(layers, true, 0, 0, offsetX, offsetY, priority);
            }
        }
    }
}
