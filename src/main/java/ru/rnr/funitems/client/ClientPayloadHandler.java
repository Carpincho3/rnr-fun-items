package ru.rnr.funitems.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import ru.rnr.funitems.network.HeadSignPayloads;
import ru.rnr.funitems.client.screen.HeadSignScreen;
import net.minecraft.client.Minecraft;

@OnlyIn(Dist.CLIENT)
public final class ClientPayloadHandler {
    private ClientPayloadHandler() {
    }

    public static void openHeadSign(HeadSignPayloads.Open payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.isAlive()) {
            minecraft.setScreen(new HeadSignScreen(payload.token(), payload.text()));
        }
    }
}
