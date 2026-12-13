package local.freshplayer;

import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import java.util.List;
import java.util.Locale;

/** Per-player state. Only public Player Animator APIs are used. */
public final class FreshAnimation implements IAnimation {
    private final AbstractClientPlayer player;
    private final AnimationProgram program;
    private final double[] state;
    private HumanoidModel<AbstractClientPlayer> vanilla;
    private double lastTime = Double.NaN, yaw, oldWrappedYaw;
    private int frame;
    private float wingRightX, wingRightY, wingRightZ, wingLeftX, wingLeftY, wingLeftZ;
    private boolean protectRight, protectLeft;
    private float protectionRight, protectionLeft;

    public FreshAnimation(AbstractClientPlayer player, AnimationProgram program) {
        this.player = player; this.program = program; this.state = program.createState();
    }

    @Override public boolean isActive() {
        return FreshPlayerPort.ENABLED.get() && FreshPlayerPort.STRENGTH.get() > 0
                && player.isAlive() && !player.isSpectator()
                && (FreshPlayerPort.REMOTE_PLAYERS.get() || player == Minecraft.getInstance().player);
    }

    @Override public FirstPersonMode getFirstPersonMode(float delta) { return FirstPersonMode.NONE; }

    @Override public void setupAnim(float delta) {
        if (!isActive()) return;
        delta = Mth.clamp(delta,0,1);
        double now = player.tickCount + (double) delta;
        if (now == lastTime || (now < lastTime && lastTime-now < 1)) return; // Multiple render passes must not advance state twice.
        double dt = Double.isNaN(lastTime) ? 0.05 : (now - lastTime) / 20;
        if (dt < 0 || dt > 0.5) {
            java.util.Arrays.fill(state, 0); dt = 0.05; frame = 0;
            protectionRight = protectionLeft = 0;
        }
        if (Minecraft.getInstance().isPaused()) dt = 0;
        lastTime = now;

        if (vanilla == null) vanilla = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER));
        for (ModelPart part : List.of(vanilla.head, vanilla.hat, vanilla.body, vanilla.rightArm, vanilla.leftArm, vanilla.rightLeg, vanilla.leftLeg)) part.resetPose();
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        if (renderer instanceof PlayerRenderer pr) {
            vanilla.rightArmPose = pr.getModel().rightArmPose;
            vanilla.leftArmPose = pr.getModel().leftArmPose;
        }
        vanilla.crouching = player.isCrouching();
        vanilla.riding = player.isPassenger() && player.getVehicle() != null && player.getVehicle().shouldRiderSit();
        vanilla.attackTime = player.getAttackAnim(delta);
        float pitch = Mth.lerp(delta, player.xRotO, player.getXRot());
        float bodyYaw = Mth.rotLerp(delta, player.yBodyRotO, player.yBodyRot);
        float headYaw = Mth.wrapDegrees(Mth.rotLerp(delta, player.yHeadRotO, player.yHeadRot) - bodyYaw);
        float speed = Math.max(0, player.walkAnimation.speed(delta));
        float swing = player.walkAnimation.position(delta);
        vanilla.prepareMobModel(player, swing, speed, delta);
        vanilla.setupAnim(player, swing, speed, (float)now, headYaw, pitch);

        seedPart("head", vanilla.head); seedPart("body", vanilla.body);
        seedPart("right_arm", vanilla.rightArm); seedPart("left_arm", vanilla.leftArm);
        seedPart("right_leg", vanilla.rightLeg); seedPart("left_leg", vanilla.leftLeg);
        set("age", now); set("frame_time", dt); set("frame_counter", ++frame);
        set("is_paused", dt == 0); set("id", player.getUUID().hashCode());
        set("limb_swing", swing); set("limb_speed", Math.min(speed, 1.5));
        set("head_pitch", pitch); set("head_yaw", headYaw);
        double wrappedYaw = Math.toRadians(bodyYaw);
        if (frame == 1) yaw = wrappedYaw;
        else yaw += Expression.wrap(wrappedYaw - oldWrappedYaw);
        oldWrappedYaw = wrappedYaw;
        set("rot_y", yaw); set("rot_x", Math.toRadians(pitch));
        double py = Mth.lerp(delta, player.yo, player.getY());
        set("pos_y", py);
        if (frame == 1) {
            set("var.pre_posy", py); set("var.verti_drag", py);
            set("var.pre_roty", yaw); set("var.yaw_drag", yaw);
            set("var.pitch_drag", Math.toRadians(pitch));
            set("var.t_land", 1); set("var.t_jump", 1); set("var.t_Rjump", 1); set("var.t_Ljump", 1);
        }

        Vec3 motion = new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo);
        double forward = -Math.sin(wrappedYaw) * motion.x + Math.cos(wrappedYaw) * motion.z;
        double sideways = Math.cos(wrappedYaw) * motion.x + Math.sin(wrappedYaw) * motion.z;
        double length = Math.max(0.001, Math.sqrt(forward*forward + sideways*sideways));
        // Remote input fields are not synchronized; infer direction from movement.
        set("move_forward", motion.horizontalDistanceSqr() > 1e-6 ? forward / length : 0);
        set("move_strafing", motion.horizontalDistanceSqr() > 1e-6 ? sideways / length : 0);
        boolean jumping = player instanceof LocalPlayer lp ? lp.input.jumping : motion.y > 0.01;
        set("is_jumping", jumping); set("is_on_ground", player.onGround());
        set("is_riding", vanilla.riding); set("is_gliding", player.isFallFlying());
        set("is_swimming", player.isSwimming()); set("is_crawling", player.getPose() == Pose.SWIMMING && !player.isInWater());
        set("is_climbing", player.onClimbable()); set("is_sprinting", player.isSprinting());
        set("is_sneaking", player.isCrouching()); set("is_in_water", player.isInWater());
        set("is_in_lava", player.isInLava()); set("is_hurt", player.hurtTime > 0);
        set("fluid_depth_up", player.getFluidHeight(FluidTags.WATER) > 1 ? 2.1 : player.getFluidHeight(FluidTags.WATER));
        set("is_in_gui", false); set("is_first_person_hand", false); set("rule_index", 0);
        set("is_right_handed", player.getMainArm() == HumanoidArm.RIGHT);
        set("is_using_item", player.isUsingItem()); set("is_blocking", player.isBlocking());
        set("swing_progress", player.getAttackAnim(delta));
        HumanoidArm activeArm = player.getUsedItemHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        HumanoidArm swingArm = player.swingingArm == InteractionHand.OFF_HAND ? player.getMainArm().getOpposite() : player.getMainArm();
        set("is_swinging_right_arm", player.isUsingItem() ? activeArm == HumanoidArm.RIGHT : player.swinging && swingArm == HumanoidArm.RIGHT);
        set("is_swinging_left_arm", player.isUsingItem() ? activeArm == HumanoidArm.LEFT : player.swinging && swingArm == HumanoidArm.LEFT);
        ItemStack right = player.getMainArm() == HumanoidArm.RIGHT ? player.getMainHandItem() : player.getOffhandItem();
        ItemStack left = player.getMainArm() == HumanoidArm.LEFT ? player.getMainHandItem() : player.getOffhandItem();
        set("is_holding_item_right", !right.isEmpty()); set("is_holding_item_left", !left.isEmpty());
        seedWing("right_wing", wingRightX, wingRightY, wingRightZ);
        seedWing("left_wing", wingLeftX, wingLeftY, wingLeftZ);
        for (String symbol : program.symbols()) if (symbol.startsWith("nbt:")) set(symbol, nbt(symbol));

        boolean twoHanded = vanilla.rightArmPose.isTwoHanded() || vanilla.leftArmPose.isTwoHanded();
        boolean charged = CrossbowItem.isCharged(right) || CrossbowItem.isCharged(left);
        protectRight = (player.isUsingItem() && (twoHanded || activeArm == HumanoidArm.RIGHT)) || charged;
        protectLeft = (player.isUsingItem() && (twoHanded || activeArm == HumanoidArm.LEFT)) || charged;
        float blend = (float)Math.min(1, dt * 16);
        protectionRight += ((protectRight ? 1 : 0) - protectionRight) * blend;
        protectionLeft += ((protectLeft ? 1 : 0) - protectionLeft) * blend;
        program.evaluate(state);
    }

    private boolean nbt(String key) {
        String query = key.substring(4);
        if (query.startsWith("SleepingX,")) return player.isSleeping();
        if (query.startsWith("abilities.flying,")) return player.getAbilities().flying == query.endsWith(",1");
        ItemStack stack = query.startsWith("SelectedItem.id,") ? player.getMainHandItem() : player.getOffhandItem();
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().toLowerCase(Locale.ROOT);
        if (query.contains("shield")) return id.contains("shield");
        if (query.contains("spear")) return id.contains("spear");
        if (query.contains("filled_map")) return id.contains("filled_map");
        throw new IllegalStateException("Unmapped pack NBT input: " + key);
    }

    private void seedPart(String name, ModelPart p) {
        set(name+".rx",p.xRot); set(name+".ry",p.yRot); set(name+".rz",p.zRot);
        set(name+".tx",p.x); set(name+".ty",p.y); set(name+".tz",p.z);
        set(name+".sx",1); set(name+".sy",1); set(name+".sz",1);
    }
    private void seedWing(String name, float x, float y, float z) {
        set(name+".rx",x); set(name+".ry",y); set(name+".rz",z);
    }
    public void animateWings(ModelPart right, ModelPart left) {
        float strength=FreshPlayerPort.STRENGTH.get().floatValue();
        float rx=right.xRot,ry=right.yRot,rz=right.zRot,lx=left.xRot,ly=left.yRot,lz=left.zRot;
        right.xRot += (value("right_wing2.rx")-wingRightX+value("wings.rx")+value("var.body_rx"))*strength;
        right.yRot += (value("right_wing2.ry")-wingRightY+value("var.body_ry"))*strength;
        right.zRot += (value("right_wing2.rz")-wingRightZ+value("var.body_rz"))*strength;
        left.xRot += (value("left_wing2.rx")-wingLeftX+value("wings.rx")+value("var.body_rx"))*strength;
        left.yRot += (value("left_wing2.ry")-wingLeftY+value("var.body_ry"))*strength;
        left.zRot += (value("left_wing2.rz")-wingLeftZ+value("var.body_rz"))*strength;
        right.x+=value("var.body_tx")*strength; left.x+=value("var.body_tx")*strength;
        right.y+=value("var.body_ty")*strength; left.y+=value("var.body_ty")*strength;
        right.z=value("var.body_tz")*strength; left.z=value("var.body_tz")*strength;
        wingRightX=rx; wingRightY=ry; wingRightZ=rz;
        wingLeftX=lx; wingLeftY=ly; wingLeftZ=lz;
    }
    public float value(String name) { return get(name); }
    private void set(String name, boolean value) { set(name, value ? 1 : 0); }
    private void set(String name, double value) { program.set(state, name, value); }
    private float get(String name) { return (float)program.get(state, name); }

    @Override public Vec3f get3DTransform(String part, TransformType type, float delta, Vec3f original) {
        if (type == TransformType.BEND || !isActive() || FirstPersonMode.isFirstPersonPass()) return original;
        String cem = switch(part) {
            case "head" -> "head"; case "torso" -> "body";
            case "rightArm" -> "right_arm"; case "leftArm" -> "left_arm";
            case "rightLeg" -> "right_leg"; case "leftLeg" -> "left_leg";
            default -> null;
        };
        if (cem == null || Double.isNaN(lastTime)) return original;
        float strength = FreshPlayerPort.STRENGTH.get().floatValue();
        if (FreshPlayerPort.ITEM_POSES.get()) {
            if (part.equals("rightArm")) strength *= 1 - (protectRight ? 1 : protectionRight);
            if (part.equals("leftArm")) strength *= 1 - (protectLeft ? 1 : protectionLeft);
        }
        if (type == TransformType.SCALE) {
            if (!FreshPlayerPort.LEG_SCALE.get() || !(part.equals("rightLeg") || part.equals("leftLeg"))) return original;
            return new Vec3f(original.getX(), original.getY() * (1 + (get(cem+".sy")-1)*strength), original.getZ());
        }
        String axis = type == TransformType.ROTATION ? ".r" : ".t";
        float x = get(cem+axis+"x"), y = get(cem+axis+"y"), z = get(cem+axis+"z");
        if (type == TransformType.POSITION && (part.equals("rightArm") || part.equals("leftArm")) && player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM) y += 0.5f;
        if (type == TransformType.ROTATION) {
            x = original.getX() + (float)Expression.wrap(x-original.getX())*strength;
            y = original.getY() + (float)Expression.wrap(y-original.getY())*strength;
            z = original.getZ() + (float)Expression.wrap(z-original.getZ())*strength;
        } else {
            x = Mth.lerp(strength, original.getX(), x); y = Mth.lerp(strength, original.getY(), y); z = Mth.lerp(strength, original.getZ(), z);
        }
        return new Vec3f(x,y,z);
    }
}
