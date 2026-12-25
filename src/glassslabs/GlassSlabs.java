package glassslabs;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(GlassSlabs.ID)
public final class GlassSlabs {
    public static final String ID = "glassslabs";
    public static final Logger LOGGER = LoggerFactory.getLogger("GlassSlabs");

    private static final ResourceKey<CreativeModeTab> COLORED_BLOCKS =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace("colored_blocks"));
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final List<DeferredItem<BlockItem>> PIECES = new ArrayList<>();

    public GlassSlabs(IEventBus modBus) {
        List<String> names = new ArrayList<>(List.of("glass", "tinted_glass"));
        for (DyeColor color : DyeColor.values()) names.add(color.getName() + "_stained_glass");
        for (String name : names) {
            register(name + "_slab", name, HorizontalGlassSlab::new);
            register("vertical_" + name + "_slab", name, VerticalGlassSlab::new);
            register(name + "_stairs", name, GlassStairs::new);
            register(name + "_step", name, GlassStep::new);
        }
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(GlassSlabs::fillTabs);
    }

    private static void register(String id, String glassName, BiFunction<Block, BlockBehaviour.Properties, Block> factory) {
        var block = BLOCKS.register(id, () -> {
            Block glass = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(glassName));
            return factory.apply(glass, BlockBehaviour.Properties.ofFullCopy(glass));
        });
        PIECES.add(ITEMS.registerSimpleBlockItem(block, new Item.Properties()));
    }

    private static void fillTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(COLORED_BLOCKS)) PIECES.forEach(event::accept);
    }
}
