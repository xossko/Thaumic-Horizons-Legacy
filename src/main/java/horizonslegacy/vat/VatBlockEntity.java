package horizonslegacy.vat;

import horizonslegacy.core.Effects;
import horizonslegacy.recipe.SelfTrait;
import horizonslegacy.soul.SoulContent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemStackHandler;
import thaumiclegacy.api.aspect.Aspect;
import thaumiclegacy.api.aspect.AspectContainer;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.essentia.EssentiaHolder;

/**
 * The vat itself, in the middle of its lid: who or what floats in it, the essentia it holds and asks for, and what it is busy with. The
 * work is done by {@link VatCare} (healing), {@link VatGrowth} (clones and bodies) and {@link VatInfusion}. (Thaumic Horizons' TileVat.)
 *
 * <p>A creature in the vat is kept out of the world, as data; a player is there in person.
 */
public class VatBlockEntity extends BlockEntity implements AspectContainer, MenuProvider {
    public static final int SAMPLE = 0;
    public static final int NUTRIENTS = 1;
    /** Health of a body that no soul is in yet. */
    public static final float BODY_HEALTH = 20f;

    private VatMode mode = VatMode.IDLE;
    /** Ticks until the vat goes on with what it does. */
    private int progress;
    private AspectList stored = new AspectList();
    private AspectList demanded = new AspectList();
    private final ItemStackHandler items = new Slots();
    @Nullable
    private LivingEntity creature;
    /** The creature as it was loaded, until the level is there to make it in; for good when it cannot be made. */
    @Nullable
    private CompoundTag creatureData;
    /** Whether making the creature of its data was tried in vain. */
    private boolean unmade;
    @Nullable
    private UUID patient;
    private final Set<SelfTrait> bodyTraits = EnumSet.noneOf(SelfTrait.class);
    private float bodyHealth = BODY_HEALTH;
    @Nullable
    private VatInfusion infusion;
    private boolean breaking;
    /**
     * Whether the watchers have yet to be sent the creature itself, not only its health. True at first: the client may still hold the
     * creature of a vat that stood here before.
     */
    private boolean creatureUnsent = true;
    /** What a client shows of the work; unused on a server. */
    private final VatShow show = new VatShow();

    public VatBlockEntity(BlockPos pos, BlockState state) {
        super(VatContent.VAT.get(), pos, state);
    }

    // ---- what it holds ----

    public VatMode mode() {
        return mode;
    }

    public int progress() {
        return progress;
    }

    void setMode(VatMode mode, int progress) {
        this.mode = mode;
        this.progress = progress;
        changed();
    }

    public ItemStackHandler items() {
        return items;
    }

    /** The creature kept in the vat, or null. */
    @Nullable
    public LivingEntity creature() {
        if (creature == null && creatureData != null && level != null && !unmade) {
            creature = CreatureData.create(creatureData, level);
            unmade = creature == null;
            if (!unmade) {
                creatureData = null;
                settle();
            }
        }
        return creature;
    }

    /** Whether it holds a creature that this world cannot make, as one of a mod that is gone. It is kept as it is, and the vat rests. */
    boolean holdsUnknown() {
        return creature() == null && creatureData != null;
    }

    /** Puts a creature into the vat or, with null, takes out what is there. A creature put in must not be in the world. */
    void setCreature(@Nullable LivingEntity creature) {
        this.creature = creature;
        creatureData = null;
        settle();
        creatureUnsent = true;
        changed();
    }

