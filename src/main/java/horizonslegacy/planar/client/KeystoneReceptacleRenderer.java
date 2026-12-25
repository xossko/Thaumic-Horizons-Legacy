package horizonslegacy.planar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import horizonslegacy.planar.KeystoneReceptacleBlockEntity;
import horizonslegacy.planar.PlanarKeystoneItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemStack;

/** The keystone in the receptacle, in the colour of its plane (Thaumic Horizons' TileSlotRender). */
final class KeystoneReceptacleRenderer implements BlockEntityRenderer<KeystoneReceptacleBlockEntity> {
    @Override
    public void render(KeystoneReceptacleBlockEntity receptacle, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack keystone = receptacle.keystone();
        if (!keystone.isEmpty()) {
            PartModels.solid(pose, buffers, PartModels.KEYSTONE, PlanarKeystoneItem.colour(keystone), light, overlay);
        }
    }
}
