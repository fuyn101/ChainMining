package github.starfall063.chainmining.network;

import github.starfall063.chainmining.ChainMining;
import github.starfall063.chainmining.ChainMiningConfig;
import github.starfall063.chainmining.server.ChainMiningPreview;
import github.starfall063.chainmining.util.BlockMatchMode;
import github.starfall063.chainmining.util.ChainMiningStateManager;
import github.starfall063.chainmining.util.ChainShapeMode;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public final class ChainMiningNetwork {
    private static final int MAX_PREVIEW_POSITIONS = 1024;

    private ChainMiningNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(StatePayload.TYPE, StatePayload.STREAM_CODEC, ChainMiningNetwork::handleState);
        registrar.playToClient(PreviewPayload.TYPE, PreviewPayload.STREAM_CODEC, ChainMiningNetwork::handlePreview);
    }

    public static void sendState(StatePayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    public static void sendPreview(ServerPlayer player, int total, List<BlockPos> positions) {
        PacketDistributor.sendToPlayer(player, new PreviewPayload(total, positions));
    }

    private static void handleState(StatePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        ChainMiningStateManager.PlayerState state = ChainMiningStateManager.serverState(player.getUUID());
        state.enabled = payload.enabled();
        state.shape = payload.shape();
        state.matchMode = payload.matchMode();
        state.neighborRange = Math.clamp(payload.neighborRange(), 1, 5);
        state.hitFace = payload.hitFace();
        state.target = payload.target();
        ChainMiningPreview.recompute(player);
    }

    private static void handlePreview(PreviewPayload payload, IPayloadContext context) {
        ChainMiningStateManager.setPreview(payload.total(), payload.positions());
    }

    public record StatePayload(boolean enabled, ChainShapeMode shape, BlockMatchMode matchMode, int neighborRange,
                               Direction hitFace, BlockPos target) implements CustomPacketPayload {
        public static final Type<StatePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ChainMining.MOD_ID, "state"));
        public static final StreamCodec<ByteBuf, StatePayload> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public StatePayload decode(ByteBuf buffer) {
                boolean enabled = buffer.readBoolean();
                ChainShapeMode shape = enumValue(ChainShapeMode.values(), buffer.readUnsignedByte(), ChainShapeMode.SHAPELESS);
                BlockMatchMode mode = enumValue(BlockMatchMode.values(), buffer.readUnsignedByte(), BlockMatchMode.META_ONLY);
                int range = buffer.readUnsignedByte();
                int faceIndex = buffer.readByte();
                Direction face = enumValue(Direction.values(), faceIndex, Direction.UP);
                BlockPos target = buffer.readBoolean() ? BlockPos.of(buffer.readLong()) : null;
                return new StatePayload(enabled, shape, mode, range, face, target);
            }

            @Override
            public void encode(ByteBuf buffer, StatePayload payload) {
                buffer.writeBoolean(payload.enabled);
                buffer.writeByte(payload.shape.ordinal());
                buffer.writeByte(payload.matchMode.ordinal());
                buffer.writeByte(payload.neighborRange);
                buffer.writeByte(payload.hitFace == null ? -1 : payload.hitFace.ordinal());
                buffer.writeBoolean(payload.target != null);
                if (payload.target != null) buffer.writeLong(payload.target.asLong());
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record PreviewPayload(int total, List<BlockPos> positions) implements CustomPacketPayload {
        public static final Type<PreviewPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ChainMining.MOD_ID, "preview"));
        public static final StreamCodec<ByteBuf, PreviewPayload> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public PreviewPayload decode(ByteBuf buffer) {
                int total = Math.max(0, buffer.readInt());
                int size = Math.clamp(buffer.readInt(), 0, MAX_PREVIEW_POSITIONS);
                List<BlockPos> positions = new ArrayList<>(size);
                for (int i = 0; i < size; i++) positions.add(BlockPos.of(buffer.readLong()));
                return new PreviewPayload(total, List.copyOf(positions));
            }

            @Override
            public void encode(ByteBuf buffer, PreviewPayload payload) {
                int size = Math.min(payload.positions.size(), MAX_PREVIEW_POSITIONS);
                buffer.writeInt(payload.total);
                buffer.writeInt(size);
                for (int i = 0; i < size; i++) buffer.writeLong(payload.positions.get(i).asLong());
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static <T> T enumValue(T[] values, int index, T fallback) {
        return index >= 0 && index < values.length ? values[index] : fallback;
    }
}
