package horizonslegacy.construct;

import horizonslegacy.core.Effects;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.wand.WandTarget;

/** The vis dynamo: turns the vis of a wand held to it into vis for the network, the primals its screen has switched on (Thaumic Horizons' TileVisDynamo). */
public class VisDynamoBlockEntity extends DynamoBlockEntity implements WandTarget, MenuProvider {
    /** The primals in the order of the screen's switches. */
    public static final List<Aspect> PRIMALS = List.of(Aspects.get("aer"), Aspects.get("terra"), Aspects.get("ignis"), Aspects.get("aqua"),
            Aspects.get("ordo"), Aspects.get("perditio"));
    static final int ALL_ON = (1 << PRIMALS.size()) - 1;
    private static final int NOBODY = -1;
    /** The centivis of each primal it asks of the wand, how often in ticks, and what comes out of it each tick. */
    private static final int PRICE = 40;
    private static final int EVERY = 5;
    private static final int GIVES = 5;
    /** How long it runs on after the wand is gone: never for more than was paid. */
    private static final int LASTS = PRICE / GIVES;

    private int switches = ALL_ON;
    /** The number of the one who holds a wand to it: the clients draw a line between the two. */
    private int feederId = NOBODY;

    public VisDynamoBlockEntity(BlockPos pos, BlockState state) {
        super(ConstructContent.VIS_DYNAMO_ENTITY.get(), pos, state);
    }

    // ---- the wand ----

    @Override
    public InteractionResult onWand(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (feederId != player.getId() && feeder() != null) {
            return InteractionResult.CONSUME; // one at a time
        }
        if (!ThaumicLegacyApi.wands().hold(player, context.getHand(), worldPosition)) {
            return InteractionResult.PASS;
        }
        if (!context.getLevel().isClientSide) {
            tellFeeder(player.getId());
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void wandHeld(Player player, ItemStack wand, int ticks) {
        if (level.isClientSide || ticks % EVERY != 0) {
            return;
        }
        AspectList paid = new AspectList();
        for (int i = 0; i < PRIMALS.size(); i++) {
            Aspect primal = PRIMALS.get(i);
            if (on(switches, i) && ThaumicLegacyApi.wands().spend(wand, player, new AspectList().add(primal, PRICE), false, false)) {
                paid.add(primal, GIVES);
            }
        }
        if (!paid.isEmpty()) {
            run(paid, LASTS);
        }
    }

    @Override
    public void wandReleased(Player player, ItemStack wand) {
        if (!level.isClientSide) {
            tellFeeder(NOBODY);
        }
    }

    /** Who holds a wand to it now; one who has left the game or the level does not. */
    @Nullable
    private Player feeder() {
        return feederId != NOBODY && level.getEntity(feederId) instanceof Player player && player.isUsingItem() ? player : null;
    }

    private void tellFeeder(int id) {
        if (feederId != id) {
            feederId = id;
            sync();
        }
    }

    // ---- its look ----

    /** The mean of the colours of what it gives. */
    private int colour() {
        int red = 0;
        int green = 0;
        int blue = 0;
        List<Aspect> given = output().aspects();
        for (Aspect aspect : given) {
            red += FastColor.ARGB32.red(aspect.colour());
            green += FastColor.ARGB32.green(aspect.colour());
            blue += FastColor.ARGB32.blue(aspect.colour());
        }
        int count = Math.max(1, given.size());
        return FastColor.ARGB32.color(0, red / count, green / count, blue / count);
    }

    @Override
    protected int shade(int before) {
        return FastColor.ARGB32.lerp(0.2f, before, colour());
    }

    /** The line of vis from the wand that feeds it. */
    @Override
    protected void show() {
        Player player = feeder();
        if (running() && player != null) {
            Vec3 ahead = player.getViewVector(1f);
            Vec3 up = player.getUpVector(1f);
            double sway = 0.1 + 0.05 * Mth.sin(player.getTicksUsingItem() / 10f);
            Vec3 tip = player.getEyePosition().add(ahead.scale(0.5)).add(ahead.cross(up).scale(sway)).add(up.scale(-0.1));
            Effects.service().drawingLine(level, Vec3.atCenterOf(worldPosition), tip, colour(), 2, true);
        }
    }

    // ---- its screen ----

    static boolean on(int switches, int primal) {
        return (switches >> primal & 1) != 0;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int window, Inventory inventory, Player player) {
        return new VisDynamoMenu(window, ContainerLevelAccess.create(level, worldPosition), new DataSlot() {
            @Override
            public int get() {
                return switches;
            }

            @Override
            public void set(int value) {
                switches = value & ALL_ON;
                setChanged();
            }
        });
    }

    // ---- saved and sent ----

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Switches", switches);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        switches = tag.contains("Switches") ? tag.getInt("Switches") & ALL_ON : ALL_ON;
        feederId = tag.contains("Feeder") ? tag.getInt("Feeder") : NOBODY;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.putInt("Feeder", feederId);
        return tag;
    }
}
