package dev.blanc.mod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

/** OneClient-style title screen: dark navy, top nav, Singleplayer/Multiplayer card with a big Play button. */
public class BlancTitleScreen extends Screen {
    private static final int BG_TOP = 0xFF1B2A5E;
    private static final int BG_BOTTOM = 0xFF0B1020;
    private static final int PANEL = 0xE6131A2C;
    private static final int STROKE = 0x33FFFFFF;
    private static final int ACCENT = 0xFF3347FF;
    private static final int TEXT = 0xFFE6E9FF;
    private static final int MUTED = 0xFF8E96B8;

    private boolean multiplayer = false;

    public BlancTitleScreen() {
        super(Component.literal("Blanc Client"));
    }

    /** Flat rounded-look button (square with accent fill). */
    private static class BlancButton extends Button {
        private final int fill;
        private final int hoverFill;

        BlancButton(int x, int y, int w, int h, Component msg, int fill, int hoverFill, OnPress onPress) {
            super(x, y, w, h, msg, onPress, DEFAULT_NARRATION);
            this.fill = fill;
            this.hoverFill = hoverFill;
        }

        @Override
        public void renderWidget(GuiGraphics g, int mx, int my, float dt) {
            int c = isHoveredOrFocused() ? hoverFill : fill;
            g.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), c);
            g.fill(getX(), getY(), getX() + getWidth(), getY() + 1, STROKE);
            g.fill(getX(), getY() + getHeight() - 1, getX() + getWidth(), getY() + getHeight(), STROKE);
            var font = net.minecraft.client.Minecraft.getInstance().font;
            g.drawCenteredString(font, getMessage(), getX() + getWidth() / 2,
                    getY() + (getHeight() - 8) / 2, 0xFFFFFFFF);
        }
    }

    @Override
    protected void init() {
        // Center nav: Skins, Servers (working shortcuts)
        addRenderableWidget(new BlancButton(width / 2 + 40, 10, 60, 20, Component.literal("Skins"), 0x00000000, 0x551F2A55,
                b -> minecraft.setScreen(new SkinCustomizationScreen(this, minecraft.options))));
        addRenderableWidget(new BlancButton(width / 2 + 104, 10, 64, 20, Component.literal("Servers"), 0x00000000, 0x551F2A55,
                b -> minecraft.setScreen(new JoinMultiplayerScreen(this))));
        // Top-right: Options, Java UI, Quit
        int rx = width - 12 - 110;
        addRenderableWidget(new BlancButton(width - 12 - 20, 10, 20, 20, Component.literal("X"), 0x99131A2C, 0xCC3A1020,
                b -> minecraft.stop()));
        addRenderableWidget(new BlancButton(width - 12 - 20 - 24, 10, 20, 20, Component.literal("[]"), 0x99131A2C, 0xCC1F2A55,
                b -> minecraft.getWindow().toggleFullScreen()));
        addRenderableWidget(new BlancButton(rx - 54, 10, 54, 20, Component.literal("Quit"), 0x99131A2C, 0xCC3A1020,
                b -> minecraft.stop()));
        addRenderableWidget(new BlancButton(rx - 54 - 6 - 90, 10, 90, 20, Component.literal("Java UI"), 0x99131A2C, 0xCC1F2A55,
                b -> {
                    BlancConfig.setBlancUi(false);
                    minecraft.setScreen(new TitleScreen());
                }));
        addRenderableWidget(new BlancButton(rx - 54 - 6 - 90 - 6 - 64, 10, 64, 20, Component.literal("Options"), 0x99131A2C, 0xCC1F2A55,
                b -> minecraft.setScreen(new OptionsScreen(this, minecraft.options))));

        // Play card (bottom-right)
        int cw = 220, ch = 150;
        int cx = width - cw - 16, cy = height - ch - 16;
        int half = (cw - 24) / 2;
        addRenderableWidget(new BlancButton(cx + 12, cy + 12, half, 20, Component.literal("Singleplayer"),
                multiplayer ? 0xFF1A2238 : ACCENT, 0xFF2536D6, b -> { multiplayer = false; rebuildWidgets(); }));
        addRenderableWidget(new BlancButton(cx + 12 + half, cy + 12, half, 20, Component.literal("Multiplayer"),
                multiplayer ? ACCENT : 0xFF1A2238, 0xFF2536D6, b -> { multiplayer = true; rebuildWidgets(); }));
        addRenderableWidget(new BlancButton(cx + 12, cy + ch - 62, cw - 24, 30, Component.literal("Play"), ACCENT, 0xFF2536D6,
                b -> minecraft.setScreen(multiplayer ? new JoinMultiplayerScreen(this) : new SelectWorldScreen(this))));
        addRenderableWidget(new BlancButton(cx + 12, cy + ch - 28, cw - 24, 18, Component.literal(multiplayer ? "Add / edit servers" : "Create new world"),
                0xFF1A2238, 0xFF26315A,
                b -> {
                    if (multiplayer) minecraft.setScreen(new JoinMultiplayerScreen(this));
                    else CreateWorldScreen.openFresh(minecraft, this);
                }));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        g.fillGradient(0, 0, width, height, BG_TOP, BG_BOTTOM);

        // Top bar
        g.fill(0, 0, width, 40, 0x66000000);
        var pose = g.pose();
        pose.pushPose();
        pose.scale(1.6f, 1.6f, 1f);
        g.drawString(font, "BLANC CLIENT", (int) (16 / 1.6f), (int) (13 / 1.6f), TEXT, true);
        pose.popPose();
        g.drawCenteredString(font, "Play", width / 2, 16, 0xFFFFFFFF);
        g.fill(width / 2 - 12, 28, width / 2 + 12, 30, ACCENT);

        // Bottom-left player badge
        try {
            var skin = minecraft.getSkinManager().getInsecureSkin(new com.mojang.authlib.GameProfile(minecraft.getUser().getProfileId(), minecraft.getUser().getName()));
            g.fill(16, height - 56, 150, height - 22, PANEL);
            PlayerFaceRenderer.draw(g, skin.texture(), 22, height - 52, 26);
            g.drawString(font, minecraft.getUser().getName(), 56, height - 50, 0xFFFFFFFF, true);
            g.drawString(font, "You", 56, height - 38, MUTED, false);
        } catch (Throwable ignored) {
        }

        // Play card
        int cw = 220, ch = 150;
        int cx = width - cw - 16, cy = height - ch - 16;
        g.fill(cx, cy, cx + cw, cy + ch, PANEL);
        g.fill(cx, cy, cx + cw, cy + 1, STROKE);
        g.fill(cx, cy + ch - 1, cx + cw, cy + ch, STROKE);
        g.fill(cx, cy, cx + 1, cy + ch, STROKE);
        g.fill(cx + cw - 1, cy, cx + cw, cy + ch, STROKE);

        String title = multiplayer ? "Join a server" : "Your worlds";
        String sub = multiplayer ? "Pick a server and jump in" : "Continue or create a world";
        pose.pushPose();
        pose.scale(1.3f, 1.3f, 1f);
        g.drawString(font, title, (int) ((cx + 14) / 1.3f), (int) ((cy + 44) / 1.3f), 0xFFFFFFFF, true);
        pose.popPose();
        g.drawString(font, sub, cx + 14, cy + 62, MUTED, false);

        // Footer
        g.drawString(font, "BLANC CLIENT  " + net.minecraft.SharedConstants.getCurrentVersion().getName(),
                16, height - 14, MUTED, false);
        g.drawString(font, "Copyright Mojang AB. Do not distribute!", width - 16 - font.width("Copyright Mojang AB. Do not distribute!"),
                height - 14, MUTED, false);

        super.render(g, mx, my, dt);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
