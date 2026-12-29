// Modified for Fabric 1.19.2 by Vorian, 2026-12-22.
package io.github.kosmx.emotes.common.network.objects;

import com.zigythebird.playeranimcore.animation.ExtraAnimationData;
import com.zigythebird.playeranimcore.enums.AnimationFormat;
import com.zigythebird.playeranimcore.network.AnimationBinary;
import io.github.kosmx.emotes.common.network.PacketConfig;
import io.netty.buffer.ByteBuf;

public class NewAnimPacket extends AbstractNetworkPacket {
    @Override
    public byte getID() {
        return PacketConfig.NEW_ANIMATION_FORMAT;
    }

    @Override
    public byte getVer() {
        return AnimationBinary.CURRENT_VERSION;
    }

    @Override
    public void read(ByteBuf buf, NetData config, byte version) {
        config.tick = buf.readFloat();
        config.emoteData = AnimationBinary.read(buf, version);
        // PAL elides true on read. The legacy writer would infer false for
        // Player Animator clips and drop the final key as a sentinel.
        var metadata = config.emoteData.data();
        if (version > 1 && metadata.getRaw(ExtraAnimationData.FORMAT_KEY) == AnimationFormat.PLAYER_ANIMATOR
                && !metadata.has(ExtraAnimationData.EASING_BEFORE_KEY))
            metadata.put(ExtraAnimationData.EASING_BEFORE_KEY, true);
        config.valid = true; // The PAL reader applied AnimationLimits.check.
    }

    @Override
    public void write(ByteBuf buf, NetData config, byte version) {
        assert config.emoteData != null;

        buf.writeFloat(config.tick);
        AnimationBinary.write(buf, version, config.emoteData);
    }

    @Override
    public boolean doWrite(NetData data) {
        return data.emoteData != null && data.stopEmoteID == null && data.versions.containsKey(PacketConfig.NEW_ANIMATION_FORMAT);
    }
}
