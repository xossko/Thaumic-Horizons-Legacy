package horizonslegacy.core;

import horizonslegacy.HorizonsLegacy;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** The deferred registers of one area of the mod, with short ways to fill them. */
public final class AreaRegister {
    public final DeferredRegister<Block> blocks = register(Registries.BLOCK);
    public final DeferredRegister<Item> items = register(Registries.ITEM);
    public final DeferredRegister<BlockEntityType<?>> blockEntities = register(Registries.BLOCK_ENTITY_TYPE);
    public final DeferredRegister<EntityType<?>> entities = register(Registries.ENTITY_TYPE);
    public final DeferredRegister<MenuType<?>> menus = register(Registries.MENU);
    public final DeferredRegister<SoundEvent> sounds = register(Registries.SOUND_EVENT);
    public final DeferredRegister<MobEffect> effects = register(Registries.MOB_EFFECT);
    public final DeferredRegister<ParticleType<?>> particles = register(Registries.PARTICLE_TYPE);

    private static <T> DeferredRegister<T> register(net.minecraft.resources.ResourceKey<net.minecraft.core.Registry<T>> registry) {
        return DeferredRegister.create(registry, HorizonsLegacy.MODID);
    }

    public void register(IEventBus modBus) {
        blocks.register(modBus);
        items.register(modBus);
        blockEntities.register(modBus);
        entities.register(modBus);
        menus.register(modBus);
        sounds.register(modBus);
        effects.register(modBus);
        particles.register(modBus);
    }

    /** A block with its item. */
    public <T extends Block> RegistryObject<T> block(String id, Supplier<T> block) {
        return block(id, block, new Item.Properties());
    }

    /** A block with its item of these properties. */
    public <T extends Block> RegistryObject<T> block(String id, Supplier<T> block, Item.Properties item) {
        RegistryObject<T> made = blocks.register(id, block);
        items.register(id, () -> new BlockItem(made.get(), item));
        return made;
    }

    /** A block without an item. */
    public <T extends Block> RegistryObject<T> bareBlock(String id, Supplier<T> block) {
        return blocks.register(id, block);
    }

    @SafeVarargs
    public final <T extends BlockEntity> RegistryObject<BlockEntityType<T>> blockEntity(String id, BlockEntityType.BlockEntitySupplier<T> maker,
            Supplier<? extends Block>... hosts) {
        return blockEntities.register(id, () -> {
            Block[] blocks = new Block[hosts.length];
            for (int i = 0; i < hosts.length; i++) {
                blocks[i] = hosts[i].get();
            }
            return BlockEntityType.Builder.of(maker, blocks).build(null);
        });
    }

    public <T extends Entity> RegistryObject<EntityType<T>> entity(String id, Supplier<EntityType.Builder<T>> builder) {
        return entities.register(id, () -> builder.get().build(HorizonsLegacy.MODID + ":" + id));
    }

    /** The spawn egg of a creature: its shell's colour and its spots' colour. */
    public RegistryObject<Item> spawnEgg(RegistryObject<? extends EntityType<? extends Mob>> creature, int shell, int spots) {
        return items.register(creature.getId().getPath() + "_spawn_egg", () -> new ForgeSpawnEggItem(creature, shell, spots, new Item.Properties()));
    }

    /** What a client's menu is made of: the window's number, the inventory and what the server wrote as it opened it. */
    public interface MenuMaker<T extends AbstractContainerMenu> {
        T make(int window, Inventory inventory, FriendlyByteBuf opened);
    }

    public <T extends AbstractContainerMenu> RegistryObject<MenuType<T>> menu(String id, MenuMaker<T> maker) {
        return menus.register(id, () -> IForgeMenuType.create(maker::make));
    }

    public RegistryObject<SoundEvent> sound(String id) {
        return sounds.register(id, () -> SoundEvent.createVariableRangeEvent(HorizonsLegacy.id(id)));
    }
}
