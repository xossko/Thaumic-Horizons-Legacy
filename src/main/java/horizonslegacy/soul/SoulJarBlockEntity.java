package horizonslegacy.soul;

import horizonslegacy.vat.CreatureData;
import horizonslegacy.vat.CreatureJar;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumiclegacy.api.wand.WandTarget;

/**
 * What a soul jar holds: a creature or a soul, under the names {@link CreatureJar} gives them. A wand lets a creature out
 * (Thaumic Horizons' TileSoulJar).
 */
public class SoulJarBlockEntity extends SyncedBlockEntity implements WandTarget {
    private static final List<String> KEYS = List.of(CreatureJar.CREATURE, CreatureJar.SOUL);

    private CompoundTag contents = new CompoundTag();

    public SoulJarBlockEntity(BlockPos pos, BlockState state) {
        super(SoulContent.SOUL_JAR_ENTITY.get(), pos, state);
    }

    public boolean holdsCreature() {
        return contents.contains(CreatureJar.CREATURE, Tag.TAG_COMPOUND);
    }

    public boolean holdsSoul() {
        return contents.contains(CreatureJar.SOUL, Tag.TAG_COMPOUND);
    }

    /** The creature's data, the same object until the jar's contents change; empty with no creature in it. */
    public CompoundTag creature() {
        return contents.getCompound(CreatureJar.CREATURE);
    }

    /** The jar as an item, with what it holds. */
    public ItemStack asItem() {
        ItemStack jar = new ItemStack(SoulContent.SOUL_JAR.get());
        if (!contents.isEmpty()) {
            BlockItem.setBlockEntityData(jar, getType(), contents.copy());
        }
        return jar;
    }

    // ---- letting out ----

    @Override
    public InteractionResult onWand(UseOnContext context) {
        if (!holdsCreature()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        if (level instanceof ServerLevel server) {
            LivingEntity creature = CreatureData.create(creature(), server);
            if (creature == null || !release(server, creature, context.getPlayer())) {
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Puts the creature in the place of the jar; when the world does not take it, it stays in the jar. */
    private boolean release(ServerLevel level, LivingEntity creature, @Nullable Player player) {
        BlockPos pos = worldPosition;
        if (level.getEntity(creature.getUUID()) != null) {
            creature.setUUID(Mth.createInsecureUUID(level.random)); // a copy of a jar holds another of its like
        }
        creature.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, player == null ? 0f : player.getYRot() + 180f, 0f);
        creature.setYHeadRot(creature.getYRot());
        creature.setDeltaMovement(Vec3.ZERO);
        creature.resetFallDistance();
        if (player != null && creature instanceof TamableAnimal pet && !pet.isTame() && pet.getOwnerUUID() == null) {
            pet.tame(player);
        }
        if (!level.addFreshEntity(creature)) {
            return false;
        }
        contents = new CompoundTag();
        level.destroyBlock(pos, false, player);
        return true;
    }

    // ---- data ----

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.merge(contents.copy());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        contents = new CompoundTag();
        for (String key : KEYS) {
            if (tag.contains(key, Tag.TAG_COMPOUND)) {
                contents.put(key, tag.getCompound(key).copy());
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag shown = contents.copy();
        if (holdsCreature()) {
            shown.put(CreatureJar.CREATURE, CreatureData.shown(creature()));
        }
        return shown;
    }
}
