package com.fastmod.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Changes appearance only. Bounds, focus, callbacks and narration belong to the widget. */
public interface FastButtonSkin {
    interface Target {
        void fastmod$attach(FastButtonSkin owner, int slot);
    }

    void drawButton(GuiGraphicsExtractor context, int slot);
}
