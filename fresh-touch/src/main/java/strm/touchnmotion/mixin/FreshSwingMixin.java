package strm.touchnmotion.mixin;

import local.freshplayer.FreshAnimation;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import strm.touchnmotion.FreshBridge;

/** Player Animator can sample the swing before the living renderer suppresses it.
 * Let the interaction animate the click while the base pose keeps breathing and walking. */
@Mixin(value = FreshAnimation.class, remap = false)
public abstract class FreshSwingMixin {
    @Redirect(method = "setupAnim(F)V", require = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;getAttackAnim(F)F"))
    private float freshTouchSwingProgress(AbstractClientPlayer player, float delta) {
        float progress = player.getAttackAnim(delta);
        return progress != 0 && FreshBridge.contactSwing(player) ? 0 : progress;
    }

    @Redirect(method = "setupAnim(F)V", require = 2, at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;swinging:Z"))
    private boolean freshTouchSwinging(AbstractClientPlayer player) {
        return player.swinging && !FreshBridge.contactSwing(player);
    }
}
