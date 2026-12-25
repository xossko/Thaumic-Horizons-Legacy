package horizonslegacy.compat.jade;

import horizonslegacy.HorizonsLegacy;
import horizonslegacy.compat.Looks;
import horizonslegacy.construct.DynamoBlockEntity;
import horizonslegacy.core.MachineBlock;
import horizonslegacy.focus.FocusContent;
import horizonslegacy.planar.KeystoneReceptacleBlockEntity;
import horizonslegacy.planar.PlanarVortexBlockEntity;
import horizonslegacy.planar.RecombinatorBlockEntity;
import horizonslegacy.planar.TransductionAmplifierBlockEntity;
import horizonslegacy.planar.VortexAttenuatorBlockEntity;
import horizonslegacy.soul.InspiratronBlockEntity;
import horizonslegacy.soul.SoulBeaconBlockEntity;
import horizonslegacy.soul.SoulContent;
import horizonslegacy.soul.SoulSieveBlockEntity;
import horizonslegacy.soul.SoulforgeBlockEntity;
import horizonslegacy.vat.SeroconverterBlockEntity;
import horizonslegacy.vat.VatBlockEntity;
import horizonslegacy.vat.VatPartBlockEntity;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade finds this by its annotation. The server writes the lines of {@link Looks}, the client shows them. */
@WailaPlugin
public final class HorizonsJade implements IWailaPlugin {
    private static final String LINES = HorizonsLegacy.MODID + ":lines";

    @Override
    public void register(IWailaCommonRegistration registration) {
        for (Class<? extends BlockEntity> kind : List.of(VatBlockEntity.class, VatPartBlockEntity.class, SeroconverterBlockEntity.class, SoulSieveBlockEntity.class,
                InspiratronBlockEntity.class, SoulforgeBlockEntity.class, SoulBeaconBlockEntity.class, PlanarVortexBlockEntity.class, VortexAttenuatorBlockEntity.class,
                TransductionAmplifierBlockEntity.class, RecombinatorBlockEntity.class, KeystoneReceptacleBlockEntity.class, DynamoBlockEntity.class)) {
            registration.registerBlockDataProvider(OfBlock.INSTANCE, kind);
        }
        registration.registerEntityDataProvider(OfCreature.INSTANCE, LivingEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(OfBlock.INSTANCE, MachineBlock.class);
        registration.registerEntityComponent(OfCreature.INSTANCE, LivingEntity.class);
        registration.usePickedResult(SoulContent.SOUL_JAR.get());
        registration.hideTarget(FocusContent.LIGHT_ORB.get());
        registration.hideTarget(FocusContent.SOLAR_LIGHT_ORB.get());
        registration.hideTarget(FocusContent.EVANESCENT.get());
    }

    private static void write(CompoundTag data, List<Component> lines) {
        if (!lines.isEmpty()) {
            ListTag list = new ListTag();
            lines.forEach(line -> list.add(StringTag.valueOf(Component.Serializer.toJson(line))));
            data.put(LINES, list);
        }
    }

    private static void show(ITooltip tooltip, Accessor<?> accessor) {
        for (Tag line : accessor.getServerData().getList(LINES, Tag.TAG_STRING)) {
            Component read = Component.Serializer.fromJson(line.getAsString());
            if (read != null) {
                tooltip.add(read);
            }
        }
    }

    /** What a block says. */
    enum OfBlock implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return HorizonsLegacy.id("blocks");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getLevel() instanceof ServerLevel level && accessor.getBlockEntity() != null) {
                write(data, Looks.of(accessor.getPlayer(), level, accessor.getBlockEntity()));
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            show(tooltip, accessor);
        }
    }

    /** What a creature says. */
    enum OfCreature implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return HorizonsLegacy.id("creatures");
        }

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            write(data, Looks.of(accessor.getPlayer(), accessor.getEntity()));
        }

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            show(tooltip, accessor);
        }
    }
}
