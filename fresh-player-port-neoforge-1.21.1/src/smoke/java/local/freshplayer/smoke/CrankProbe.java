package local.freshplayer.smoke;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Exercise a moving Create grip standing and crouching, plus a one-handed lever. */
final class CrankProbe {
    private static final boolean CROUCH_ONLY = "crouch".equalsIgnoreCase(System.getenv("FRESH_CRANK_TEST"));
    private static BlockPos crank;
    private static BlockPos lever;
    private static Direction facing;
    private static float[] previous;
    private static int tickNow, frames, samples, released, changes, mixed;
    private static int activeArm, lastContact = -1;
    private static float maxFreeTurn, maxFreeShift, maxBodyTurn, firstAngle;
    private static float maxRightStep, maxLeftStep, maxLegTurn, maxFootDrift;
    private static Vector3f previousRight, previousLeft;
    private static Vector3f plantedRight, plantedLeft;
    private static long lastFrame;

    // The main smoke suite can also run without the optional add-on installed.
    private static final Method OWNER, RELEASING;
    private static final Object RIGHT, LEFT;
    static {
        try {
            Class<?> effector = Class.forName("strm.touchnmotion.interaction.Effector");
            Class<?> runtime = Class.forName("strm.touchnmotion.interaction.InteractionRuntime");
            OWNER = runtime.getMethod("owner", UUID.class, effector);
            RELEASING = runtime.getMethod("releasing", UUID.class, effector, String.class);
            RIGHT = effector.getField("RIGHT_ARM").get(null);
            LEFT = effector.getField("LEFT_ARM").get(null);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Crank probe requires Fresh Touch", error);
        }
    }

    private CrankProbe() {}

