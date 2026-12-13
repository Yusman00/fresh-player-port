package local.freshplayer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.util.*;

class AnimationProgramTest {
    private static AnimationProgram originalPack() throws IOException {
        Path pack = Path.of(System.getProperty("freshplayer.pack", AnimationProgram.PACK));
        assumeTrue(Files.isRegularFile(pack) || System.getenv("FRESH_PLAYER_PACK") != null,
                "Provide FA+Player-v1.1.zip to run the integration tests");
        return AnimationProgram.load(pack);
    }

    @Test void missingOrIncompletePacksAreReported(@TempDir Path temp) throws IOException {
        Path pack = temp.resolve(AnimationProgram.PACK);
        assertThrows(IOException.class, () -> AnimationProgram.load(pack));
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(pack))) {
            zip.putNextEntry(new ZipEntry("pack.mcmeta"));
            zip.closeEntry();
        }
        assertTrue(assertThrows(IOException.class, () -> AnimationProgram.load(pack))
                .getMessage().contains("a_player_variables.jpm"));
    }

    @Test void playerAnimatorHigherPriorityLayerOverridesOnlyItsOwnChannels() {
        var stack = new dev.kosmx.playerAnim.api.layered.AnimationStack();
        var low = new dev.kosmx.playerAnim.api.layered.IAnimation() {
            public boolean isActive() {return true;}
            public void setupAnim(float delta) { }
            public dev.kosmx.playerAnim.core.util.Vec3f get3DTransform(String part,dev.kosmx.playerAnim.api.TransformType type,float delta,dev.kosmx.playerAnim.core.util.Vec3f original) {
                return new dev.kosmx.playerAnim.core.util.Vec3f(0.2f,0.3f,0.4f);
            }
        };
        var high = new dev.kosmx.playerAnim.api.layered.IAnimation() {
            public boolean isActive() {return true;}
            public void setupAnim(float delta) { }
            public dev.kosmx.playerAnim.core.util.Vec3f get3DTransform(String part,dev.kosmx.playerAnim.api.TransformType type,float delta,dev.kosmx.playerAnim.core.util.Vec3f original) {
                return part.equals("rightArm") ? new dev.kosmx.playerAnim.core.util.Vec3f(1,2,3) : original;
            }
        };
        stack.addAnimLayer(2000, high); stack.addAnimLayer(-10000, low);
        assertEquals(1f,stack.get3DTransform("rightArm",dev.kosmx.playerAnim.api.TransformType.ROTATION,0,dev.kosmx.playerAnim.core.util.Vec3f.ZERO).getX());
        assertEquals(0.2f,stack.get3DTransform("leftLeg",dev.kosmx.playerAnim.api.TransformType.ROTATION,0,dev.kosmx.playerAnim.core.util.Vec3f.ZERO).getX());
    }
    @Test void shortCircuitAndOperatorPrecedence() {
        assertEquals(7, Expression.compile("if(false, 0/0, true && 2<3, 1+2*3, 9)", s -> { throw new AssertionError(s); }).get(new double[0]));
        assertEquals(1, Expression.compile("!false && (3>=2 || false)", s -> 0).get(new double[0]));
        assertEquals(4, Expression.compile("if(in(2,0,2,3), clamp(6,0,4), 0)", s -> 0).get(new double[0]));
        assertEquals(1, Expression.compile("3.200000047 == 3.2",s -> 0).get(new double[0]));
        assertThrows(IllegalArgumentException.class, () -> Expression.compile("unsupported(1)", s -> 0));
    }

    @Test void allOriginalFormulasCompileAndStayFiniteAcrossMovementTransitions() throws IOException {
        AnimationProgram p = originalPack();
        assertEquals(558, p.assignmentCount());
        double[] v = p.createState();
        p.set(v,"var.t_land",1); p.set(v,"var.t_jump",1); p.set(v,"var.t_Rjump",1); p.set(v,"var.t_Ljump",1);
        double height = 64;
        p.set(v,"var.pre_posy",height); p.set(v,"var.verti_drag",height);
        for (int tick = 0; tick < 6000; tick++) {
            int mode = tick / 250 % 12;
            double speed = switch(mode) { case 0,8 -> 0; case 2,3 -> 0.9; default -> 0.35; };
            if (mode == 3) height += tick % 40 < 12 ? 0.12 : tick % 40 < 24 ? -0.12 : 0;
            if (mode == 7) height += 0.03;
            p.set(v,"frame_counter",tick+1); p.set(v,"frame_time",1.0/60); p.set(v,"age",20+tick/3.0);
            p.set(v,"pos_y",height); p.set(v,"head_pitch",Math.sin(tick/100.0)*80); p.set(v,"head_yaw",Math.cos(tick/70.0)*85);
            p.set(v,"limb_speed",speed); p.set(v,"limb_swing",tick*speed/3); p.set(v,"move_forward",mode==10 ? -1 : 1);
            p.set(v,"is_on_ground",mode==3 ? (tick%40>=24 ? 1:0) : (mode>=5&&mode<=7 ? 0:1));
            p.set(v,"is_jumping",mode==3 && tick%40<12 ? 1:0);
            p.set(v,"is_sprinting",mode==2 || mode==6 ? 1:0);
            p.set(v,"is_sneaking",mode==4 ? 1:0); p.set(v,"is_in_water",mode==5 || mode==6 ? 1:0);
            p.set(v,"is_swimming",mode==6 ? 1:0); p.set(v,"fluid_depth_up",mode==5 || mode==6 ? 2.1:0);
            p.set(v,"is_gliding",mode==7 ? 1:0); p.set(v,"is_riding",mode==8 ? 1:0);
            p.set(v,"is_climbing",mode==9 ? 1:0); p.set(v,"is_crawling",mode==11 ? 1:0);
            p.set(v,"is_right_handed",tick%500<250 ? 1:0);
            p.set(v,"is_using_item",tick%160<40 ? 1:0); p.set(v,"is_holding_item_right",1);
            p.set(v,"body.rx",mode==4 ? 0.5:0); p.set(v,"body.ty",mode==4 ? 3.2:0); p.set(v,"head.ty",mode==4 ? 4.2:0);
            p.evaluateStrict(v);
            for(String part : List.of("head","body","right_arm","left_arm","right_leg","left_leg")) {
                for(String axis : List.of("rx","ry","rz","tx","ty","tz")) {
                    double result = p.get(v,part+"."+axis);
                    assertTrue(Double.isFinite(result), part+axis+" frame "+tick);
                    assertTrue(Math.abs(result)<100, part+axis+" = "+result+" frame "+tick);
                }
            }
        }
    }

    @Test void stateIsIndependentAndRepeatedRenderPassDoesNotAdvanceTimers() throws IOException {
        AnimationProgram p = originalPack(); double[] a=p.createState(),b=p.createState();
        p.set(a,"age",30);p.set(a,"frame_time",0.05);p.set(a,"frame_counter",1);p.set(a,"is_sprinting",1);p.set(a,"is_on_ground",1);
        p.evaluate(a); double sprint=p.get(a,"var.sprint");
        assertTrue(sprint>0); assertEquals(0,p.get(b,"var.sprint"));
        p.evaluate(a); assertEquals(sprint,p.get(a,"var.sprint"));
    }
}
