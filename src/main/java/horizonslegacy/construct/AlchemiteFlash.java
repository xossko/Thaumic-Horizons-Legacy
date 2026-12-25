package horizonslegacy.construct;

import horizonslegacy.construct.client.ConstructEffects;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

/** Tells the clients near by where alchemite went off and which blocks came apart there. */
public record AlchemiteFlash(Vec3 centre, List<BlockPos> blocks) {
    private static final int MOST = 2048;

    static AlchemiteFlash of(Vec3 centre, List<BlockPos> blocks) {
        return new AlchemiteFlash(centre, blocks.subList(0, Math.min(blocks.size(), MOST)));
    }

    void write(FriendlyByteBuf out) {
        out.writeDouble(centre.x);
        out.writeDouble(centre.y);
        out.writeDouble(centre.z);
        BlockPos middle = BlockPos.containing(centre);
        out.writeVarInt(blocks.size());
        for (BlockPos pos : blocks) { // none is farther off than a byte tells
            out.writeByte(pos.getX() - middle.getX());
            out.writeByte(pos.getY() - middle.getY());
            out.writeByte(pos.getZ() - middle.getZ());
        }
    }

    static AlchemiteFlash read(FriendlyByteBuf in) {
        Vec3 centre = new Vec3(in.readDouble(), in.readDouble(), in.readDouble());
        BlockPos middle = BlockPos.containing(centre);
        int count = Math.min(in.readVarInt(), MOST);
        List<BlockPos> blocks = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            blocks.add(middle.offset(in.readByte(), in.readByte(), in.readByte()));
        }
        return new AlchemiteFlash(centre, blocks);
    }

    void receive() {
        ConstructEffects.flash(this);
    }
}