    static void tick(Minecraft mc, int tick) {
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        if (tick == 10) place(mc);
        if (crank == null) return;
        if (CROUCH_ONLY) {
            if (tick == 12) moveNear(mc);
            if (tick < 35) return;
            tick += 360; // Enter the crouching phase after the player has settled.
        }
        tickNow = tick;

        if (tick == 144) {
            report("crank");
            var server = mc.getSingleplayerServer();
            lever = crank.above().relative(facing);
            var state = Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
            server.execute(() -> {
                var level = server.overworld();
                level.setBlockAndUpdate(crank.above(), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(lever, state);
            });
        }
        if (tick == 260) {
            report("lever");
            moveNear(mc);
        }
        aim(mc, lever == null ? Vec3.atCenterOf(crank) : Vec3.atCenterOf(lever).relative(facing.getOpposite(), 0.34));
        if (tick == 20 || tick == 30) {
            var hit = mc.player.pick(3.0, 1.0f, false);
            Object entity = mc.level.getBlockEntity(crank);
            LogUtils.getLogger().info("CREATE_CRANK_PROBE_LOOK tick={} hit={} block={} be={}", tick,
                hit instanceof BlockHitResult blockHit ? blockHit.getBlockPos() : hit.getType(),
                mc.level.getBlockState(crank), entity == null ? "null" : entity.getClass().getName());
        }
        if (tick >= 24 && tick < 144 && tick % 9 == 0) {
            var hit = new BlockHitResult(Vec3.atCenterOf(crank), facing, crank, false);
            var result = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
            LogUtils.getLogger().info("CREATE_CRANK_PROBE_USE tick={} result={}", tick, result);
        }
        if (tick == 30 || tick == 60 || tick == 90 || tick == 120) checkRotation(mc, tick);
        if (tick == 50 || tick == 90 || tick == 130) {
            String name = "create-crank-" + tick + ".png";
            Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> LogUtils.getLogger().info("CRANK_SCREENSHOT {}", message.getString()));
        }
        if (tick >= 170 && tick < 255 && tick % 12 == 0) {
            var hit = mc.player.pick(3.0, 1.0f, false);
            if (!(hit instanceof BlockHitResult block) || !block.getBlockPos().equals(lever)) throw new AssertionError("Lever not targeted: " + hit);
            var result = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, block);
            if (!result.consumesAction()) throw new AssertionError("Lever use failed: " + result);
            if (result.shouldSwing()) mc.player.swing(InteractionHand.MAIN_HAND);
        }
        if (tick == 285) mc.options.keyUse.setDown(true);
        if (tick == 315 || tick == 345 || tick == 375) {
            checkRotation(mc, tick);
            Screenshot.grab(mc.gameDirectory,"close-crank-" + tick + ".png",mc.getMainRenderTarget(),message -> {});
        }
        if (tick == 395 && !CROUCH_ONLY) report("close-crank");
        if (tick >= 395 && tick < 530) {
            mc.options.keyShift.setDown(true);
            mc.options.keyUse.setDown(true);
        }
        if (tick == 420 || tick == 460 || tick == 500) {
            checkRotation(mc, tick);
            Screenshot.grab(mc.gameDirectory,"crouch-crank-" + tick + ".png",mc.getMainRenderTarget(),message -> {});
        }
        if (tick == 530) {
            mc.options.keyUse.setDown(false);
            mc.options.keyShift.setDown(false);
            report("crouch-crank");
            LogUtils.getLogger().info("CREATE_CRANK_PROBE_FINISHED");
            mc.stop();
        }
    }

    private static void moveNear(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        BlockPos oldLever = lever;
        lever = null;
        Vec3 near = Vec3.atBottomCenterOf(crank).relative(facing, 1.25).relative(facing.getClockWise(), 0.65);
        server.execute(() -> {
            if (oldLever != null) server.overworld().removeBlock(oldLever, false);
            server.getPlayerList().getPlayer(id).teleportTo(near.x, near.y, near.z);
        });
    }

    static void frame() {
        if (crank == null || Minecraft.getInstance().player == null || tickNow < 30 || (tickNow >= 144 && tickNow < 170)
                || (tickNow >= 260 && tickNow < 285) || (tickNow >= 395 && tickNow < 415) || tickNow >= 530) return;
        Minecraft mc = Minecraft.getInstance();
        if (tickNow >= 415 && !mc.player.isCrouching()) throw new AssertionError("Expected crouching player");
        if (!(mc.getEntityRenderDispatcher().getRenderer(mc.player) instanceof PlayerRenderer renderer)) return;
        PlayerModel<?> model = renderer.getModel();
        float[] pose = {
            model.body.x, model.body.y, model.body.z, model.body.xRot, model.body.yRot, model.body.zRot,
            model.rightArm.x, model.rightArm.y, model.rightArm.z, model.rightArm.xRot, model.rightArm.yRot, model.rightArm.zRot,
            model.leftArm.x, model.leftArm.y, model.leftArm.z, model.leftArm.xRot, model.leftArm.yRot, model.leftArm.zRot,
            model.rightLeg.x, model.rightLeg.y, model.rightLeg.z, model.rightLeg.xRot, model.rightLeg.yRot, model.rightLeg.zRot,
            model.leftLeg.x, model.leftLeg.y, model.leftLeg.z, model.leftLeg.xRot, model.leftLeg.yRot, model.leftLeg.zRot
        };
        for (float value : pose) if (!Float.isFinite(value)) throw new AssertionError("Non-finite pose");
        long now = System.nanoTime();
        UUID id = mc.player.getUUID();
        String source = lever == null ? "BlockUse" : "ButtonPress";
        int arm = (contact(id, RIGHT, source) ? 1 : 0) | (contact(id, LEFT, source) ? 2 : 0);
        if (arm == 0) released++;
        if (arm == 3) mixed++;
        if (arm == 1 || arm == 2) {
            if (activeArm != 0 && arm != activeArm) changes++;
            activeArm = arm;
        }
        if (arm != lastContact) LogUtils.getLogger().info("GRIP tick={} active={}", tickNow, arm);
        Vector3f right = sole(model.rightLeg);
        Vector3f left = sole(model.leftLeg);
        if (previous == null) {
            plantedRight = right;
            plantedLeft = left;
        }
        maxFootDrift = Math.max(maxFootDrift, Math.max(right.distance(plantedRight), left.distance(plantedLeft)));
        if (previous != null && now - lastFrame < 50_000_000L) {
            float rightStep = right.distance(previousRight), leftStep = left.distance(previousLeft);
            float legTurn = Math.max(delta(pose, 21), delta(pose, 27));
            maxRightStep = Math.max(maxRightStep, rightStep);
            maxLeftStep = Math.max(maxLeftStep, leftStep);
            maxLegTurn = Math.max(maxLegTurn, legTurn);
            if (Math.max(rightStep, leftStep) > 0.15f || legTurn > 0.05f) {
                LogUtils.getLogger().info("LEG_JUMP tick={} right={} left={} turn={} leftPitch={} -> {} leftRoll={} -> {}", tickNow,
                    rightStep, leftStep, legTurn, previous[27], pose[27], previous[29], pose[29]);
            }
            maxBodyTurn = Math.max(maxBodyTurn, delta(pose,3));
            if (arm == lastContact && (arm == 1 || arm == 2)) {
                samples++;
                int free = arm == 1 ? 12 : 6;
                maxFreeTurn = Math.max(maxFreeTurn, delta(pose,free + 3));
                maxFreeShift = Math.max(maxFreeShift, delta(pose,free));
            }
        }
        lastFrame = now;
        lastContact = arm;
        previousRight = right;
        previousLeft = left;
        previous = pose;
        frames++;
    }

    private static Vector3f sole(ModelPart leg) {
        return new Quaternionf().rotationZYX(leg.zRot, leg.yRot, leg.xRot)
            .transform(new Vector3f(0, 12 * leg.yScale, 0)).add(leg.x, leg.y, leg.z);
    }

    private static float delta(float[] pose, int first) {
        float max = 0;
        for (int i=first; i<first+3; i++) max = Math.max(max, Math.abs(pose[i]-previous[i]));
        return max;
    }

    private static void report(String target) {
        LogUtils.getLogger().info("GRIP_RESULT {} frames={} samples={} released={} mixed={} switches={} maxFreeTurn={} maxFreeShift={} maxBodyTurn={}",
            target, frames, samples, released, mixed, changes, maxFreeTurn, maxFreeShift, maxBodyTurn);
        LogUtils.getLogger().info("LEG_RESULT {} maxRightStep={} maxLeftStep={} maxLegTurn={} maxFootDrift={}",
            target, maxRightStep, maxLeftStep, maxLegTurn, maxFootDrift);
        if (samples < 30 || released != 0 || mixed != 0 || changes != 0) throw new AssertionError("Unstable grip on " + target);
        if (maxFreeTurn > 0.15f || maxFreeShift > 1.0f || maxBodyTurn > 0.15f) throw new AssertionError("Pose jump on " + target);
        if (target.equals("crouch-crank") && (Math.max(maxRightStep, maxLeftStep) > 0.15f || maxLegTurn > 0.05f || maxFootDrift > 0.5f)) {
            throw new AssertionError("A planted foot moved while turning the crank in a crouch");
        }
        previous = null;
        lastContact = -1;
        activeArm = frames = samples = released = changes = mixed = 0;
        maxFreeTurn = maxFreeShift = maxBodyTurn = 0;
        maxRightStep = maxLeftStep = maxLegTurn = maxFootDrift = 0;
    }

    private static boolean contact(UUID id, Object arm, String source) {
        try {
            return source.equals(OWNER.invoke(null, id, arm)) && !(Boolean)RELEASING.invoke(null, id, arm, source);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private static void checkRotation(Minecraft mc, int tick) {
        try {
            Object entity = mc.level.getBlockEntity(crank);
            float angle = entity == null ? Float.NaN : (Float)entity.getClass().getMethod("getIndependentAngle", float.class)
                .invoke(entity, mc.getTimer().getGameTimeDeltaPartialTick(false));
            if (!Float.isFinite(angle)) throw new AssertionError("Missing crank angle");
            if (tick == 30 || tick == 315 || tick == 420) firstAngle = angle;
            if ((tick == 120 || tick == 375) && Math.abs(angle - firstAngle) < 360f) throw new AssertionError("Crank did not turn");
            if (tick == 500 && angle - firstAngle < 360f) throw new AssertionError("Crank did not reverse while crouching");
            LogUtils.getLogger().info("CRANK_STATE tick={} swinging={} angle={}", tick, mc.player.swinging, angle);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Could not inspect crank interaction state", error);
        }
    }

    private static void place(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var player = mc.player;
        if (server == null || player == null) throw new AssertionError("Crank probe requires an integrated world");
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:hand_crank"));
        if (block == Blocks.AIR) throw new AssertionError("Create hand crank is not registered");
        Direction toward = player.getDirection();
        facing = toward.getOpposite();
        crank = player.blockPosition().relative(toward, 2).immutable();
        BlockPos mount = crank.relative(toward).immutable();
        var state = block.defaultBlockState().setValue(BlockStateProperties.FACING, toward.getOpposite());
        server.execute(() -> {
            var level = server.overworld();
            level.setBlockAndUpdate(mount, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(crank, state);
        });
        LogUtils.getLogger().info("CREATE_CRANK_PROBE_PLACED pos={} facing={}", crank, toward.getOpposite());
    }

    private static void aim(Minecraft mc, Vec3 target) {
        var player = mc.player;
        Vec3 delta = target.subtract(player.getEyePosition());
        float yaw = (float)(Math.atan2(delta.z, delta.x) * 180.0 / Math.PI) - 90.0f;
        float pitch = (float)(-Math.atan2(delta.y, Math.sqrt(delta.x * delta.x + delta.z * delta.z)) * 180.0 / Math.PI);
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.setXRot(pitch);
    }

}
