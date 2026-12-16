package ru.shieldbreaker;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.text.Text;

public class ShieldBreakerMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ShieldBreakerConfig.init();

        ClientTickEvents.END_CLIENT_TICK.register(ShieldBreakerManager::onTick);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("shieldbreaker")
                    .then(ClientCommandManager.literal("toggle").executes(ctx -> {
                        ShieldBreakerConfig cfg = ShieldBreakerConfig.get();
                        cfg.enabled = !cfg.enabled;
                        ctx.getSource().sendFeedback(Text.literal(
                                "§a[ShieldBreaker] " + (cfg.enabled ? "ВКЛ" : "ВЫКЛ")));
                        return 1;
                    })));
        });
    }
}
