package local.freshplayer;

import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public final class ClientAnimations {
    private static final ResourceLocation KEY = ResourceLocation.fromNamespaceAndPath(FreshPlayerPort.ID,"fresh");
    public static FreshAnimation get(LivingEntity entity, float delta) {
        if (!(entity instanceof AbstractClientPlayer player)) return null;
        var anim = PlayerAnimationAccess.getPlayerAssociatedData(player).get(KEY);
        if (!(anim instanceof FreshAnimation fresh) || !fresh.isActive()) return null;
        fresh.setupAnim(delta);
        return fresh;
    }
    /** Auxiliary animation yields when another layer controls the torso. */
    public static boolean ownsTorso(AbstractClientPlayer player, FreshAnimation fresh, float delta) {
        Vec3f base = fresh.get3DTransform("torso", TransformType.ROTATION,delta,Vec3f.ZERO);
        Vec3f combined = PlayerAnimationAccess.getPlayerAnimLayer(player).get3DTransform("torso",TransformType.ROTATION,delta,Vec3f.ZERO);
        return Math.abs(base.getX()-combined.getX())+Math.abs(base.getY()-combined.getY())+Math.abs(base.getZ()-combined.getZ())<0.001;
    }
    private ClientAnimations() { }
}
