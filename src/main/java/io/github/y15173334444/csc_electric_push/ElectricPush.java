package io.github.y15173334444.csc_electric_push;

import io.github.y15173334444.csc_electric_push.block.ElectricPushBlock;
import io.github.y15173334444.csc_electric_push.block.ElectricPushBlockEntity;
import io.github.y15173334444.csc_electric_push.node.ElectricPushNodes;
import io.github.y15173334444.create_schematic_compute.api.ApiVersion;
import io.github.y15173334444.create_schematic_compute.api.CustomNodes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * CSC: Electric Push——Create: Schematic Compute 的第一个附属模组。一个方块：
 * 「电推」（{@link ElectricPushBlock}），Sable 子级推进器原型，推进比例由 CSC
 * 节点图控制（自定义节点 {@code csc_electric_push:push_ratio} 提供方直连写入）。
 * <p>CSC: Electric Push - the first addon mod for Create: Schematic Compute. One block:
 * the electric push ({@link ElectricPushBlock}), a Sable sub-level thruster prototype
 * whose push ratio is driven by a CSC node graph (the custom node
 * {@code csc_electric_push:push_ratio} writes it provider-direct).</p>
 */
@Mod(ElectricPush.MOD_ID)
public final class ElectricPush {

    public static final String MOD_ID = "csc_electric_push";

    public static final DeferredRegister.Blocks BLOCKS =
        DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS =
        DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredBlock<ElectricPushBlock> ELECTRIC_PUSH =
        BLOCKS.registerBlock("electric_push", ElectricPushBlock::new);

    public static final DeferredItem<BlockItem> ELECTRIC_PUSH_ITEM =
        ITEMS.registerSimpleBlockItem("electric_push", ELECTRIC_PUSH);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectricPushBlockEntity>> ELECTRIC_PUSH_BE =
        BLOCK_ENTITIES.register("electric_push", () -> BlockEntityType.Builder
            .of(ElectricPushBlockEntity::new, ELECTRIC_PUSH.get()).build(null));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
        TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + MOD_ID))
            .icon(() -> new ItemStack(ELECTRIC_PUSH_ITEM.get()))
            .displayItems((params, output) -> output.accept(ELECTRIC_PUSH_ITEM.get()))
            .build());

    public ElectricPush(IEventBus modEventBus) {
        // API 版本门：兼容性按 API 自己的版本号判别（ApiVersion 单源，与模组版本解耦）。
        // 宿主套件面在公开发布前同属 0.1.0 experimental（主仓 2026-12-06 口径：发布前
        // 不累计升版）；本门随之下调到 0.1.0。
        // The API version gate: compatibility is indexed by the API's own version
        // (ApiVersion is the single source, decoupled from the mod version). The host-suite
        // surface shares 0.1.0 experimental before the first public release (the main repo's
        // 2026-12-06 rule: no pre-release bumps), so this gate moves down to 0.1.0.
        if (!ApiVersion.CURRENT.isAtLeast(0, 1, 0)) {
            throw new IllegalStateException(
                "CSC API 0.1.0 or newer is required, found " + ApiVersion.CURRENT);
        }

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        TABS.register(modEventBus);
        modEventBus.addListener(ElectricPush::registerPayloads);

        // ① 注册自定义节点「推进比例」：schema + 求值行为一次注册。
        // ① Register the custom node "push ratio": schema + behavior in one call.
        CustomNodes.register(ElectricPushNodes.pushRatioSchema(), ElectricPushNodes.pushRatioBehavior());

        // ② 名单制登记：注册 ≠ 准入 —— id 显式登记进蓝图机的准入名单（CSC 白名单键，
        // 归属两路放行的第①路；自持图名单在 BE 构造期随 bind 走自声明键，见
        // ElectricPushBlockEntity）。
        // ② Roster enrolment: registering ≠ admitting - enrol the id into the blueprint
        // host's roster explicitly (a CSC allowlist key, path 1 of the two-path
        // ownership; the self-graph roster rides the self-declared key at BE
        // construction with bind - see ElectricPushBlockEntity).
        CustomNodes.admitToHost(ElectricPushNodes.NODE_ID, CustomNodes.HOST_BLUEPRINT);
    }

    /** 网络注册：侧栏设置页的最大推力写包（C→S）。/ Payload registration: the sidebar
     *  settings page's max-thrust write (C→S).
     *  @param event 注册事件 / the registration event */
    private static void registerPayloads(
            net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        event.registrar(MOD_ID).playToServer(
            io.github.y15173334444.csc_electric_push.network.SetMaxThrustPacket.TYPE,
            io.github.y15173334444.csc_electric_push.network.SetMaxThrustPacket.CODEC,
            io.github.y15173334444.csc_electric_push.network.SetMaxThrustPacket::handle);
    }
}
