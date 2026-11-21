package dev.liquidmusic.mc;

import dev.liquidmusic.core.LM;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Fabric 客户端入口（26.x）。HUD 叠加层在该版本族暂不可用。 */
public final class LiquidMusicClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LM.init(FabricLoader.getInstance().getConfigDir(), GuiBridge::openResource);
        LM.ctl.library.setBuiltinSupplier(GuiBridge::builtinTracks);
        GuiBridge.chatSink = msg -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.sendSystemMessage(Component.literal("[音乐] " + msg));
            }
        };
        GuiBridge.hudSupported = false;
        GlassSupport.override(true);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> MusicCommands.register(dispatcher));
    }
}
