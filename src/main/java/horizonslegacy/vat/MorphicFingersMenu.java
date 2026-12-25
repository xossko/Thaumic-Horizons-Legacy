package horizonslegacy.vat;

import horizonslegacy.recipe.SelfTrait;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import thaumiclegacy.api.ThaumicLegacyApi;
import thaumiclegacy.api.aspect.AspectList;
import thaumiclegacy.api.wand.ArcaneCraft;
import thaumiclegacy.api.wand.WandService;

/**
 * The arcane worktable that morphic fingers are, wherever their owner is: a grid, a place for a wand, and what the two make (Thaumic
 * Horizons' ContainerFingers).
 */
public class MorphicFingersMenu extends StackMenu {
    private static final int WAND = 1;
    /** The first of the grid's nine slots; the player's come after them. */
    public static final int GRID = 2;
    private final Player player;
    private final CraftingContainer grid = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer result = new ResultContainer();
    private final SimpleContainer wand = new SimpleContainer(1);
    @Nullable
    private ArcaneCraft arcane;

    MorphicFingersMenu(int window, Inventory inventory, FriendlyByteBuf opened) {
        this(window, inventory);
    }

    MorphicFingersMenu(int window, Inventory inventory) {
        super(VatContent.MORPHIC_FINGERS_MENU.get(), window);
        this.player = inventory.player;
        addSlot(new Made());
        addSlot(new Slot(wand, 0, 160, 24) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isWand(stack);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new Slot(grid, column + row * 3, 40 + column * 24, 40 + row * 24));
            }
        }
        wand.addListener(this::slotsChanged);
        addInventory(inventory, 16, 151, 209);
    }

    /** A wand or a sceptre: a staff is too long for the fingers. */
    private static boolean isWand(ItemStack stack) {
        WandService wands = ThaumicLegacyApi.wands();
        return wands.isWand(stack) && !wands.rod(stack).staff();
    }

    /** The arcane recipe in the grid, whether the wand can pay for it or not; null for none. */
    @Nullable
    public ItemStack arcaneResult() {
        return arcane == null ? null : arcane.result();
    }

    /** What the arcane recipe costs, in centivis before the wand's own discount; null for none. */
    @Nullable
    public AspectList arcanePrice() {
        return arcane == null ? null : arcane.centivis();
    }

    public ItemStack wand() {
        return wand.getItem(0);
    }

    /** Whether the wand can pay for the arcane recipe in the grid. */
    public boolean isPaid() {
        return arcane != null && isWand(wand()) && ThaumicLegacyApi.wands().spend(wand(), player, arcane.centivis(), true, true);
    }

    @Override
    public void slotsChanged(Container changed) {
        Optional<CraftingRecipe> plain = player.level().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, player.level());
        arcane = plain.isPresent() ? null : ThaumicLegacyApi.wands().arcaneCraft(player, grid);
        if (!(player instanceof ServerPlayer server)) {
            return;
        }
        ItemStack made = ItemStack.EMPTY;
        if (plain.isPresent()) {
            if (result.setRecipeUsed(server.level(), server, plain.get())) {
                made = plain.get().assemble(grid, server.level().registryAccess());
            }
        } else if (isPaid()) {
            made = arcane.result().copy();
        }
        result.setItem(0, made);
        // told at once: a client that shift-clicks must not go by the result of a grid that has changed
        setRemoteSlot(0, made);
        server.connection.send(new ClientboundContainerSetSlotPacket(containerId, incrementStateId(), 0, made));
    }

    @Override
    protected int firstInput() {
        return WAND;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index != 0) {
            return super.quickMoveStack(player, index);
        }
        Slot slot = slots.get(0);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack before = stack.copy();
        stack.getItem().onCraftedBy(stack, player.level(), player);
        if (!moveItemStackTo(stack, ownSlots(), slots.size(), true)) {
            return ItemStack.EMPTY;
        }
        slot.onQuickCraft(stack, before);
        if (stack.getCount() == before.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        if (!stack.isEmpty()) {
            player.drop(stack, false);
        }
        return before;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && (player.level().isClientSide || SelfInfusions.has(player, SelfTrait.MORPHIC_FINGERS));
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            clearContainer(player, grid);
            clearContainer(player, wand);
        }
    }

    /** What the grid makes; an arcane thing is paid for by the wand as it is taken. */
    private final class Made extends ResultSlot {
        private Made() {
            super(player, grid, result, 0, 160, 64);
        }

        @Override
        public void onTake(Player taker, ItemStack made) {
            ArcaneCraft craft = arcane;
            if (craft == null) {
                super.onTake(taker, made);
                return;
            }
            checkTakeAchievements(made);
            NonNullList<ItemStack> left = craft.recipe().getRemainingItems(grid);
            ThaumicLegacyApi.wands().spend(wand(), taker, craft.centivis(), true, false);
            for (int i = 0; i < grid.getContainerSize(); i++) {
                ItemStack rest = i < left.size() ? left.get(i) : ItemStack.EMPTY;
                grid.removeItem(i, 1);
                if (rest.isEmpty()) {
                    continue;
                }
                if (grid.getItem(i).isEmpty()) {
                    grid.setItem(i, rest);
                } else if (!taker.getInventory().add(rest)) {
                    taker.drop(rest, false);
                }
            }
        }
    }
}