    private void settle() {
        if (creature != null) {
            creature.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() - 1.75, worldPosition.getZ() + 0.5, 0f, 0f);
            creature.setYHeadRot(0f);
            creature.setYBodyRot(0f);
            creature.yHeadRotO = 0f;
            creature.yBodyRotO = 0f;
            creature.setDeltaMovement(Vec3.ZERO);
        }
    }

    /** The player who is in the vat, or null. */
    @Nullable
    public Player patient() {
        if (patient == null || level == null) {
            return null;
        }
        Player player = level.getPlayerByUUID(patient);
        return player != null && player.isAlive() && isInside(player) ? player : null;
    }

    void setPatient(@Nullable Player player) {
        patient = player == null ? null : player.getUUID();
        changed();
    }

    /** Whoever is in the vat, creature or player. */
    @Nullable
    public LivingEntity subject() {
        LivingEntity held = creature();
        return held != null ? held : patient();
    }

    /** The two blocks of liquid. */
    public AABB inside() {
        return new AABB(worldPosition.getX(), worldPosition.getY() - 2, worldPosition.getZ(), worldPosition.getX() + 1, worldPosition.getY(),
                worldPosition.getZ() + 1);
    }

    boolean isInside(Entity entity) {
        return entity.getBoundingBox().intersects(inside().deflate(0.05));
    }

    /** What the body in the vat was infused with. */
    public Set<SelfTrait> bodyTraits() {
        return bodyTraits;
    }

    public float bodyHealth() {
        return bodyHealth;
    }

    /** A new body without a soul. */
    void setBody() {
        bodyTraits.clear();
        bodyHealth = BODY_HEALTH;
        setMode(VatMode.BODY, 0);
    }

    /** The body is no longer a body without a soul: its infusions, for whoever moves into it. */
    Collection<SelfTrait> takeBody() {
        List<SelfTrait> taken = new ArrayList<>(bodyTraits);
        bodyTraits.clear();
        bodyHealth = BODY_HEALTH;
        clearEssentia();
        setMode(VatMode.IDLE, 0);
        return taken;
    }

    @Nullable
    public VatInfusion infusion() {
        return infusion;
    }

    void setInfusion(@Nullable VatInfusion infusion) {
        this.infusion = infusion;
        changed();
    }

    /** Unrest of the running infusion. */
    public int instability() {
        return infusion == null ? 0 : infusion.instability();
    }

    public VatShow show() {
        return show;
    }

    // ---- essentia ----

    public AspectList stored() {
        return stored;
    }

    public AspectList demanded() {
        return demanded;
    }

    void demand(AspectList wanted) {
        demanded = wanted;
    }

    void clearEssentia() {
        stored = new AspectList();
        demanded = new AspectList();
    }

    private int lacking(Aspect aspect) {
        return mode == VatMode.INFUSING ? demanded.get(aspect) : demanded.get(aspect) - stored.get(aspect);
    }

    /** The one aspect the vat asks the tubes for; null when it wants none, or would take any of several. */
    @Nullable
    public Aspect wanted() {
        Aspect only = null;
        for (Aspect aspect : demanded.aspects()) {
            if (lacking(aspect) > 0) {
                if (mode == VatMode.INFUSING) {
                    return aspect;
                }
                if (only != null) {
                    return null;
                }
                only = aspect;
            }
        }
        return only;
    }

    boolean isSated() {
        return demanded.aspects().stream().noneMatch(aspect -> lacking(aspect) > 0);
    }

    /** Takes essentia the vat still wants; tells how much it took. */
    int takeIn(Aspect aspect, int amount) {
        int taken = Math.min(amount, lacking(aspect));
        if (taken <= 0 || mode != VatMode.INFUSING && progress > 0) {
            return 0;
        }
        if (mode == VatMode.INFUSING) {
            demanded.remove(aspect, taken);
        } else {
            stored.add(aspect, taken);
        }
        changed();
        return taken;
    }

    /** Uses one unit of the essentia held, when the vat is ready for the next. */
    boolean use(Aspect aspect, int pause) {
        if (progress > 0 || !stored.remove(aspect, 1)) {
            return false;
        }
        progress += pause;
        changed();
        return true;
    }

    /** Draws a unit through each of the four sides of the base from what is joined to it. */
    boolean drawEssentia() {
        boolean drew = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            drew |= drawThrough(worldPosition.below(VatShape.BASE).relative(side));
        }
        return drew;
    }

    private boolean drawThrough(BlockPos connector) {
        if (!(level.getBlockEntity(connector) instanceof VatConnectorBlockEntity)) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            BlockPos next = connector.relative(direction);
            Direction side = direction.getOpposite();
            if (!level.isLoaded(next) || !(level.getBlockEntity(next) instanceof EssentiaHolder holder) || !holder.connects(side)
                    || holder.available(side) <= 0 || holder.suction(side) >= VatConnectorBlockEntity.SUCTION
                    || holder.minimumSuction() > VatConnectorBlockEntity.SUCTION) {
                continue;
            }
            for (Aspect aspect : demanded.aspects()) {
                if (lacking(aspect) > 0 && holder.take(aspect, 1, side) > 0) {
                    takeIn(aspect, 1);
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public AspectList shownAspects() {
        return mode == VatMode.INFUSING ? demanded : stored;
    }

    // ---- the work ----

    static void tick(Level level, BlockPos pos, BlockState state, VatBlockEntity vat) {
        if (level instanceof ServerLevel server) {
            vat.work(server);
        } else {
            vat.show.tick(vat, level);
            if (vat.progress > 0) {
                vat.progress--;
            }
        }
    }

    private void work(ServerLevel level) {
        if (holdsUnknown()) {
            return;
        }
        LivingEntity held = creature();
        if (held != null && held.isOnFire()) {
            held.clearFire();
        }
        switch (mode) {
            case IDLE -> {
                demanded = new AspectList();
                findPatient(level);
                LivingEntity subject = subject();
                if (subject != null) {
                    if (subject.isOnFire()) {
                        subject.clearFire();
                    }
                    VatCare.tend(this, subject);
                } else {
                    VatGrowth.begin(this);
                }
            }
            case GROWING -> VatGrowth.grow(this, level);
            case EFFIGY -> VatGrowth.quicken(this, level);
            case INFUSING -> {
                if (infusion != null) {
                    infusion.tick(level, this);
                } else {
                    setMode(bodyTraits.isEmpty() || held != null ? VatMode.IDLE : VatMode.BODY, 0);
                }
            }
            case BODY -> {
            }
        }
        if (mode != VatMode.INFUSING && progress <= 0 && !isSated()) {
            drawEssentia();
        }
        if (progress > 0) {
            progress--;
            level.blockEntityChanged(worldPosition);
        }
    }

    /** Whoever stands in the liquid of a vat that holds no one is its patient, however they came there. */
    private void findPatient(ServerLevel level) {
        if (patient != null && patient() == null) {
            setPatient(null);
        }
        if (patient == null && creature == null && level.getGameTime() % 10 == 0) {
            List<Player> there = level.getEntitiesOfClass(Player.class, inside().deflate(0.05), player -> player.isAlive() && !player.isSpectator());
            if (!there.isEmpty()) {
                setPatient(there.get(0));
            }
        }
    }

    /** The infusion's toll on its subject; false when that was the end of it. */
    boolean harm(float amount) {
        LivingEntity held = creature();
        if (held != null) {
            held.setHealth(held.getHealth() - amount);
            changed();
            if (held.getHealth() > 0) {
                return true;
            }
        } else {
            bodyHealth -= amount;
            changed();
            if (bodyHealth > 0) {
                return true;
            }
        }
        killSubject();
        return false;
    }

    // ---- endings ----

    /** The creature or the body in the vat dies: it bursts and fouls the place with flux. A player only finds the vat empty. */
    void killSubject() {
        if (level instanceof ServerLevel server && (creature() != null || mode == VatMode.INFUSING)) {
            Vec3 centre = Vec3.atCenterOf(worldPosition);
            setCreature(null);
            infusion = null;
            VatAccidents.burst(server, centre, worldPosition.getY(), 0.5f);
        }
        creature = null;
        creatureData = null;
        creatureUnsent = true;
        patient = null;
        infusion = null;
        bodyTraits.clear();
        bodyHealth = BODY_HEALTH;
        clearEssentia();
        setMode(VatMode.IDLE, 0);
    }

    /** True for the first of the vat's blocks that goes. */
    boolean startBreaking() {
        boolean first = !breaking;
        breaking = true;
        return first;
    }

    /** The vat is being broken: its subject dies and its items fall out. */
    void spill() {
        killSubject();
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                items.setStackInSlot(slot, ItemStack.EMPTY);
                giveOut(stack);
            }
        }
    }

    /** Lets something fall out on top of the lid. */
    void giveOut(ItemStack stack) {
        Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.5, worldPosition.getZ() - 0.5, stack);
    }

    /** Lets a player out on top of the lid, over a beacon that stands on it. */
    void release(Player player) {
        boolean beacon = level.getBlockState(worldPosition.above()).is(SoulContent.SOUL_BEACON.get())
                || level.getBlockState(worldPosition.above()).is(VatContent.MODIFIED_RUNIC_MATRIX.get());
        player.teleportTo(worldPosition.getX() + 0.5, worldPosition.getY() + (beacon ? 2 : 1), worldPosition.getZ() + 0.5);
        player.resetFallDistance();
        if (player.getUUID().equals(patient)) {
            setPatient(null);
        }
    }

    /** Takes a player in. */
    void admit(Player player) {
        player.stopRiding();
        player.teleportTo(worldPosition.getX() + 0.5, worldPosition.getY() - 2, worldPosition.getZ() + 0.5);
        player.resetFallDistance();
        setPatient(player);
    }

    /** Sparkles over both blocks of the liquid. */
    void sparkle(int colour, int count) {
        Effects.blockSparkles(level, worldPosition.below(), colour, count);
        Effects.blockSparkles(level, worldPosition.below(2), colour, count);
    }

    /** Sparkles of every colour over both blocks of the liquid. */
    void sparkleRainbow() {
        RandomSource random = level.random;
        for (int i = 0; i < 5; i++) {
            sparkle(net.minecraft.util.Mth.hsvToRgb(random.nextFloat(), 0.7f, 1f), 4);
        }
    }

    // ---- the screen ----

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.horizonslegacy.vat");
    }

    @Override
    public AbstractContainerMenu createMenu(int window, Inventory inventory, Player player) {
        return new VatMenu(window, inventory, this);
    }

    // ---- saving ----

    /** Saves it, and shows it to the players who see it at the end of the tick. */
    void changed() {
        if (level != null) {
            setChanged();
            if (!level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveShown(tag, true);
        if (infusion != null) {
            tag.put("infusion", infusion.save());
        }
    }

    private void saveShown(CompoundTag tag, boolean withCreature) {
        tag.putByte("mode", (byte) mode.ordinal());
        tag.putInt("progress", progress);
        tag.put("stored", stored.save());
        tag.put("demanded", demanded.save());
        tag.put("items", items.serializeNBT());
        if (withCreature) {
            CompoundTag held = creature != null ? CreatureData.save(creature) : creatureData;
            tag.put("creature", held == null ? new CompoundTag() : held);
        } else if (creature != null) {
            tag.putFloat("creatureHealth", creature.getHealth());
        }
        if (patient != null) {
            tag.putUUID("patient", patient);
        }
        ListTag traits = new ListTag();
        bodyTraits.forEach(trait -> traits.add(StringTag.valueOf(trait.id())));
        tag.put("bodyTraits", traits);
        tag.putFloat("bodyHealth", bodyHealth);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        AspectList storedBefore = stored;
        AspectList demandedBefore = demanded;
        VatMode modeBefore = mode;
        mode = VatMode.byNumber(tag.getByte("mode"));
        progress = tag.getInt("progress");
        stored = AspectList.load(tag.getList("stored", Tag.TAG_COMPOUND));
        demanded = AspectList.load(tag.getList("demanded", Tag.TAG_COMPOUND));
        if (tag.contains("items")) {
            items.deserializeNBT(tag.getCompound("items"));
        }
        if (tag.contains("creature")) {
            CompoundTag held = tag.getCompound("creature");
            creature = null;
            creatureData = held.isEmpty() ? null : held;
            unmade = false;
        } else if (creature() != null && tag.contains("creatureHealth")) {
            creature.setHealth(tag.getFloat("creatureHealth"));
        }
        patient = tag.hasUUID("patient") ? tag.getUUID("patient") : null;
        bodyTraits.clear();
        for (Tag name : tag.getList("bodyTraits", Tag.TAG_STRING)) {
            SelfTrait trait = SelfTrait.byId(name.getAsString());
            if (trait != null) {
                bodyTraits.add(trait);
            }
        }
        bodyHealth = tag.contains("bodyHealth") ? tag.getFloat("bodyHealth") : BODY_HEALTH;
        infusion = tag.contains("infusion") ? VatInfusion.load(tag.getCompound("infusion")) : null;
        if (level != null && level.isClientSide && mode == modeBefore) {
            show.essentiaCame(mode == VatMode.INFUSING ? less(demandedBefore, demanded) : less(stored, storedBefore));
        }
    }

    /** What the first list has more than the second. */
    private static AspectList less(AspectList more, AspectList than) {
        AspectList left = new AspectList();
        more.aspects().forEach(aspect -> left.add(aspect, more.get(aspect) - than.get(aspect)));
        return left;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return shown(true);
    }

    private CompoundTag shown(boolean withCreature) {
        CompoundTag tag = new CompoundTag();
        saveShown(tag, withCreature);
        if (withCreature) {
            tag.put("creature", CreatureData.shown(tag.getCompound("creature")));
        }
        if (infusion != null) {
            tag.put("infusion", infusion.saveShown());
        }
        return tag;
    }

    /** The creature goes out only when it became another; its health always does. */
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        boolean withCreature = creatureUnsent;
        creatureUnsent = false;
        return ClientboundBlockEntityDataPacket.create(this, vat -> ((VatBlockEntity) vat).shown(withCreature));
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        CompoundTag tag = packet.getTag();
        if (tag != null) {
            load(tag);
        }
    }

    /** The creature in the vat changed in more than its health. */
    void creatureChanged() {
        creatureUnsent = true;
        changed();
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.offset(-1, -VatShape.BASE, -1), worldPosition.offset(2, 2, 2));
    }

    /** One sample and a stack of nutrients. */
    private final class Slots extends ItemStackHandler {
        private Slots() {
            super(2);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == SAMPLE ? VatGrowth.isSample(stack) : stack.is(VatContent.NUTRIENT_MIX.get());
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    }
}
