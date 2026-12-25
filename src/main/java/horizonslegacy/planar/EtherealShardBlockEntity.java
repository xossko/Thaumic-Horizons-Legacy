package horizonslegacy.planar;

import horizonslegacy.core.Effects;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectContainer;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.node.NodeDraw;
import thaumiclegacy.api.wand.WandTarget;

/** The vis of an ethereal shard (Thaumic Horizons' TileSyntheticNode). */
public class EtherealShardBlockEntity extends ShownBlockEntity implements WandTarget, AspectContainer {
    /** What one ethereal essence adds to the most a shard can hold of its aspect. */
    public static final int PER_ESSENCE = 4;
    /** Centivis of each primal it draws from the network for an aspect in a tick at most. */
    private static final int DRAW = 10;
    private static final int UNIT = 100;
    /** A wand held on it draws in the third tick and every fifth from there, as from a node. */
    private static final int DRAW_EVERY = 5;
    private static final int FIRST_DRAW = 3;
    private static final int LINE_LASTS = 2;
    /** Ticks a line takes to reach the wand; it has one colour all that time. */
    private static final int LINE_GROWS = 10;

    /** A wand that draws from it: since which tick it has been held, and the colour of the line to it. */
    private record Drawing(int since, int colour) {
        /** The same line once another aspect comes through it: its colour goes most of the way to that one's. */
        private Drawing into(int next, int ticks) {
            return ticks - since < LINE_GROWS ? this : new Drawing(since, mix(colour, next, 16) | mix(colour, next, 8) | mix(colour, next, 0));
        }

        private static int mix(int one, int other, int shift) {
            return ((one >> shift & 255) + 2 * (other >> shift & 255)) / 3 << shift;
        }
    }

    /** The most it can hold, in its own order. */
    private AspectList limits = new AspectList();
    private final Map<Aspect, Integer> held = new LinkedHashMap<>();
    private final Map<Aspect, Integer> parts = new LinkedHashMap<>();
    private int turned;
    /** Who draws from it now. */
    private final Map<UUID, Drawing> drawers = new HashMap<>();

    public EtherealShardBlockEntity(BlockPos pos, BlockState state) {
        super(PlanarContent.ETHEREAL_SHARD_ENTITY.get(), pos, state);
    }

    /** The most it can hold of each aspect; for reading only. */
    public AspectList limits() {
        return limits;
    }

    /** What it holds of an aspect now. */
    public int amount(Aspect aspect) {
        return held.getOrDefault(aspect, 0);
    }

    @Override
    public AspectList shownAspects() {
        AspectList shown = new AspectList();
        for (Aspect aspect : limits.aspects()) {
            if (amount(aspect) > 0) {
                shown.add(aspect, amount(aspect));
            }
        }
        return shown;
    }

    /** Degrees it has turned. Client. */
    public float turned(float partial) {
        return turned + partial;
    }

    // ---- essences ----

    void addEssences(Aspect aspect, int count) {
        limits.add(aspect, PER_ESSENCE * count);
        changed();
    }

    void dropEssences() {
        for (Aspect aspect : limits.aspects()) {
            for (int left = limits.get(aspect) / PER_ESSENCE; left > 0;) {
                ItemStack essences = ThaumicLegacyApi.essentia().wispEssence(aspect);
                essences.setCount(Math.min(left, essences.getMaxStackSize()));
                left -= essences.getCount();
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), essences);
            }
        }
        limits = new AspectList();
    }

    // ---- filling ----

    static void clientTick(Level level, BlockPos pos, BlockState state, EtherealShardBlockEntity shard) {
        shard.turned = (shard.turned + 1) % 360;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, EtherealShardBlockEntity shard) {
        shard.fill((ServerLevel) level);
    }

    private void fill(ServerLevel level) {
        for (Aspect aspect : limits.aspects()) {
            if (amount(aspect) >= limits.get(aspect)) {
                continue;
            }
            int drawn = DRAW;
            for (Aspect primal : aspect.primal() ? List.of(aspect) : primals(aspect)) {
                drawn = Math.min(drawn, ThaumicLegacyApi.visNetwork().draw(level, worldPosition, primal, DRAW));
            }
            if (drawn <= 0) {
                continue;
            }
            int part = parts.getOrDefault(aspect, 0) + drawn;
            if (part >= UNIT) {
                part -= UNIT;
                held.merge(aspect, 1, Integer::sum);
                changed();
            }
            parts.put(aspect, part);
            setChanged();
        }
    }

    /** The primal aspects a compound is made of in the end. */
    private static List<Aspect> primals(Aspect compound) {
        AspectList list = new AspectList();
        list.add(compound, 1);
        return new ArrayList<>(list.primals().aspects());
    }

    // ---- a wand ----

    /** A wand held on it draws from it as from a node. */
    @Override
    public InteractionResult onWand(UseOnContext context) {
        Player player = context.getPlayer();
        return player != null && ThaumicLegacyApi.wands().hold(player, context.getHand(), worldPosition) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override
    public void wandHeld(Player player, ItemStack wand, int ticks) {
        if (!(level instanceof ServerLevel here)) {
            return;
        }
        if (ticks % DRAW_EVERY == FIRST_DRAW) {
            NodeDraw draw = ThaumicLegacyApi.nodes().drawInto(player, wand, shownAspects());
            if (draw == null) {
                drawers.remove(player.getUUID());
            } else {
                held.put(draw.aspect(), Math.max(0, amount(draw.aspect()) - draw.units()));
                int colour = draw.aspect().colour();
                drawers.compute(player.getUUID(), (id, line) -> line == null || line.since() > ticks ? new Drawing(ticks, colour) : line.into(colour, ticks));
                changed();
            }
        }
        Drawing line = drawers.get(player.getUUID());
        if (line != null) {
            Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.6)).add(0, -0.3, 0);
            Effects.service().drawingLine(here, Vec3.atCenterOf(worldPosition), hand, line.colour(), LINE_LASTS, ticks - line.since() < LINE_GROWS);
        }
    }

    @Override
    public void wandReleased(Player player, ItemStack wand) {
        drawers.remove(player.getUUID());
    }

    // ---- saving and showing ----

    private static CompoundTag save(Map<Aspect, Integer> amounts) {
        CompoundTag tag = new CompoundTag();
        amounts.forEach((aspect, amount) -> tag.putInt(aspect.tag(), amount));
        return tag;
    }

    private static void load(CompoundTag tag, Map<Aspect, Integer> into) {
        into.clear();
        for (String key : tag.getAllKeys()) {
            Aspect aspect = aspect(key);
            if (aspect != null) {
                into.put(aspect, tag.getInt(key));
            }
        }
    }

    @Nullable
    private static Aspect aspect(String tag) {
        return thaumiclegacy.api.aspect.Aspects.fromSave(tag);
    }

    @Override
    protected void saveShown(CompoundTag tag) {
        tag.put("limits", limits.save());
        tag.put("held", save(held));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("parts", save(parts));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        limits = AspectList.load(tag.getList("limits", Tag.TAG_COMPOUND));
        load(tag.getCompound("held"), held);
        load(tag.getCompound("parts"), parts);
    }
}
