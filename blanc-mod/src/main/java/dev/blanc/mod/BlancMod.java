package dev.blanc.mod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

public class BlancMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Replace the vanilla title screen with the Blanc one while Blanc UI is enabled.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (BlancConfig.blancUi() && mc.screen != null && mc.screen.getClass() == TitleScreen.class) {
                mc.setScreen(new BlancTitleScreen());
            }
        });

        // On the vanilla title screen, add a small button to switch back to Blanc UI.
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen.getClass() == TitleScreen.class) {
                Screens.getButtons(screen).add(
                        Button.builder(Component.literal("Blanc UI"), b -> {
                            BlancConfig.setBlancUi(true);
                            mc.setScreen(new BlancTitleScreen());
                        }).bounds(w - 74, 6, 68, 20).build());
            }
        });
    }
}
