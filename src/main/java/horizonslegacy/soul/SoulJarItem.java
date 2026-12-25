package horizonslegacy.soul;

import horizonslegacy.core.Reequip;
import horizonslegacy.core.TabStacks;
import horizonslegacy.soul.client.SoulItemLooks;
import horizonslegacy.vat.CreatureJar;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** A jar one can carry, named after what is in it. */
public class SoulJarItem extends BlockItem implements TabStacks {
    public SoulJarItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack jar) {
        if (CreatureJar.holdsCreature(jar)) {
            return Component.translatable("block.horizonslegacy.soul_jar.of", CreatureJar.creatureName(jar));
        }
        if (CreatureJar.holdsSoul(jar)) {
            VillagerProfession trade = CreatureJar.profession(jar);
            return trade == VillagerProfession.NONE ? Component.translatable("block.horizonslegacy.soul_jar.soul")
                    : Component.translatable("block.horizonslegacy.soul_jar.soul_of", trade(trade));
        }
        return Component.translatable("block.horizonslegacy.soul_jar.creature");
    }

    /** What the game calls a villager of the trade. */
    private static Component trade(VillagerProfession trade) {
        ResourceLocation id = BuiltInRegistries.VILLAGER_PROFESSION.getKey(trade);
        String own = id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) ? id.getPath() : id.getNamespace() + "." + id.getPath();
        return Component.translatable(EntityType.VILLAGER.getDescriptionId() + "." + own);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return Reequip.legacy(before, now, slotChanged);
    }

    /** One jar for every trade a soul may have. */
    @Override
    public void addTabStacks(Consumer<ItemStack> tab) {
        BuiltInRegistries.VILLAGER_PROFESSION.stream().filter(trade -> trade != VillagerProfession.NONE && trade != VillagerProfession.NITWIT)
                .forEach(trade -> tab.accept(CreatureJar.ofSoul(trade)));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        SoulItemLooks.soulJar(consumer);
    }
}
