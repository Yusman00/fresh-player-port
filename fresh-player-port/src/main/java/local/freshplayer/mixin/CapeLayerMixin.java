package local.freshplayer.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import local.freshplayer.*;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin extends RenderLayer<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> {
    protected CapeLayerMixin(RenderLayerParent<AbstractClientPlayer,PlayerModel<AbstractClientPlayer>> parent) { super(parent); }
    @Inject(method="render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V",at=@At("HEAD"),cancellable=true)
    private void freshCape(PoseStack pose,MultiBufferSource buffers,int light,AbstractClientPlayer player,float swing,float speed,float delta,float age,float yaw,float pitch,CallbackInfo ci) {
        if(!FreshPlayerPort.CAPE.get() || FreshPlayerPort.STRENGTH.get()<0.999) return;
        if(player.isInvisible() || !player.isModelPartShown(PlayerModelPart.CAPE) || player.getCloakTextureLocation()==null || player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) return;
        FreshAnimation fresh=ClientAnimations.get(player,delta);
        if(fresh==null || !ClientAnimations.ownsTorso(player,fresh,delta)) return;
        pose.pushPose();
        pose.translate(fresh.value("var.body_tx")/16.0, (fresh.value("var.body_ty")+0.2)/16.0, (fresh.value("var.body_tz")+2)/16.0);
        pose.mulPose(Axis.YP.rotation((float)Math.PI));
        pose.mulPose(Axis.ZP.rotation(fresh.value("cloak2.rz")));
        pose.mulPose(Axis.YP.rotation(fresh.value("cloak2.ry")));
        pose.mulPose(Axis.XP.rotation(fresh.value("cloak2.rx")));
        var cloak=((PlayerModelAccessor)getParentModel()).freshPlayerCloak();
        var original=cloak.storePose();
        cloak.setPos(0,0,0); cloak.setRotation(0,0,0);
        getParentModel().renderCloak(pose,buffers.getBuffer(RenderType.entitySolid(player.getCloakTextureLocation())),light,OverlayTexture.NO_OVERLAY);
        cloak.x=original.x; cloak.y=original.y; cloak.z=original.z;
        cloak.xRot=original.xRot; cloak.yRot=original.yRot; cloak.zRot=original.zRot;
        pose.popPose();
        ci.cancel();
    }
}
