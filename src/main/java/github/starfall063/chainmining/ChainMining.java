package github.starfall063.chainmining;

import github.starfall063.chainmining.network.ChainMiningNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ChainMining.MOD_ID)
public final class ChainMining {
    public static final String MOD_ID = "chainmining";
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredItem<Item> CHAIN_UPGRADE_CORE = ITEMS.registerSimpleItem("chain_upgrade_core");
    public static final ResourceKey<Enchantment> CHAIN_MINING_ENCHANTMENT = ResourceKey.create(
            Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "chainmining")
    );

    public ChainMining(IEventBus modBus, ModContainer container) {
        ITEMS.register(modBus);
        modBus.addListener(ChainMiningNetwork::register);
        container.registerConfig(ModConfig.Type.CLIENT, ChainMiningConfig.CLIENT_SPEC);
        container.registerConfig(ModConfig.Type.SERVER, ChainMiningConfig.SERVER_SPEC);
    }
}
