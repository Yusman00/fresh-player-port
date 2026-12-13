package local.freshplayer.smoke;

import com.mojang.logging.LogUtils;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import local.freshplayer.FreshAnimation;
import local.freshplayer.FreshPlayerPort;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

/** Development source set, never included in the installed jar. */
@Mod("freshplayersmoke")
public final class SmokeTest {
    private boolean started;
    private int ticks;
    private final FrameProbe probe = new FrameProbe();
    @SubscribeEvent public void frame(net.neoforged.neoforge.client.event.RenderFrameEvent.Post e) {
        if (System.getenv("FRESH_CRANK_TEST") != null) { CrankProbe.frame(); return; }
        if (ticks>=630) probe.frame();
    }
    private RemotePlayer remote;
    private ElytraModel<net.minecraft.world.entity.LivingEntity> wings;
    public SmokeTest() { NeoForge.EVENT_BUS.register(this); }

    @SubscribeEvent public void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!started && mc.screen instanceof TitleScreen) {
            started = true;
            mc.options.renderDistance().set(3); mc.options.simulationDistance().set(5);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.options.pauseOnLostFocus=false;
            mc.getToasts().clear();
            mc.createWorldOpenFlows().createFreshLevel("fresh-smoke-"+System.currentTimeMillis(),
                new LevelSettings("Fresh animation test", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(42L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), null);
        }
        if (mc.player == null || mc.level == null) return;
        mc.setScreen(null);
        int t = ++ticks;
        if (t==100 && System.getenv("FRESH_WALL_TEST")!=null) { mc.stop(); return; }
        if (t>630) return;
        if (t==54 && System.getenv("FRESH_WALL_TEST")!=null) Screenshot.grab(mc.gameDirectory,"fresh-wall.png",mc.getMainRenderTarget(),message -> LogUtils.getLogger().info("{}",message.getString()));
        if ((t==25 || t==95) && System.getenv("FRESH_WALL_TEST")!=null) {
            var base=mc.player.blockPosition().relative(mc.player.getDirection().getClockWise());
            var side=mc.player.getDirection();
            var world=mc.getSingleplayerServer().overworld();
            mc.getSingleplayerServer().execute(() -> {
                for(int z=-2;z<=2;z++) for(int y=0;y<3;y++) world.setBlockAndUpdate(base.relative(side,z).above(y),
                    (t==25 ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState());
            });
        }
        var animation = PlayerAnimationAccess.getPlayerAssociatedData(mc.player).get(ResourceLocation.fromNamespaceAndPath(FreshPlayerPort.ID,"fresh"));
        if (!(animation instanceof FreshAnimation)) throw new AssertionError("Fresh animation factory did not register");
        if (System.getenv("FRESH_CRANK_TEST") != null) {
            CrankProbe.tick(mc,t);
            return;
        }
        if (t == 60) {
            equip(mc,EquipmentSlot.CHEST,new ItemStack(Items.DIAMOND_CHESTPLATE));
            equip(mc,EquipmentSlot.LEGS,new ItemStack(Items.DIAMOND_LEGGINGS));
            equip(mc,EquipmentSlot.FEET,new ItemStack(Items.DIAMOND_BOOTS));
        }
        if (t > 100 && t < 180) { mc.options.keyUp.setDown(true); mc.player.setSprinting(t > 130); }
        if (t == 180) mc.options.keyUp.setDown(false);
        if (t == 200) mc.options.keyJump.setDown(true);
        if (t == 205) mc.options.keyJump.setDown(false);
        if (t == 240) mc.options.keyShift.setDown(true);
        if (t == 270) mc.options.keyShift.setDown(false);
        if (t == 290) equip(mc,EquipmentSlot.MAINHAND,new ItemStack(Items.DIAMOND_SWORD));
        if (t == 310) mc.options.keyAttack.setDown(true);
        if (t == 335) mc.options.keyAttack.setDown(false);
        if (t == 350) { equip(mc,EquipmentSlot.MAINHAND,new ItemStack(Items.BOW)); }
        if (t == 360) { mc.options.keyUse.setDown(true);mc.player.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND); }
        if (t == 380) {mc.options.keyUse.setDown(false);mc.player.stopUsingItem();}
        if (t == 390) { equip(mc,EquipmentSlot.MAINHAND,ItemStack.EMPTY); }
        if (t == 400) mc.options.setCameraType(CameraType.FIRST_PERSON);
        if (t == 430) {mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);equip(mc,EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));}
        if (t == 440) {mc.player.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);}
        if (t == 465) mc.player.stopUsingItem();
        if (t == 470) {
            equip(mc,EquipmentSlot.OFFHAND,ItemStack.EMPTY);
            ItemStack crossbow=new ItemStack(Items.CROSSBOW);
            crossbow.set(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES,net.minecraft.world.item.component.ChargedProjectiles.of(new ItemStack(Items.ARROW)));
            equip(mc,EquipmentSlot.MAINHAND,crossbow);
        }
        if (t == 500) {
            equip(mc,EquipmentSlot.MAINHAND,ItemStack.EMPTY);equip(mc,EquipmentSlot.CHEST,new ItemStack(Items.ELYTRA));
        }
        if (t == 530) {
            remote=new RemotePlayer(mc.level,new GameProfile(UUID.fromString("8a522884-096c-4ef5-b8d6-f7127e38639a"),"AnimationTest")) {
                @Override public net.minecraft.client.resources.PlayerSkin getSkin() {
                    var skin=super.getSkin();
                    return new net.minecraft.client.resources.PlayerSkin(skin.texture(),skin.textureUrl(),skin.texture(),skin.elytraTexture(),skin.model(),skin.secure());
                }
                @Override public boolean isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart part) { return true; }
            };
            remote.setPos(mc.player.getX()+1.5,mc.player.getY(),mc.player.getZ());
            remote.setId(-123); mc.level.addEntity(remote);
            wings=new ElytraModel<>(mc.getEntityModels().bakeLayer(ModelLayers.ELYTRA));
        }
        if(remote!=null) {
            int mode=(t-530)/30;
            remote.setOnGround(mode==0);remote.setSprinting(mode==1);remote.setSwimming(mode==1);remote.setPose(mode==1?Pose.SWIMMING:Pose.STANDING);
            remote.setMainArm(mode%2==0?HumanoidArm.RIGHT:HumanoidArm.LEFT);
            remote.walkAnimation.update(0.7f,0.4f);
            var renderer=(PlayerRenderer)mc.getEntityRenderDispatcher().getRenderer(remote);
            renderer.getModel().setupAnim(remote,remote.walkAnimation.position(),0.7f,remote.tickCount+0.5f,30,15);
            var slim=new PlayerModel<AbstractClientPlayer>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM),true);
            slim.setupAnim(remote,remote.walkAnimation.position(),0.7f,remote.tickCount+0.5f,-20,-15);
            wings.setupAnim(remote,0,0,remote.tickCount+0.5f,0,0);
            for(String part:new String[]{"rightArm","leftArm"}) {
                var v=PlayerAnimationAccess.getPlayerAnimLayer(remote).get3DTransform(part,TransformType.ROTATION,0.5f,Vec3f.ZERO);
                if(!Float.isFinite(v.getX()))throw new AssertionError("Remote/slim pose");
            }
        }
        for(String part : new String[]{"head","torso","rightArm","leftArm","rightLeg","leftLeg"}) {
            Vec3f transform=animation.get3DTransform(part,TransformType.ROTATION,0.5f,Vec3f.ZERO);
            if(!Float.isFinite(transform.getX()) || !Float.isFinite(transform.getY()) || !Float.isFinite(transform.getZ())) throw new AssertionError("Non-finite "+part);
        }
        if (t == 90 || t == 155 || t == 250 || t == 320 || t == 375 || t == 410 || t == 450 || t == 490 || t == 520 || t==570) {
            Screenshot.grab(mc.gameDirectory,"fresh-smoke-"+t+".png",mc.getMainRenderTarget(),message -> LogUtils.getLogger().info("SMOKE SCREENSHOT {}",message.getString()));
        }
        if (t == 630) {
            LogUtils.getLogger().info("FRESH_SMOKE_PASSED: player, armor, movement, jump, crouch, Better Combat attack, bow, shield, crossbow, elytra, remote/slim model and first person for {} ticks",t);
        }
    }
    private static void equip(Minecraft mc,EquipmentSlot slot,ItemStack stack) {
        mc.player.setItemSlot(slot,stack.copy());
        var server=mc.getSingleplayerServer();var id=mc.player.getUUID();
        if(server!=null)server.execute(()->{var player=server.getPlayerList().getPlayer(id);if(player!=null){player.setItemSlot(slot,stack.copy());player.inventoryMenu.broadcastChanges();}});
    }
}
