// Unofficial backport by Vorian, 2026-12-27.
package com.zigythebird.playeranim;

/** The modern LevelRenderState clears its list at the end of renderLevel.
 *  In 1.19.2 counts are final only once the immediate entity loop has finished. */
final class EntityPass {
    private Object world;
    private int complete;
    private boolean drawing;

    void begin(Object currentWorld) {
        if (world != currentWorld) {
            complete = 0;
            world = currentWorld;
        }
        drawing = true;
    }

    void submitted(int count) {
        complete = count;
    }

    int count() {
        return drawing ? complete : 0;
    }

    void end() {
        drawing = false;
    }

    void disconnect() {
        world = null;
        drawing = false;
        complete = 0;
    }
}
