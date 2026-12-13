package local.freshplayer.mixin;

import local.freshplayer.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidLegScaleMixin {
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;
    @Unique private float freshRightOriginal, freshLeftOriginal, freshRightApplied, freshLeftApplied;
    @Unique private boolean freshScaled;
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",at=@At("HEAD"))
    private void restoreScale(LivingEntity entity,float swing,float speed,float age,float yaw,float pitch,CallbackInfo ci) {
        if(!freshScaled) return;
        if(rightLeg.yScale==freshRightApplied) rightLeg.yScale=freshRightOriginal;
        if(leftLeg.yScale==freshLeftApplied) leftLeg.yScale=freshLeftOriginal;
        freshScaled=false;
    }
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",at=@At("TAIL"))
    private void stretchLegs(LivingEntity entity,float swing,float speed,float age,float yaw,float pitch,CallbackInfo ci) {
        // The private vanilla pose sampler must remain free of custom transforms.
        if(!((Object)this instanceof net.minecraft.client.model.PlayerModel) || !FreshPlayerPort.LEG_SCALE.get()) return;
        if(age<entity.tickCount || age>entity.tickCount+1) return;
        FreshAnimation fresh=ClientAnimations.get(entity,age-entity.tickCount);
        if(fresh==null || !ClientAnimations.ownsTorso((AbstractClientPlayer)entity,fresh,age-entity.tickCount)) return;
        freshRightOriginal=rightLeg.yScale; freshLeftOriginal=leftLeg.yScale;
        float strength=FreshPlayerPort.STRENGTH.get().floatValue();
        freshRightApplied=rightLeg.yScale*=1+(fresh.value("right_leg.sy")-1)*strength;
        freshLeftApplied=leftLeg.yScale*=1+(fresh.value("left_leg.sy")-1)*strength;
        freshScaled=true;
    }
}
