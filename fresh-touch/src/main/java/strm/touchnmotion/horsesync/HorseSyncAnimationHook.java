package strm.touchnmotion.horsesync;
import java.util.*;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import strm.touchnmotion.footgrounding.compat.HorseFootGrounding;
import strm.touchnmotion.horsesync.compat.EMFCompat;
import strm.touchnmotion.interaction.EntityStates;
import strm.touchnmotion.mixin.HorseParts;
import strm.touchnmotion.platform.Platform;

public final class HorseSyncAnimationHook {
    private static final Map<UUID,float[]> rest=EntityStates.alsoClear(new HashMap<>());
    static void retain(Set<UUID> ids) { rest.keySet().retainAll(ids); }
    public static void pose(AbstractHorse horse, HorseParts model) {
        UUID id=horse.getUUID();
        HorseFootGrounding.apply(id,key -> switch(key) {
            case "right_hind_leg" -> model.freshTouchRH();
            case "left_hind_leg" -> model.freshTouchLH();
            case "right_front_leg" -> model.freshTouchRF();
            case "left_front_leg" -> model.freshTouchLF();
            case "right_hind_baby_leg" -> model.freshTouchBabyRH();
            case "left_hind_baby_leg" -> model.freshTouchBabyLH();
            case "right_front_baby_leg" -> model.freshTouchBabyRF();
            case "left_front_baby_leg" -> model.freshTouchBabyLF();
            default -> null;
        });
        if (!HorseSync.isEnabled() || !horse.isVehicle()) { EMFCompat.horseSaddles.remove(id); return; }
        var body=model.freshTouchBody();
        var origin=rest.computeIfAbsent(id,k -> new float[]{body.getInitialPose().y,body.getInitialPose().z});
        EMFCompat.horseSaddles.put(id,new EMFCompat.Saddle(origin[0],origin[1],body.y,body.z,body.xRot,Platform.horseScale(horse)));
    }
}
