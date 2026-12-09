package dev.blanc.mod;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;

/** OneClient-style title screen: live panorama world, your skinned player standing in it, top nav, Play card. */
public class BlancTitleScreen extends Screen {
    private static final int PANEL = 0xE6131A2C;
    private static final int STROKE = 0x33FFFFFF;
    private static final int ACCENT = 0xFF3347FF;
    private static final int ACCENT_HOVER = 0xFF2536D6;
    private static final int TEXT = 0xFFE6E9FF;
    private static final int MUTED = 0xFF8E96B8;
    private static final int DARK = 0xFF1A2238;

    private final PanoramaRenderer panorama = new PanoramaRenderer(TitleScreen.CUBE_MAP);
    private boolean multiplayer = false;
    private PlayerModel<?> wide;
    private PlayerModel<?> slim;
    private float mouseX;

    public BlancTitleScreen() {
        super(Component.literal("Blanc Client"));
    }

    /** Flat button with accent colours. */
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
            if ((c >>> 24) > 0x40) {
                g.fill(getX(), getY(), getX() + getWidth(), getY() + 1, STROKE);
                g.fill(getX(), getY() + getHeight() - 1, getX() + getWidth(), getY() + getHeight(), STROKE);
            }
            var font = net.minecraft.client.Minecraft.getInstance().font;
            g.drawCenteredString(font, getMessage(), getX() + getWidth() / 2,
                    getY() + (getHeight() - 8) / 2, 0xFFFFFFFF);
        }
    }

    @Override
    protected void init() {
        // Centre nav: Play (selected, drawn as text) + working shortcuts
        int navX = width / 2 - 100;
        addRenderableWidget(new BlancButton(navX + 52, 10, 56, 20, Component.literal("Skins"), 0x00000000, 0x551F2A55,
                b -> minecraft.setScreen(new SkinCustomizationScreen(this, minecraft.options))));
        addRenderableWidget(new BlancButton(navX + 112, 10, 62, 20, Component.literal("Servers"), 0x00000000, 0x551F2A55,
                b -> minecraft.setScreen(new JoinMultiplayerScreen(this))));
        addRenderableWidget(new BlancButton(navX + 178, 10, 62, 20, Component.literal("Options"), 0x00000000, 0x551F2A55,
                b -> minecraft.setScreen(new OptionsScreen(this, minecraft.options))));

        // Top-right: Java UI switch + window buttons
        addRenderableWidget(new BlancButton(width - 12 - 20, 10, 20, 20, Component.literal("X"), 0x99131A2C, 0xCC3A1020,
                b -> minecraft.stop()));
        addRenderableWidget(new BlancButton(width - 12 - 44, 10, 20, 20, Component.literal("[]"), 0x99131A2C, 0xCC1F2A55,
                b -> minecraft.getWindow().toggleFullScreen()));
        addRenderableWidget(new BlancButton(width - 12 - 44 - 8 - 70, 10, 70, 20, Component.literal("Java UI"), 0x99131A2C, 0xCC1F2A55,
                b -> {
                    BlancConfig.setBlancUi(false);
                    minecraft.setScreen(new TitleScreen());
                }));

        // Play card (bottom-right)
        int cw = 230, ch = 156;
        int cx = width - cw - 16, cy = height - ch - 16;
        int half = (cw - 24) / 2;
        addRenderableWidget(new BlancButton(cx + 12, cy + 12, half, 20, Component.literal("Singleplayer"),
                multiplayer ? DARK : ACCENT, ACCENT_HOVER, b -> { multiplayer = false; rebuildWidgets(); }));
        addRenderableWidget(new BlancButton(cx + 12 + half, cy + 12, half, 20, Component.literal("Multiplayer"),
                multiplayer ? ACCENT : DARK, ACCENT_HOVER, b -> { multiplayer = true; rebuildWidgets(); }));
        addRenderableWidget(new BlancButton(cx + 12, cy + ch - 68, cw - 24, 32, Component.literal("Play"), ACCENT, ACCENT_HOVER,
                b -> minecraft.setScreen(multiplayer ? new JoinMultiplayerScreen(this) : new SelectWorldScreen(this))));
        addRenderableWidget(new BlancButton(cx + 12, cy + ch - 30, cw - 24, 20,
                Component.literal(multiplayer ? "Add / edit servers" : "Create new world"), DARK, 0xFF26315A,
                b -> {
                    if (multiplayer) minecraft.setScreen(new JoinMultiplayerScreen(this));
                    else CreateWorldScreen.openFresh(minecraft, this);
                }));

        if (wide == null) {
            wide = new PlayerModel<>(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            slim = new PlayerModel<>(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
    }

    /** We draw our own background (no vanilla blur), so text stays sharp. */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float dt) {
        panorama.render(g, width, height, 1.0f, dt);
        g.fillGradient(0, 0, width, height, 0x66101A3A, 0xCC0B1020);
        g.fill(0, 0, width, 40, 0x88000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        mouseX = mx;
        renderBackground(g, mx, my, dt);

        // Logo
        var pose = g.pose();
        pose.pushPose();
        pose.scale(1.6f, 1.6f, 1f);
        g.drawString(font, "BLANC CLIENT", (int) (16 / 1.6f), (int) (13 / 1.6f), TEXT, true);
        pose.popPose();

        // Selected nav item: Play
        int navX = width / 2 - 100;
        g.drawString(font, "Play", navX + 14, 16, 0xFFFFFFFF, true);
        g.fill(navX + 10, 28, navX + 40, 30, ACCENT);

        // Top-right account (name + face)
        PlayerSkin skin = currentSkin();
        String name = minecraft.getUser().getName();
        int nameX = width - 12 - 44 - 8 - 70 - 8 - 26 - font.width(name) - 6;
        g.drawString(font, name, nameX, 16, 0xFFFFFFFF, true);
        PlayerFaceRenderer.draw(g, skin.texture(), nameX + font.width(name) + 6, 7, 26);

        // Player standing in the world (left of the card, centre-ish)
        drawPlayer(g, skin, width * 0.42f, height - 60f, Math.min(height * 0.30f, 150f));

        // Nameplate
        int pxc = (int) (width * 0.42f);
        int ny = (int) (height - 60f - Math.min(height * 0.30f, 150f) * 2.15f);
        String tag = name + "  You";
        int tw = font.width(tag) + 16;
        g.fill(pxc - tw / 2, ny, pxc + tw / 2, ny + 16, 0xCC131A2C);
        g.fill(pxc - tw / 2, ny, pxc + tw / 2, ny + 1, 0xFFCC3344);
        g.fill(pxc - tw / 2, ny + 15, pxc + tw / 2, ny + 16, 0xFFCC3344);
        g.drawCenteredString(font, tag, pxc, ny + 4, 0xFFFFFFFF);

        // Play card
        int cw = 230, ch = 156;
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
        g.drawString(font, sub, cx + 14, cy + 64, MUTED, false);

        // Player badge (bottom-left)
        g.fill(16, height - 56, 160, height - 22, PANEL);
        PlayerFaceRenderer.draw(g, skin.texture(), 22, height - 52, 26);
        g.drawString(font, name, 56, height - 50, 0xFFFFFFFF, true);
        g.drawString(font, "You", 56, height - 38, MUTED, false);

        // Footer
        g.drawString(font, "BLANC CLIENT  " + net.minecraft.SharedConstants.getCurrentVersion().getName(),
                16, height - 14, MUTED, false);
        String c = "Copyright Mojang AB. Do not distribute!";
        g.drawString(font, c, width / 2 - font.width(c) / 2, height - 14, MUTED, false);

        super.render(g, mx, my, dt);
    }

    private PlayerSkin currentSkin() {
        return minecraft.getSkinManager().getInsecureSkin(
                new com.mojang.authlib.GameProfile(minecraft.getUser().getProfileId(), minecraft.getUser().getName()));
    }

    /** Draws the player model (your real skin) standing with feet at (cx, groundY). */
    private void drawPlayer(GuiGraphics g, PlayerSkin skin, float cx, float groundY, float scale) {
        try {
            PlayerModel<?> model = skin.model() == PlayerSkin.Model.SLIM ? slim : wide;
            float s = scale * 1.0f;
            float originY = groundY - 1.5f * s; // feet are 24px (1.5 units) below the model origin
            float yaw = Math.max(-30f, Math.min(30f, (mouseX - cx) * 0.12f));

            Lighting.setupForEntityInInventory();
            var pose = g.pose();
            pose.pushPose();
            pose.translate(cx, originY, 150f);
            pose.scale(s, s, -s);
            pose.mulPose(Axis.YP.rotationDegrees(-15f + yaw));
            MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
            buffers.endBatch();
            pose.popPose();
            Lighting.setupFor3DItems();
        } catch (Throwable ignored) {
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
