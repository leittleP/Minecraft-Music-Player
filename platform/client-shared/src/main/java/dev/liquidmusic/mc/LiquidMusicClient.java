package dev.liquidmusic.mc;

import dev.liquidmusic.core.LM;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Fabric 客户端入口（1.20.x ~ 1.21.11）。 */
public final class LiquidMusicClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LM.init(FabricLoader.getInstance().getConfigDir(), GuiBridge::openResource);
        LM.ctl.library.setBuiltinSupplier(GuiBridge::builtinTracks);
        GuiBridge.chatSink = msg -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.literal("[音乐] " + msg), false);
            }
        };
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> MusicCommands.register(dispatcher));
        HudHook.register();
    }
}
