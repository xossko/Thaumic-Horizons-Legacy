package horizonslegacy.vat.client;

import horizonslegacy.vat.InjectionItem;
import horizonslegacy.vat.VatContent;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** How the area's items are drawn where a model alone does not do. */
public final class VatItemLooks {
    private VatItemLooks() {
    }

    public static void injector(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Nullable
            private InjectorItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new InjectorItemRenderer();
                }
                return renderer;
            }
        });
    }

    /** Blood shows its colour through the glass. */
    static void colours(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 0 ? InjectionItem.colour(stack) : -1, VatContent.INJECTION.get(), VatContent.BLAST_PHIAL.get(),
                VatContent.BLOOD_SYRINGE.get(), VatContent.BLOOD_PHIAL.get(), VatContent.BLOOD_SAMPLE.get());
    }
}
