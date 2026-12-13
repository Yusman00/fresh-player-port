package strm.touchnmotion.mixin;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(HorseModel.class)
public interface HorseParts {
    @Accessor("body") ModelPart freshTouchBody();
    @Accessor("rightHindLeg") ModelPart freshTouchRH();
    @Accessor("leftHindLeg") ModelPart freshTouchLH();
    @Accessor("rightFrontLeg") ModelPart freshTouchRF();
    @Accessor("leftFrontLeg") ModelPart freshTouchLF();
    @Accessor("rightHindBabyLeg") ModelPart freshTouchBabyRH();
    @Accessor("leftHindBabyLeg") ModelPart freshTouchBabyLH();
    @Accessor("rightFrontBabyLeg") ModelPart freshTouchBabyRF();
    @Accessor("leftFrontBabyLeg") ModelPart freshTouchBabyLF();
}
