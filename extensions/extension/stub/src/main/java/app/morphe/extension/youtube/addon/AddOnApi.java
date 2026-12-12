package app.morphe.extension.youtube.addon;

import android.view.View;

import java.util.function.Consumer;
import java.util.function.LongConsumer;

import app.morphe.extension.shared.settings.BooleanSetting;
import app.morphe.extension.youtube.shared.VideoState;
import app.morphe.extension.youtube.videoplayer.LegacyPlayerControlButton;

public final class AddOnApi {
    public static void addPlayerOverlayButtonsListener(Consumer<View> listener) {
    }

    public static void addLegacyPlayerControlsListener(Consumer<View> listener) {
    }

    public static void addNewVideoStartedListener(Runnable listener) {
    }

    public static void addVideoIdListener(Consumer<String> listener) {
    }

    public static void addVideoStateListener(Consumer<VideoState> listener) {
    }

    public static void addVideoTimeListener(LongConsumer listener) {
    }

    public static LegacyPlayerControlButton createLegacyButton(String addOnId, View controlsView, String drawableName,
                                                               BooleanSetting setting, View.OnClickListener onClickListener,
                                                               View.OnLongClickListener onLongClickListener) {
        return null;
    }
}
