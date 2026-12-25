package horizonslegacy.construct;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.commons.lang3.StringUtils;
import thaumiclegacy.api.LegacyIds;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.gear.RunicGear;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/** An amulet tied to a magic mirror, through which its wearer's things leave when they die (Thaumic Horizons' ItemAmuletMirror). */
public class MirroredAmuletItem extends SteadyItem implements ICurioItem, RunicGear {
    /** Worlds that have a word in the reader's language under a name of its own. */
    private static final Map<String, String> WORLDS = Map.of(
            "minecraft:overworld", "flat_world_preset.minecraft.overworld",
            "minecraft:the_nether", "advancements.nether.root.title",
            "minecraft:the_end", "advancements.end.root.title",
            "thaumiclegacy:outer_lands", "thaumiclegacy.outer_lands.name");

    public MirroredAmuletItem(Properties properties) {
        super(properties);
    }

    /** Whether it is tied to a mirror, there or not. */
    static boolean linked(ItemStack stack) {
        return stack.getItem() instanceof MirroredAmuletItem && stack.hasTag() && stack.getTag().contains("linkX");
    }

    /** A click on a magic mirror ties it to that one, before the mirror itself answers. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null || !LegacyIds.Blocks.MAGIC_MIRROR.equals(ForgeRegistries.BLOCKS.getKey(context.getLevel().getBlockState(pos).getBlock()))) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level && ThaumicLegacyApi.world().linkToMirror(level, pos, stack)) {
            level.playSound(null, pos, ForgeRegistries.SOUND_EVENTS.getValue(LegacyIds.Sounds.JAR), SoundSource.BLOCKS, 1f, 2f);
            player.displayClientMessage(Component.translatable("message.horizonslegacy.mirror_linked").withStyle(ChatFormatting.GRAY), false);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return linked(stack) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        if (linked(stack)) {
            CompoundTag tag = stack.getTag();
            lines.add(Component.translatable("tooltip.horizonslegacy.mirrored_amulet", tag.getInt("linkX"), tag.getInt("linkY"), tag.getInt("linkZ"),
                    world(tag)).withStyle(ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, level, lines, flag);
    }

    /** The name of the mirror's world; one that nobody has named goes by its id, written as words. */
    private static Component world(CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("linkDim"));
        if (id == null) {
            return Component.literal(tag.getString("linkDimName"));
        }
        String words = Arrays.stream(id.getPath().split("[_/]+")).map(StringUtils::capitalize).collect(Collectors.joining(" "));
        return Component.translatableWithFallback(WORLDS.getOrDefault(id.toString(), Util.makeDescriptionId("dimension", id)), words);
    }

    /** It holds no shield of its own, but takes runic augmentation. */
    @Override
    public int runicBase(ItemStack stack) {
        return 0;
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
        return true;
    }
}
