package github.starfall063.chainmining.util;

import github.starfall063.chainmining.ChainMiningConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Objects;

public record BlockIdentity(ResourceLocation blockId, BlockState state, CompoundTag data) {
    public static BlockIdentity from(Level level, BlockPos pos, BlockState state, BlockMatchMode mode) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return new BlockIdentity(id, mode.shouldMatchMeta() ? state : null, mode.shouldMatchNbt() ? blockEntityData(level, pos) : null);
    }

    public boolean matches(Level level, BlockPos pos, BlockState other, BlockMatchMode mode) {
        if (!blockId.equals(BuiltInRegistries.BLOCK.getKey(other.getBlock()))) return false;
        if (mode.shouldMatchMeta() && !Objects.equals(state, other)) return false;
        return !mode.shouldMatchNbt() || Objects.equals(data, blockEntityData(level, pos));
    }

    private static CompoundTag blockEntityData(Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) return null;

        CompoundTag source = blockEntity.saveWithFullMetadata(level.registryAccess());
        CompoundTag result = new CompoundTag();
        for (String configuredPath : ChainMiningConfig.SERVER.nbtMatchKeys.get()) {
            copyPath(source, result, configuredPath.trim().split("\\."), 0);
        }
        return result.isEmpty() ? null : result;
    }

    private static void copyPath(CompoundTag source, CompoundTag target, String[] path, int index) {
        if (path.length == 0 || path[index].isEmpty() || !source.contains(path[index])) return;
        String key = path[index];
        Tag value = source.get(key);
        if (value == null) return;
        if (index == path.length - 1) {
            target.put(key, value.copy());
            return;
        }
        if (!(value instanceof CompoundTag sourceChild)) return;
        CompoundTag targetChild = target.contains(key) ? target.getCompound(key) : new CompoundTag();
        copyPath(sourceChild, targetChild, path, index + 1);
        if (!targetChild.isEmpty()) target.put(key, targetChild);
    }
}
