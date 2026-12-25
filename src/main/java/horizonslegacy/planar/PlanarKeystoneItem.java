package horizonslegacy.planar;

import horizonslegacy.core.Reequip;
import horizonslegacy.planar.plane.PocketPlane;
import horizonslegacy.planar.plane.PocketPlanes;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The planar keystone: once imprinted inside a pocket plane, it names that plane to a receptacle (Thaumic Horizons' ItemKeystone). */
public class PlanarKeystoneItem extends Item {
    private static final String PLANE = "plane";
    private static final String NAME = "plane_name";
    private static final String COLOUR = "plane_colour";

    public PlanarKeystoneItem(Properties properties) {
        super(properties);
    }

    /** The number of the plane a keystone is tied to, or -1 for a blank one. */
    public static int plane(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(PLANE, Tag.TAG_ANY_NUMERIC) ? tag.getInt(PLANE) : -1;
    }

    /** The colour of its plane; white for a blank one. */
    public static int colour(ItemStack stack) {
        return plane(stack) < 0 ? 0xFFFFFF : stack.getTag().getInt(COLOUR);
    }

    /** Ties a keystone to a plane. */
    public static void imprint(ItemStack stack, PocketPlane plane) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(PLANE, plane.id());
        tag.putInt(COLOUR, plane.traits().colour());
        tag.putString(NAME, Component.Serializer.toJson(plane.name()));
    }

    /** Used anywhere inside a pocket plane, a blank keystone takes that plane's imprint. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (plane(stack) >= 0 || !PocketPlanes.isPocketPlane(level)) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel here) {
            PocketPlane plane = PocketPlanes.of(here.getServer()).at(player.blockPosition());
            if (plane == null) {
                return InteractionResultHolder.fail(stack);
            }
            imprint(stack, plane);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return plane(stack) < 0 ? getDescriptionId() + ".blank" : getDescriptionId();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        if (plane(stack) >= 0) {
            Component name = name(stack.getTag().getString(NAME));
            if (name != null) {
                lines.add(name.copy().withStyle(ChatFormatting.GRAY));
            }
        }
    }

    @Nullable
    private static Component name(String json) {
        try {
            return Component.Serializer.fromJson(json);
        } catch (com.google.gson.JsonParseException e) {
            return null; // a tag written by hand
        }
    }

    /** Changes of its data do not make the hand put it away. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return Reequip.legacy(before, now, slotChanged);
    }
}
