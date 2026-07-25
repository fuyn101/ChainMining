package github.starfall063.chainmining.client;

import github.starfall063.chainmining.ChainMining;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = ChainMining.MOD_ID, dist = Dist.CLIENT)
public final class ChainMiningClientMod {
    public ChainMiningClientMod(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
