package horizonslegacy.vat;

import horizonslegacy.core.Effects;
import horizonslegacy.recipe.CreatureInfusionRecipe;
import horizonslegacy.recipe.CreatureTrait;
import horizonslegacy.recipe.SelfTrait;
import horizonslegacy.recipe.VatRecipes;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** For creative play: an infusion without a vat, as often as one likes (Thaumic Horizons' ItemInfusionCheat and ItemInfusionSelfCheat). */
public final class InfusionItem {
    private InfusionItem() {
    }

    private static void burst(LivingEntity infused) {
        Effects.burst(infused.level(), infused.getEyePosition(), 1f);
    }

    /** Infuses the creature it is used on. */
    public static class OfCreature extends SteadyItem implements CreatureTool {
        private final CreatureTrait trait;

        public OfCreature(Properties properties, CreatureTrait trait) {
            super(properties);
            this.trait = trait;
        }

        @Override
        public void useOn(ItemStack stack, Player player, LivingEntity creature) {
            if (player.level().isClientSide || !VatInfusion.mayInfuse(creature) || !VatInfusion.suits(creature, trait)
                    || !CreatureInfusions.add(creature, trait, player.getUUID())) {
                return;
            }
            for (CreatureInfusionRecipe recipe : player.level().getRecipeManager().getAllRecipesFor(VatRecipes.creatureInfusion())) {
                if (recipe.trait() == trait) {
                    CreatureInfusions.of(creature).addCosts(recipe.aspects());
                    break;
                }
            }
            if (creature instanceof Mob mob) {
                mob.setPersistenceRequired();
            }
            burst(creature);
        }
    }

    /** Infuses whoever uses it. */
    public static class OfSelf extends SteadyItem {
        private final SelfTrait trait;

        public OfSelf(Properties properties, SelfTrait trait) {
            super(properties);
            this.trait = trait;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer server && SelfInfusions.add(server, List.of(trait))) {
                burst(player);
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
    }
}
