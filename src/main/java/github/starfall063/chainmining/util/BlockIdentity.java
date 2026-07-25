package github.starfall063.chainmining.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

public record BlockIdentity(ResourceLocation blockId) {
    public static BlockIdentity from(BlockState state) {
        return new BlockIdentity(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    public boolean matches(BlockState state) {
        return blockId.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }
}
