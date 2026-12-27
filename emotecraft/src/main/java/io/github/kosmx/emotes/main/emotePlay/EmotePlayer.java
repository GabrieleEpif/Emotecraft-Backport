// Modified for Minecraft 1.19.2 Fabric by Vorian, 2026-12-22.
package io.github.kosmx.emotes.main.emotePlay;

import com.zigythebird.playeranim.animation.PlayerAnimationController;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import com.zigythebird.playeranimcore.animation.keyframe.event.CustomKeyFrameEvents;
import com.zigythebird.playeranimcore.animation.keyframe.event.data.KeyFrameData;
import com.zigythebird.playeranimcore.enums.PlayState;
import com.zigythebird.playeranimcore.enums.State;
import io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod;

import net.minecraft.client.option.Perspective;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.entity.player.PlayerEntity;
import net.raphimc.noteblocklib.model.song.Song;
import org.jetbrains.annotations.Nullable;

/**
 * Modified keyframe animation player to play songs with animations
 */
public class EmotePlayer extends PlayerAnimationController {
    @Nullable
    private MinecraftNbsPlayer song;

    public boolean forced;
    public boolean perspective = false;
    public boolean muteNbs = false;

    public EmotePlayer(PlayerEntity avatar) {
        super(avatar, (controller, state, animSetter) -> PlayState.STOP);
        setFirstPersonMode(com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode.THIRD_PERSON_MODEL);
        var hands = new com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration(true, true, true, true);
        setFirstPersonConfigurationHandler(controller ->
                hands.setShowArmor(EmotecraftClientFabricMod.config().firstPersonArmor.get()));
    }

    @Override
    protected void setAnimation(RawAnimation rawAnimation, float startAnimFrom) {
        State state = getAnimationState();
        super.setAnimation(rawAnimation, startAnimFrom);
        // Only restore the previous state (e.g. PAUSED) while the controller is still
        // actually playing. If super.setAnimation stopped it (currentAnimation == null),
        // keep STOPPED instead of resurrecting RUNNING with no animation, which would
        // crash processCurrentAnimation with a NullPointerException.
        if (getCurrentAnimationInstance() != null) this.animationState = state;
    }

    @Override
    protected void setupNewAnimation() {
        super.setupNewAnimation();

        Animation emote = getCurrentAnimationInstance();

        if (this.song != null) this.song.stop();
        this.song = emote != null && emote.data().getRaw("song") instanceof Song track
                ? new MinecraftNbsPlayer(this, track) : null;
    }

    @Override
    public void stop() {
        super.stop();
        stopTriggeredAnimation();
        this.animationQueue.clear();
        internalStop();
    }

    @Override
    public void process(AnimationData state) {
        super.process(state);
        if (!this.animationState.isActive()) internalStop();
    }

    private void internalStop() {
        Perspective changeTo = EmotecraftClientFabricMod.config().cameraType.get();
        if (this.perspective && !changeTo.isFirstPerson() && MinecraftClient.getInstance().options.getPerspective() == changeTo) {
            MinecraftClient.getInstance().options.setPerspective(Perspective.FIRST_PERSON);
            this.perspective = false;
        }
        if (this.song != null) this.song.stop();
    }

    /**
     * Is emotePlayer running
     *
     * @param emote EmotePlayer, can be null
     * @return is running
     */
    public static boolean isRunningEmote(@Nullable EmotePlayer emote) {
        return emote != null && emote.isActive();
    }

    @Override
    protected <T extends KeyFrameData> void handleCustomKeyframe(T[] keyframes, CustomKeyFrameEvents.@Nullable CustomKeyFrameHandler<T> main, CustomKeyFrameEvents.CustomKeyFrameHandler<T> event, float animationTick, AnimationData animationData) {
        if (muteNbs) return;
        super.handleCustomKeyframe(keyframes, main, event, animationTick, animationData);
    }

    @Override
    protected void applyCustomPivotPoints() {
        if (this.song != null && !this.song.isFirstSongPlayed() && isActive() && !this.song.isRunning() && !this.muteNbs) {
            if (EmotecraftClientFabricMod.config().displayNowPlaying.get() && !this.muteNbs) {
                String nowPlaying = this.song.getNowPlaying();
                if (nowPlaying != null) MinecraftClient.getInstance().inGameHud.setRecordPlayingOverlay(Text.literal(nowPlaying));
            }
            this.song.setPaused(getAnimationState() == State.PAUSED);
            this.song.start();
        }
        super.applyCustomPivotPoints();
    }

    @Override
    public void pause() {
        super.pause();
        if (this.song != null) this.song.setPaused(true);
    }

    @Override
    public void unpause() {
        super.unpause();
        if (this.song != null) this.song.setPaused(false);
    }
}
