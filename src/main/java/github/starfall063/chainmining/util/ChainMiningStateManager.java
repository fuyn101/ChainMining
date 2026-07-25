package github.starfall063.chainmining.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ChainMiningStateManager {
    private static volatile List<BlockPos> previewBlocks = List.of();
    private static volatile int previewTotal;
    private static volatile boolean clientEnabled;
    private static final Map<UUID, PlayerState> SERVER_STATES = new ConcurrentHashMap<>();

    private ChainMiningStateManager() {
    }

    public static PlayerState serverState(UUID id) {
        return SERVER_STATES.computeIfAbsent(id, ignored -> new PlayerState());
    }

    public static boolean isServerEnabled(UUID id) {
        PlayerState state = SERVER_STATES.get(id);
        return state != null && state.enabled;
    }

    public static void clearServerState(UUID id) {
        SERVER_STATES.remove(id);
    }

    public static boolean isClientEnabled() {
        return clientEnabled;
    }

    public static void setClientEnabled(boolean enabled) {
        clientEnabled = enabled;
        if (!enabled) clearPreview();
    }

    public static List<BlockPos> previewBlocks() {
        return previewBlocks;
    }

    public static int previewTotal() {
        return previewTotal;
    }

    public static void setPreview(int total, List<BlockPos> blocks) {
        previewTotal = total;
        previewBlocks = List.copyOf(blocks);
    }

    public static void clearPreview() {
        setPreview(0, List.of());
    }

    public static final class PlayerState {
        public boolean enabled;
        public ChainShapeMode shape = ChainShapeMode.SHAPELESS;
        public BlockMatchMode matchMode = BlockMatchMode.META_ONLY;
        public int neighborRange = 1;
        public Direction hitFace = Direction.UP;
        public BlockPos target;
    }
}
