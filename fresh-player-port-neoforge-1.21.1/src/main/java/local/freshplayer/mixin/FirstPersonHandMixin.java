package local.freshplayer.mixin;

import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import local.freshplayer.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class FirstPersonHandMixin {
    @Inject(method="renderHand",at=@At(value="INVOKE",target="Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V",ordinal=0))
    private void freshHand(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer player,ModelPart arm,ModelPart sleeve,CallbackInfo ci) {
        if(!FreshPlayerPort.FIRST_PERSON.get() || FirstPersonMode.isFirstPersonPass()) return;
        if(PlayerAnimationAccess.getPlayerAnimLayer(player).getFirstPersonMode(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false))!=FirstPersonMode.NONE) return;
        var renderer=(PlayerRenderer)(Object)this;
        boolean right=arm==renderer.getModel().rightArm;
        var stack=(right==(player.getMainArm()==HumanoidArm.RIGHT))?player.getMainHandItem():player.getOffhandItem();
        if(!stack.isEmpty() && !stack.is(Items.FILLED_MAP)) return;
        FreshAnimation fresh=ClientAnimations.get(player,Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        if(fresh==null) return;
        String prefix=right?"var.fp_rarm":"var.fp_larm";
        float strength=FreshPlayerPort.STRENGTH.get().floatValue();
        arm.xRot+=fresh.value(prefix+"rx")*strength;
        arm.yRot+=fresh.value(prefix+"ry")*strength;
        arm.zRot+=fresh.value(prefix+"rz")*strength;
        arm.x+=(fresh.value(prefix+"tx")-(right?-5:5))*strength;
        arm.y+=(fresh.value(prefix+"ty")-2)*strength;
        arm.z+=fresh.value(prefix+"tz")*strength;
        // Vanilla hand renderer resets X rotation on the sleeve; mirror explicitly.
        sleeve.copyFrom(arm);
    }
    @Inject(method="renderHand",at=@At(value="INVOKE",target="Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V",ordinal=1))
    private void freshSleeve(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer player,ModelPart arm,ModelPart sleeve,CallbackInfo ci) {
        if(FreshPlayerPort.FIRST_PERSON.get()) sleeve.xRot=arm.xRot;
    }
}
