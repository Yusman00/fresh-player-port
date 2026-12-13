package strm.touchnmotion;

import java.util.*;
import java.util.function.Function;
import local.freshplayer.ClientAnimations;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import strm.touchnmotion.cape.CapeAndElytra;
import strm.touchnmotion.compat.*;
import strm.touchnmotion.footgrounding.compat.FootGrounding;
import strm.touchnmotion.internal.EMFCompatConfig;
import strm.touchnmotion.internal.EMFCompatCore;
import strm.touchnmotion.interaction.ContactReach;
import strm.touchnmotion.interaction.DrawnEntities;
import strm.touchnmotion.interaction.Effector;
import strm.touchnmotion.interaction.InteractionRuntime;
import strm.touchnmotion.lookat.LookAt;
import strm.touchnmotion.horsesync.ClientEventHandler;
import strm.touchnmotion.horsesync.HorseSync;
import strm.touchnmotion.horsesync.HorseSyncAnimationHook;
import strm.touchnmotion.stages.BodyStages;

public final class FreshBridge {
    private static int frame;
    private static boolean reported;
    public static void register() {
        EMFCompatConfig.init(FMLPaths.CONFIGDIR.get().resolve("fresh-touch.json").toFile());
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> frame=(frame+1)&0xffffff);
        ClientInit.run();
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> {ClientInit.tickEnd();ClientEventHandler.onClientTick();});
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.LevelEvent.Unload event) -> ClientInit.leftWorld());
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (RenderLivingEvent.Pre event) -> {if(event.getEntity() instanceof net.minecraft.world.entity.player.Player p) BodyStages.beforeRider(p,event.getPoseStack(),event.getPartialTick());});
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, (RenderLivingEvent.Post event) -> BodyStages.afterRider(event.getPoseStack()));
        HorseSync.registerHook();
    }
    public static float getFrameCounter() { return frame; }
    public static void clear() { CapeAndElytra.clear(); }

    public static void render(LivingEntity entity, float partial, Object model) {
        if (entity instanceof AbstractClientPlayer player && model instanceof PlayerModel<?> skin) {
        pose(player,skin,partial);
            keep(player,skin);
            return;
        }
        if (entity instanceof AbstractHorse horse && model instanceof strm.touchnmotion.mixin.HorseParts parts) HorseSyncAnimationHook.pose(horse,parts);
    }

    public static boolean blockReach(float reach, float limit, boolean retained) {
        // BlockUse 1.0.5 only uses 3.25 for a standing hand crank. Once gripped,
        // allow the handle's 7-pixel orbit in addition to the 11-pixel arm reach.
        if (retained && limit == 3.25f) limit += 7f / 11f;
        return ContactReach.accepts(reach, limit, retained);
    }

    public static boolean contactSwing(AbstractClientPlayer player) {
        UUID id = player.getUUID();
        if (player.isUsingItem() || EMFCompatCore.isLocalPlayerInFirstPerson(id)
                || !EMFCompatConfig.getBoolean("touchnmotion.enabled",true)) return false;
        if (InteractionRuntime.quietsSwing(id)) return true;
        return blockHand(id, Effector.RIGHT_ARM) != blockHand(id, Effector.LEFT_ARM);
    }

    private static boolean blockHand(UUID id, Effector arm) {
        String owner = InteractionRuntime.owner(id, arm);
        return ("ButtonPress".equals(owner) || "BlockUse".equals(owner))
                && !InteractionRuntime.releasing(id, arm, owner);
    }

    private static final Map<UUID,net.minecraft.client.model.geom.ModelPart[]> poses=new HashMap<>();
    private static final Map<UUID,Object> mainModels=new HashMap<>();
    public static void keep(AbstractClientPlayer player, PlayerModel<?> model) {
        mainModels.put(player.getUUID(),model);
        poses.put(player.getUUID(),new net.minecraft.client.model.geom.ModelPart[]{copy(model.head),copy(model.body),copy(model.rightArm),copy(model.leftArm),copy(model.rightLeg),copy(model.leftLeg)});
    }
    public static void armor(AbstractClientPlayer player, net.minecraft.client.model.HumanoidModel<?> model) {
        if(mainModels.get(player.getUUID())==model)return;
        var p=poses.get(player.getUUID()); if(p==null)return;
        net.minecraft.client.model.geom.ModelPart[] target={model.head,model.body,model.rightArm,model.leftArm,model.rightLeg,model.leftLeg};
        for(int i=0;i<target.length;i++) if(p[i]!=null) copyPose(p[i],target[i]);
    }
    private static net.minecraft.client.model.geom.ModelPart copy(net.minecraft.client.model.geom.ModelPart p) {
        var n=new net.minecraft.client.model.geom.ModelPart(List.of(),Map.of()); copyPose(p,n);return n;
    }
    private static void copyPose(net.minecraft.client.model.geom.ModelPart a, net.minecraft.client.model.geom.ModelPart b) {
        b.x=a.x;b.y=a.y;b.z=a.z;b.xRot=a.xRot;b.yRot=a.yRot;b.zRot=a.zRot;b.xScale=a.xScale;b.yScale=a.yScale;b.zScale=a.zScale;
    }

    public static void pose(AbstractClientPlayer player, PlayerModel<?> m, float partial) {
        if (!DrawnEntities.inWorld(player) || ClientAnimations.get(player,partial)==null || WholeBody.taken(player)
                || !EMFCompatConfig.getBoolean("touchnmotion.enabled",true)) return;
        UUID id=player.getUUID();
        Function<String, ModelPart> parts = key -> switch (key) {
            case "head" -> m.head;
            case "hat" -> m.hat;
            case "body" -> m.body;
            case "jacket" -> m.jacket;
            case "right_arm" -> m.rightArm;
            case "left_arm" -> m.leftArm;
            case "right_leg" -> m.rightLeg;
            case "left_leg" -> m.leftLeg;
            case "left_sleeve" -> m.leftSleeve;
            case "right_sleeve" -> m.rightSleeve;
            case "left_pants" -> m.leftPants;
            case "right_pants" -> m.rightPants;
            default -> null;
        };
        FootGrounding.recordAnimated(id,parts);
        var torso=CapeAndElytra.packTorso(parts);
        float previous=m.rightArm.xRot;
        if (WholeBody.seated(player)) LookAt.apply(id,parts);
        else {
            float[] before=ParCoolActivity.before(parts);
            TouchNMotionHook.applyAllParts(id,parts,true,true);
            PackStates.publish(id);
            if (before!=null) ParCoolActivity.after(player,parts,before);
        }
        CapeAndElytra.follow(id,parts,true,torso);
        m.hat.copyFrom(m.head); m.jacket.copyFrom(m.body);
        m.leftSleeve.copyFrom(m.leftArm); m.rightSleeve.copyFrom(m.rightArm);
        m.leftPants.copyFrom(m.leftLeg); m.rightPants.copyFrom(m.rightLeg);
        if (!reported && "WallHand".equals(InteractionRuntime.owner(id,Effector.RIGHT_ARM))
                && InteractionRuntime.weight(id,Effector.RIGHT_ARM)>0.8f && Math.abs(previous-m.rightArm.xRot)>0.01f) {
            reported=true;
            com.mojang.logging.LogUtils.getLogger().debug("Fresh Touch WallHand rotation {} -> {}",previous,m.rightArm.xRot);
        }
    }
}
