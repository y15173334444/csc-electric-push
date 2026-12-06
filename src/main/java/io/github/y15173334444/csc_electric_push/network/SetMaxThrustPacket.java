package io.github.y15173334444.csc_electric_push.network;

import io.github.y15173334444.csc_electric_push.ElectricPush;
import io.github.y15173334444.csc_electric_push.block.ElectricPushBlockEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 设置最大推力（C→S）：侧栏「方块」设置页的滑块值落在服务端 BE 上（服务端权威；
 * 客户端侧同值乐观写后由原版方块更新包回读）。附带距离门（64 格）——改参数只许玩家在
 * 设备附近发起，防伪造包远程改别人机器的推力。
 * <p>Max-thrust set (C→S): the sidebar Block settings slider lands on the server BE
 * (server-authoritative; the client optimistically writes the same value and reads it back
 * through the vanilla block-update tag). A 64-block distance gate keeps forged packets from
 * retuning another player's device remotely.</p>
 *
 * @param pos 设备坐标 / the device position
 * @param value 期望最大推力（牛顿，服务端再钳制）/ the desired max thrust (newtons; clamped server-side)
 */
public record SetMaxThrustPacket(BlockPos pos, float value) implements CustomPacketPayload {

    public static final Type<SetMaxThrustPacket> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(ElectricPush.MOD_ID, "set_max_thrust"));

    public static final StreamCodec<ByteBuf, SetMaxThrustPacket> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, SetMaxThrustPacket::pos,
        ByteBufCodecs.FLOAT, SetMaxThrustPacket::value,
        SetMaxThrustPacket::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public void handle(IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (player.blockPosition().distSqr(pos) > 64.0 * 64.0) return;
            if (player.level().getBlockEntity(pos) instanceof ElectricPushBlockEntity be)
                be.setMaxThrust(value);
        });
    }
}
