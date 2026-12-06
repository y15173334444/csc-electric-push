package io.github.y15173334444.csc_electric_push.client;

import io.github.y15173334444.csc_electric_push.ElectricPush;
import io.github.y15173334444.csc_electric_push.block.ElectricPushBlockEntity;
import io.github.y15173334444.csc_electric_push.network.SetMaxThrustPacket;
import io.github.y15173334444.create_schematic_compute.api.client.BlockSettingsContext;
import io.github.y15173334444.create_schematic_compute.api.client.BlockSettingsPanel;
import io.github.y15173334444.create_schematic_compute.api.client.BlockSettingsPanels;
import io.github.y15173334444.create_schematic_compute.api.client.BlockSettingsUi;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 客户端接线：把「电推 · 最大推力」设置页登记进 CSC 侧栏的「方块」板块（客户端专用；
 * 专用服务器不加载本类）。
 * <p>Client wiring: registers the "Electric Push · Max Thrust" settings page into CSC's
 * sidebar Block section (client-only; a dedicated server never loads this class).</p>
 */
@EventBusSubscriber(modid = ElectricPush.MOD_ID, value = Dist.CLIENT)
public final class ElectricPushClient {

    private static final String TITLE_KEY = "gui.csc_electric_push.max_thrust";

    private ElectricPushClient() {}

    /** 客户端初始化期登记设置页（CSC API 要求客户端 setup 期注册）。
     *  Registers the settings page at client setup (the CSC API requires client-setup
     *  registration).
     *  @param event 客户端 setup 事件 / the client setup event */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> BlockSettingsPanels.register(
            ElectricPush.ELECTRIC_PUSH.getId().toString(), new MaxThrustPanel()));
    }

    /** 「最大推力」面板：滑块写本端 BE（乐观）+ 发服务端权威包。
     *  The max-thrust panel: the slider writes the local BE (optimistic) and sends the
     *  server-authoritative packet. */
    private static final class MaxThrustPanel implements BlockSettingsPanel {

        @Override public String title() {
            return Component.translatable(TITLE_KEY).getString();
        }

        @Override public void build(BlockSettingsContext context, BlockSettingsUi ui) {
            if (!(context.blockEntity() instanceof ElectricPushBlockEntity be)) {
                // 客户端 BE 缺席（区块未同步）：只显示不可用提示，不伪造数值。
                // The client BE is absent (chunk not synced): show an unavailable label
                // instead of inventing a value.
                ui.button(Component.translatable(TITLE_KEY).getString() + " — n/a", () -> { });
                return;
            }
            ui.slider(Component.translatable(TITLE_KEY).getString(),
                0f, (float) ElectricPushBlockEntity.MAX_THRUST, 1f, be.getMaxThrust(),
                value -> {
                    be.setMaxThrust((float) value);
                    PacketDistributor.sendToServer(
                        new SetMaxThrustPacket(be.getBlockPos(), (float) value));
                });
        }
    }
}
