package com.example.bulktrade;

import com.example.bulktrade.mixin.MerchantScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screen.ingame.MerchantScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.SelectMerchantTradeC2SPacket;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.village.TradeOffer;

public class BulkTradeClient implements ClientModInitializer {
    // Har tickda nechta savdo (1-4). Server chiqarib yuborsa, 1 qiling.
    private static final int TRADES_PER_TICK = 2;

    private static int lastIndex = -1;
    private static int active = -1;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientPlayerEntity p = client.player;

            // Oyna yopilsa (ESC yoki boshqa sabab) hammasi to'xtaydi
            if (p == null || client.interactionManager == null
                    || !(client.currentScreen instanceof MerchantScreen screen)) {
                active = -1;
                lastIndex = -1;
                return;
            }

            int selected = ((MerchantScreenAccessor) screen).getSelectedIndex();
            if (selected != lastIndex) {
                lastIndex = selected;
                active = selected;
            }
            if (active < 0) return;

            MerchantScreenHandler handler = screen.getScreenHandler();
            if (active >= handler.getRecipes().size()) { active = -1; return; }

            for (int i = 0; i < TRADES_PER_TICK; i++) {
                TradeOffer offer = handler.getRecipes().get(active);
                if (offer.isDisabled() || p.getInventory().getEmptySlot() < 0) {
                    active = -1;
                    return;
                }

                Slot output = handler.getSlot(2);
                if (!output.hasStack()) {
                    // kirish slotlari bo'sh: resurslarni qayta joylash
                    handler.setRecipeIndex(active);
                    handler.switchTo(active);
                    client.getNetworkHandler().sendPacket(new SelectMerchantTradeC2SPacket(active));
                    return; // keyingi tickda natija paydo bo'ladi
                }

                client.interactionManager.clickSlot(
                        handler.syncId, 2, 0, SlotActionType.QUICK_MOVE, p);
            }
        });
    }
}
