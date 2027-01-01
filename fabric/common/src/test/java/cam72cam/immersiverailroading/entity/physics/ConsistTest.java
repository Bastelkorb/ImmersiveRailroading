package cam72cam.immersiverailroading.entity.physics;

import cam72cam.immersiverailroading.Blank;
import cam72cam.immersiverailroading.entity.physics.Consist.Linkage;
import cam72cam.immersiverailroading.entity.physics.Consist.Particle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The simulation of the forces in a train, in the same steps as {@link Consist#iterate}. */
class ConsistTest {
    private static final double STEP = 1 / 800.0;

    private static Particle car(double position, double mass, double velocity, double force, double friction) {
        Particle car = Blank.of(Particle.class);
        car.state = Blank.of(SimulationState.class);
        car.direction = 1;
        car.position_M = car.initial_position_M = position;
        car.mass_Kg = mass;
        car.velocity_M_S = velocity;
        car.force_KgM_S_S = force;
        car.friction_KgM_S_S = friction;
        return car;
    }

    private static void link(Particle prev, Particle next, double min, double max, boolean coupled) {
        Linkage link = new Linkage(prev, next);
        link.minDistance_M = min;
        link.maxDistance_M = max;
        link.coupled = coupled;
        prev.nextLink = link;
        next.prevLink = link;
    }

    private static void run(double seconds, Particle... cars) {
        List<Particle> particles = List.of(cars);
        for (int i = 0; i < Math.round(seconds / STEP); i++) {
            particles.forEach(Particle::setup);
            particles.forEach(p -> p.computeVelocity(STEP));
            particles.forEach(p -> p.applyFriction(STEP));
            particles.forEach(Particle::processCollisions);
            particles.forEach(p -> p.applyFriction(STEP));
            particles.forEach(p -> p.computePosition(STEP));
        }
    }

    @Test
    void locomotiveAcceleratesTheWholeTrain() {
        Particle locomotive = car(0, 80_000, 0, 100_000, 0);
        Particle first = car(10, 20_000, 0, 0, 0);
        Particle second = car(20, 20_000, 0, 0, 0);
        link(locomotive, first, 10, 10, true);
        link(first, second, 10, 10, true);
        run(3, locomotive, first, second);
        for (Particle car : List.of(locomotive, first, second)) {
            assertEquals(100_000.0 / 120_000 * 3, car.velocity_M_S, 1e-6);
        }
        assertEquals(20, second.position_M - locomotive.position_M, 1e-3);
    }

    @Test
    void frictionSlowsDownAndNeverReverses() {
        Particle car = car(0, 10_000, 1, 0, 10_000);
        run(0.5, car);
        assertEquals(0.5, car.velocity_M_S, 0.01);
        run(1.5, car);
        assertEquals(0, car.velocity_M_S, 1e-9);
        assertEquals(0.5, car.position_M, 0.01);
    }

    @ParameterizedTest
    @ValueSource(doubles = {5_000, -5_000})
    void brakesHoldOnAGrade(double force) {
        Particle car = car(0, 10_000, 0, force, 10_000);
        run(2, car);
        assertEquals(0, car.velocity_M_S, 1e-9);
        assertEquals(0, car.position_M, 1e-6);
    }

    @Test
    void weakBrakesDoNotHoldOnAGrade() {
        Particle car = car(0, 10_000, 0, 15_000, 10_000);
        run(2, car);
        assertEquals(1, car.velocity_M_S, 0.01);
    }

    @Test
    void collisionKeepsTheMomentum() {
        Particle moving = car(0, 10_000, 5, 0, 0);
        Particle standing = car(10, 30_000, 0, 0, 0);
        link(moving, standing, 10, 10.5, false);
        run(STEP, moving, standing);
        assertEquals(50_000, moving.mass_Kg * moving.velocity_M_S + standing.mass_Kg * standing.velocity_M_S, 1e-6);
        assertTrue(standing.velocity_M_S > moving.velocity_M_S);
        assertTrue(moving.state.collided > 0);
    }

    @Test
    void couplerPullsOnceItsSlackIsUsedUp() {
        Particle car = car(0, 20_000, 0, 0, 0);
        Particle locomotive = car(10, 80_000, 0, 80_000, 0);
        link(car, locomotive, 10, 10.5, true);
        run(0.5, car, locomotive);
        assertEquals(0, car.velocity_M_S, 1e-9);
        assertEquals(0.5, locomotive.velocity_M_S, 0.01);
        run(4, car, locomotive);
        assertTrue(car.velocity_M_S > 1);
        assertEquals(10.5, locomotive.position_M - car.position_M, 0.01);
    }

    @Test
    void openCouplerLeavesTheCarBehind() {
        Particle car = car(0, 20_000, 0, 0, 0);
        Particle locomotive = car(10, 80_000, 0, 80_000, 0);
        link(car, locomotive, 10, 10.5, false);
        run(3, car, locomotive);
        assertEquals(0, car.position_M, 1e-9);
        assertEquals(3, locomotive.velocity_M_S, 0.01);
    }
}
