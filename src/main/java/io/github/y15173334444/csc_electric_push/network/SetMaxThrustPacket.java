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
            var level = player.level();
            ElectricPushBlockEntity be = resolveBlockEntity(level, pos);
            if (be == null) return;
            if (!inReach(player, level, pos)) return;
            be.setMaxThrust(value);
        });
    }

    /** 目标 BE 解析：先玩家所在 level，再 Sable 子层级（子层级 level 与 plot chunk 枚举
     *  回退——电推常在装配后的子级里，主层直查会 miss）。
     *  Resolves the target BE: the player's level first, then Sable sub-levels (the
     *  sub-level's own level plus a plot chunk-enumeration fallback — a thruster usually
     *  sits in an assembled sub-level, and a direct lookup in the parent level misses).
     *  @param level 玩家所在 level / the player's level
     *  @param pos 方块坐标 / the block position
     *  @return 目标 BE 或 null / the target BE or null */
    private static ElectricPushBlockEntity resolveBlockEntity(net.minecraft.world.level.Level level,
                                                              BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ElectricPushBlockEntity be) return be;
        if (!net.neoforged.fml.ModList.get().isLoaded("sable")) return null;
        try {
            var container = dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(level);
            if (container == null) return null;
            for (var sub : container.getAllSubLevels()) {
                var found = blockEntityIn(sub, pos);
                if (found != null) return found;
            }
        } catch (Exception ignored) {
            // 子层级数据切换维度时可能短暂不可用 / transient unavailability across dimensions
        }
        return null;
    }

    private static ElectricPushBlockEntity blockEntityIn(dev.ryanhcode.sable.sublevel.SubLevel sub,
                                                         BlockPos pos) {
        try {
            var sl = sub.getLevel();
            if (sl != null && sl.getBlockEntity(pos) instanceof ElectricPushBlockEntity be) return be;
            var plot = sub.getPlot();
            if (plot != null) {
                for (var holder : plot.getLoadedChunks()) {
                    if (holder == null || holder.getChunk() == null) continue;
                    if (holder.getChunk().getBlockEntities().get(pos) instanceof ElectricPushBlockEntity be)
                        return be;
                }
            }
        } catch (Exception ignored) {
            // 同上 / as above
        }
        return null;
    }

    /** 距离门（64 格）：主层坐标直接比；子级方块经 Sable 逻辑姿态（原点 + 朝向 + 旋转
     *  中心）把方块局部坐标换算成世界坐标再比——子级坐标不是世界坐标，直比会把玩家
     *  身边的设备判成「太远」而整页设置失效（实机缺陷根因）。
     *  The 64-block gate: plain distance for parent-level blocks; for a sub-level block the
     *  local position goes through Sable's logical pose (origin + orientation + rotation
     *  point) into world space first — sub-level coordinates are not world coordinates, and
     *  a raw comparison judged a device next to the player as "too far", silently voiding
     *  the whole settings page (the live defect's root cause).
     *  @param player 玩家 / the player
     *  @param level 玩家所在 level / the player's level
     *  @param pos 方块坐标 / the block position
     *  @return 可达为 true / true when in reach */
    private static boolean inReach(ServerPlayer player, net.minecraft.world.level.Level level, BlockPos pos) {
        double maxSq = 64.0 * 64.0;
        double dx = player.getX() - (pos.getX() + 0.5);
        double dz = player.getZ() - (pos.getZ() + 0.5);
        if (dx * dx + dz * dz <= maxSq) return true;
        if (!net.neoforged.fml.ModList.get().isLoaded("sable")) return false;
        try {
            var container = dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(level);
            if (container == null) return false;
            var plot = container.getPlot(new net.minecraft.world.level.ChunkPos(pos));
            var sub = plot != null ? plot.getSubLevel() : null;
            if (sub == null) return false;
            var pose = sub.logicalPose();
            var origin = pose.position();
            var orient = pose.orientation();
            var rp = pose.rotationPoint();
            double bx = pos.getX() + 0.5, by = pos.getY() + 0.5, bz = pos.getZ() + 0.5;
            var off = rp != null
                ? new org.joml.Vector3d(bx - rp.x(), by - rp.y(), bz - rp.z())
                : new org.joml.Vector3d(bx, by, bz);
            new org.joml.Quaterniond(orient.x(), orient.y(), orient.z(), orient.w()).transform(off);
            double wx = origin.x() + off.x, wz = origin.z() + off.z;
            double sdx = player.getX() - wx, sdz = player.getZ() - wz;
            return sdx * sdx + sdz * sdz <= maxSq;
        } catch (Exception ignored) {
            return false;
        }
    }
}
