package com.openggf.sprites.managers;

import com.openggf.configuration.SonicConfiguration;
import com.openggf.game.GameServices;
import com.openggf.game.rules.GameRules;
import com.openggf.game.sonic2.Sonic2GameModule;
import com.openggf.physics.Direction;
import com.openggf.sprites.playable.AbstractPlayableSprite;
import com.openggf.sprites.playable.Sonic;
import com.openggf.sprites.playable.Tails;
import com.openggf.tests.FullReset;
import com.openggf.tests.SingletonResetExtension;
import com.openggf.tests.TestEnvironment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.Isolated;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/** Drop Dash engine option (gameplay.dropDash): charge, cancel and the landing launch. */
@ExtendWith(SingletonResetExtension.class)
@FullReset
@Isolated
class TestDropDash {
    private AbstractPlayableSprite player;
    private PlayableSpriteMovement movement;

    @BeforeEach
    void setup() throws Exception {
        TestEnvironment.configureGameModuleFixture(new Sonic2GameModule());
        use(new Sonic("sonic", (short) 0x100, (short) 0x100));
    }

    @AfterEach
    void clearOverride() {
        GameServices.configuration().clearSessionOverride(SonicConfiguration.GAMEPLAY_DROP_DASH);
    }

    @Test
    void launchSpeedFollowsManiaRules() {
        int speed = PlayableSpriteMovement.DROP_DASH_SPEED;
        int max = PlayableSpriteMovement.DROP_DASH_MAX_SPEED;
        // Forward momentum keeps a quarter, capped at 12.
        assertEquals(0x200 / 4 + 0x800, PlayableSpriteMovement.dropDashGroundSpeed(0x200, 0x200, 0, false, speed, max));
        assertEquals(0xC00, PlayableSpriteMovement.dropDashGroundSpeed(0x1800, 0x1800, 0, false, speed, max));
        assertEquals(-0xC00, PlayableSpriteMovement.dropDashGroundSpeed(-0x1800, -0x1800, 0, true, speed, max));
        // Against the motion: flat ground starts fresh, a slope keeps half.
        assertEquals(-0x800, PlayableSpriteMovement.dropDashGroundSpeed(0x400, 0x400, 0, true, speed, max));
        assertEquals((0x400 >> 1) - 0x800, PlayableSpriteMovement.dropDashGroundSpeed(0x400, 0x400, 0x10, true, speed, max));
    }

    @Test
    void heldRepressChargesAndLandingLaunchesRoll() throws Exception {
        chargeFully();
        assertTrue(movement.isDropDashCharged());

        player.setAir(false);
        player.setRolling(false);
        player.setDirection(Direction.RIGHT);
        player.setXSpeed((short) 0x200);
        player.setGSpeed((short) 0x200);
        land();
        assertEquals((short) (0x200 / 4 + 0x800), player.getGSpeed());
        assertTrue(player.getRolling());
        assertFalse(movement.isDropDashCharged());
    }

    @Test
    void releasingBeforeLandingCancels() throws Exception {
        chargeFully();
        input(false, false);
        invoke("doJumpHeight");
        assertFalse(movement.isDropDashCharged());
        player.setAir(false);
        player.setRolling(false);
        player.setGSpeed((short) 0x100);
        land();
        assertEquals((short) 0x100, player.getGSpeed());
        assertFalse(player.getRolling());
    }

    @Test
    void optionOffNeverCharges() throws Exception {
        GameServices.configuration().setSessionOverride(SonicConfiguration.GAMEPLAY_DROP_DASH, false);
        chargeFully();
        assertFalse(movement.isDropDashCharged());
    }

    @Test
    void tailsNeverCharges() throws Exception {
        use(new Tails("tails", (short) 0x100, (short) 0x100));
        chargeFully();
        assertFalse(movement.isDropDashCharged());
    }

    private void use(AbstractPlayableSprite sprite) throws Exception {
        player = sprite;
        movement = new PlayableSpriteMovement(player);
        Field field = AbstractPlayableSprite.class.getDeclaredField("gameRules");
        field.setAccessible(true);
        field.set(player, GameRules.SONIC_2);
    }

    private void chargeFully() throws Exception {
        player.setAir(true);
        player.setJumping(true);
        player.setRolling(true);
        player.setYSpeed((short) -0x200);
        input(true, false); // held since the jump
        invoke("doJumpHeight");
        input(false, false); // released
        invoke("doJumpHeight");
        input(true, true); // pressed again
        invoke("doJumpHeight");
        for (int i = 0; i < PlayableSpriteMovement.DROP_DASH_CHARGE_FRAMES; i++) {
            input(true, false);
            invoke("doJumpHeight");
        }
    }

    private void land() throws Exception {
        Method method = PlayableSpriteMovement.class.getDeclaredMethod("applyDropDashLanding", boolean.class);
        method.setAccessible(true);
        method.invoke(movement, false);
    }

    private void input(boolean held, boolean edge) throws Exception {
        player.setJumpInputPressed(held, edge);
        Method store = PlayableSpriteMovement.class.getDeclaredMethod("storeInputState",
                boolean.class, boolean.class, boolean.class, boolean.class, boolean.class);
        store.setAccessible(true);
        store.invoke(movement, false, false, false, false, held);
    }

    private void invoke(String name) throws Exception {
        Method method = PlayableSpriteMovement.class.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(movement);
    }
}
