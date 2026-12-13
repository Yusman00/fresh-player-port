package local.freshplayer;

import com.mojang.logging.LogUtils;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(FreshPlayerPort.ID)
public final class FreshPlayerPort {
    public static final String ID = "freshplayerport";
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLED, REMOTE_PLAYERS, ITEM_POSES, FIRST_PERSON, CAPE, ELYTRA, LEG_SCALE;
    public static final ForgeConfigSpec.DoubleValue STRENGTH;
    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        ENABLED = b.comment("Enable the Fresh Player Animator layer.").define("enabled", true);
        REMOTE_PLAYERS = b.comment("Animate other players using their client-visible state.").define("animateOtherPlayers", true);
        ITEM_POSES = b.comment("Preserve vanilla arm poses while using items and holding charged crossbows. Recommended for mod compatibility.").define("preserveItemPoses", true);
        FIRST_PERSON = b.comment("Fresh empty-hand and map poses in vanilla first person. Disable for mods replacing hand animation.").define("firstPersonHands", true);
        CAPE = b.comment("Fresh cape physics. Disable when another mod animates the vanilla cape.").define("animateCape", true);
        ELYTRA = b.comment("Fresh elytra wing animation. Disable when another mod animates vanilla wings.").define("animateElytra", true);
        LEG_SCALE = b.comment("Original slight leg stretch during jumps; also follows armor and skin layers.").define("jumpLegStretch", true);
        STRENGTH = b.comment("Blend between the vanilla pose (0) and the original animation (1).").defineInRange("strength", 1.0, 0.0, 1.0);
        SPEC = b.build();
    }
    public FreshPlayerPort() { ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SPEC); }

    @Mod.EventBusSubscriber(modid = ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Client {
        @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                Minecraft mc = Minecraft.getInstance();
                AnimationProgram program;
                try {
                    program = AnimationProgram.load(mc.getResourcePackDirectory().resolve(AnimationProgram.PACK));
                } catch (IOException e) {
                    LogUtils.getLogger().warn("Fresh Player Port disabled. {} ({})", AnimationProgram.INSTALL, e.getMessage());
                    mc.getToasts().addToast(SystemToast.multiline(mc, SystemToast.SystemToastIds.PACK_LOAD_FAILURE,
                            Component.literal("Fresh Player Port"), Component.literal(AnimationProgram.INSTALL)));
                    return;
                }
                PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(new ResourceLocation(ID, "fresh"), -10000,
                        player -> new FreshAnimation(player, program));
                LogUtils.getLogger().info("Fresh Player Port: {} assignments, Player Animator priority -10000", program.assignmentCount());
            });
        }
    }
}
