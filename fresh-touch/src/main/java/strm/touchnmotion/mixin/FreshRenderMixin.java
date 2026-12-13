package strm.touchnmotion.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import strm.touchnmotion.FreshBridge;
import strm.touchnmotion.horsesync.HorseSyncAnimationHook;

@Mixin(LivingEntityRenderer.class)
public abstract class FreshRenderMixin {
    @Inject(method="render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V",shift=At.Shift.AFTER))
    private void freshTouchPose(LivingEntity entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffer, int light, CallbackInfo ci) {
        Object model=((LivingEntityRenderer<?,?>)(Object)this).getModel();
        if (entity instanceof AbstractClientPlayer player && model instanceof PlayerModel<?> skin) {
            FreshBridge.pose(player,skin,partial);
        }
        if (entity instanceof AbstractHorse horse && model instanceof HorseParts parts) HorseSyncAnimationHook.pose(horse,parts);
    }
}
