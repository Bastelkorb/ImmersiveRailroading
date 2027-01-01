package cam72cam.immersiverailroading.entity.physics.chrono;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plays the clocks of server and client against each other */
public class ClientChronoStateTest {
    private double client = 0;
    private double skew = 1;
    private double known = 0;

    /**
     * @param speed of the server, 1 is 20 ticks per second
     * @param reported what the server says about its speed
     * @return largest step of the client clock
     */
    private double play(int ticks, double[] server, double speed, double reported) {
        double largest = 0;
        for (int i = 0; i < ticks; i++) {
            double before = server[0];
            server[0] += speed;
            if (Math.floor(server[0] / 5) > Math.floor(before / 5)) {
                known = Math.floor(server[0] / 5) * 5;
                skew = Math.max(0, reported + ClientChronoState.correction(known - client));
            }
            double last = client;
            client = ClientChronoState.advance(client, skew, known);
            assertTrue(client >= last, "The clock went back");
            largest = Math.max(largest, client - last);
        }
        return largest;
    }

    @Test
    public void staysClose() {
        double[] server = {0};
        assertTrue(play(400, server, 1, 1) < 1.1);
        assertEquals(server[0], client, 1.5);
    }

    @Test
    public void slowServer() {
        double[] server = {0};
        play(100, server, 1, 1);
        play(400, server, 0.5, 0.5);
        assertEquals(server[0], client, 2.5);
        // The server does not notice that it is slow if others take the time of the processor
        play(400, server, 0.5, 1);
        assertEquals(server[0], client, 6);
    }

    @Test
    public void continuesSmoothlyAfterALag() {
        double[] server = {0};
        play(100, server, 1, 1);
        play(40, server, 0, 1);
        assertTrue(client - server[0] < 7, "The client is " + (client - server[0]) + " ahead");
        // 40 ticks missing, the server catches up twice as fast
        double largest = play(40, server, 2, 1);
        largest = Math.max(largest, play(200, server, 1, 1));
        assertTrue(largest <= 1.55, "Jumps by " + largest);
        assertEquals(server[0], client, 2);
    }
}
