package local.freshplayer.mixin;

import local.freshplayer.*;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ElytraModel.class)
public abstract class ElytraModelMixin {
    @Shadow @Final private ModelPart rightWing;
    @Shadow @Final private ModelPart leftWing;
    @Unique private float freshRightX, freshLeftX, freshRightZ, freshLeftZ;
    @Unique private boolean freshModified;
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",at=@At("HEAD"))
    private void restoreWingPositions(LivingEntity entity,float swing,float speed,float age,float yaw,float pitch,CallbackInfo ci) {
        if(freshModified) { rightWing.x=freshRightX; leftWing.x=freshLeftX; rightWing.z=freshRightZ; leftWing.z=freshLeftZ; freshModified=false; }
    }
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at=@At("TAIL"))
    private void freshWings(LivingEntity entity,float swing,float speed,float age,float yaw,float pitch,CallbackInfo ci) {
        if (!FreshPlayerPort.ELYTRA.get()) return;
        FreshAnimation fresh=ClientAnimations.get(entity,age-entity.tickCount);
        if(fresh==null || !ClientAnimations.ownsTorso((AbstractClientPlayer)entity,fresh,age-entity.tickCount)) return;
        freshRightX=rightWing.x; freshLeftX=leftWing.x; freshRightZ=rightWing.z; freshLeftZ=leftWing.z; freshModified=true;
        fresh.animateWings(rightWing,leftWing);
    }
}
