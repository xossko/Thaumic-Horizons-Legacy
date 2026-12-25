package horizonslegacy.soul;

import horizonslegacy.vat.CreatureJar;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectContainer;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.aspect.Aspects;
import thaumiclegacy.api.essentia.EssentiaHolder;

/**
 * The soulforge's essentia and work: melts scraps of souls together into whole ones with cognitio, which it draws from above
 * (Thaumic Horizons' TileSoulforge).
 */
public class SoulforgeBlockEntity extends SyncedBlockEntity implements SoulReceiver, EssentiaHolder, AspectContainer {
    /** Scraps in a whole soul. */
    public static final int SOUL = 9600;
    public static final int MOST_SOULS = 16;
    /** Scraps a unit of cognitio melts together. */
    public static final int UNIT = 1000;
    /** It draws essentia while it holds less than this. */
    private static final int ENOUGH = 3 * UNIT;
    private static final int SUCTION = 128;
    /** Ticks it goes on working after the last scrap. */
    private static final int AFTERGLOW = 3;

    private int scraps;
    private int souls;
    private int essentia;
    private boolean working;
    private long lastScrap;
    /** On a client: ticks it has worked, which turn the brains. */
    private int turned;

    public SoulforgeBlockEntity(BlockPos pos, BlockState state) {
        super(SoulContent.SOULFORGE_ENTITY.get(), pos, state);
    }

    /** Whole souls that wait in it. */
    public int souls() {
        return souls;
    }

    public boolean working() {
        return working;
    }

    /** How far the brains have turned, in degrees. */
    public float turn(float partialTick) {
        return working ? turned + partialTick : turned;
    }

    // ---- work ----

    static void tick(Level level, BlockPos pos, BlockState state, SoulforgeBlockEntity forge) {
        if (level.isClientSide) {
            if (forge.working && ++forge.turned >= 360) {
                forge.turned = 0;
            }
            return;
        }
        forge.draw(level);
        if (forge.working && level.getGameTime() - forge.lastScrap > AFTERGLOW) {
            forge.working = false;
            forge.show();
        }
    }

    @Override
    public boolean takesSouls() {
        return essentia > 0 && souls < MOST_SOULS;
    }

    @Override
    public void takeSouls(ServerLevel level, int more) {
        int shown = units();
        int whole = souls;
        scraps += more;
        essentia = Math.max(0, essentia - more);
        while (scraps >= SOUL && souls < MOST_SOULS) {
            scraps -= SOUL;
            souls++;
        }
        lastScrap = level.getGameTime();
        if (!working || souls != whole || units() != shown) {
            working = true;
            show();
        } else {
            setChanged();
        }
    }

    /** Puts one of its souls into an empty jar: the soul of a villager of any trade. Empty when it has none. */
    ItemStack jarSoul(RandomSource random) {
        if (souls <= 0) {
            return ItemStack.EMPTY;
        }
        List<VillagerProfession> trades = BuiltInRegistries.VILLAGER_PROFESSION.stream()
                .filter(trade -> trade != VillagerProfession.NONE && trade != VillagerProfession.NITWIT).toList();
        souls--;
        show();
        return CreatureJar.ofSoul(trades.get(random.nextInt(trades.size())));
    }

    // ---- essentia ----

    private static Aspect cognitio() {
        return Aspects.get("cognitio");
    }

    /** Units of cognitio in it, the one it burns among them. */
    private int units() {
        return Mth.positiveCeilDiv(essentia, UNIT);
    }

    /** Takes a unit from what stands right above it. */
    private void draw(Level level) {
        if (essentia < ENOUGH && level.getBlockEntity(worldPosition.above()) instanceof EssentiaHolder holder && holder.connects(Direction.DOWN)
                && holder.suction(Direction.DOWN) < SUCTION && holder.minimumSuction() <= SUCTION && holder.gives(cognitio(), Direction.DOWN)
                && holder.take(cognitio(), 1, Direction.DOWN) == 1) {
            add(cognitio(), 1, Direction.UP);
        }
    }

    @Override
    public boolean connects(Direction side) {
        return side == Direction.UP;
    }

    @Override
    public int suction(Direction side) {
        return side == Direction.UP && essentia < ENOUGH ? SUCTION : 0;
    }

    @Override
    public Aspect wanted(Direction side) {
        return cognitio();
    }

    @Override
    public int minimumSuction() {
        return 0;
    }

    @Override
    public Aspect offered(Direction side) {
        return null;
    }

    @Override
    public int available(Direction side) {
        return 0;
    }

    @Override
    public Aspect reportedAspect(Direction side) {
        return cognitio();
    }

    @Override
    public int reportedAmount(Direction side) {
        return units();
    }

    @Override
    public int take(Aspect aspect, int amount, Direction side) {
        return 0;
    }

    @Override
    public int add(Aspect aspect, int amount, Direction side) {
        if (side != Direction.UP || aspect != cognitio() || amount < 1 || essentia >= ENOUGH) {
            return 0;
        }
        essentia += UNIT;
        show();
        return 1;
    }

    @Override
    public AspectList shownAspects() {
        AspectList shown = new AspectList();
        return essentia > 0 ? shown.add(cognitio(), units()) : shown;
    }

    // ---- data ----

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Scraps", scraps);
        tag.putInt("Souls", souls);
        tag.putInt("Essentia", essentia);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        scraps = Math.max(0, tag.getInt("Scraps"));
        souls = Mth.clamp(tag.getInt("Souls"), 0, MOST_SOULS);
        essentia = Mth.clamp(tag.getInt("Essentia"), 0, ENOUGH + UNIT);
        working = tag.getBoolean("Working");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Souls", souls);
        tag.putInt("Essentia", essentia);
        tag.putBoolean("Working", working);
        return tag;
    }

    /** The rings of lightning stand over its corners. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(0.25);
    }
}
