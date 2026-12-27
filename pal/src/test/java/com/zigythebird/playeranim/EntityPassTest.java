package com.zigythebird.playeranim;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class EntityPassTest {
    @Test void noStaleActorsBetweenFramesOrWorlds() {
        var pass = new EntityPass();
        Object overworld = new Object();
        pass.begin(overworld);
        assertEquals(0, pass.count());
        pass.submitted(4);
        assertEquals(4, pass.count());
        pass.end();
        assertEquals(0, pass.count());
        pass.begin(overworld);
        assertEquals(4, pass.count());
        pass.submitted(2);
        assertEquals(2, pass.count());
        pass.end();
        pass.begin(new Object());
        assertEquals(0, pass.count());
        pass.submitted(7);
        pass.disconnect();
        assertEquals(0, pass.count());
        pass.begin(overworld);
        assertEquals(0, pass.count());
    }
}
