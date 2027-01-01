package org.telegram.utils.settings;

import android.os.Build;

import org.telegram.ui.ActionBar.SimpleActionBarDoneButton;
import org.telegram.utils.recorder.round.RoundVideoSession;
import org.telegram.utils.recorder.audio.AudioRecordingSession;

public final class SharedSettings {

    public static final EnumSetting<AudioRecordingSession.NoiseSuppression> audioRecorderNoiseSuppression =
        EnumSetting.of("audio_recorder_noise_suppression", AudioRecordingSession.NoiseSuppression.DISABLED);

    public static final EnumSetting<RoundVideoSession.OutputResolution> roundVideoOutputResolution =
        EnumSetting.of("round_video_output_resolution", RoundVideoSession.OutputResolution.P480);

    public static final EnumSetting<RoundVideoSession.CameraResolution> roundVideoCameraResolution =
        EnumSetting.of("round_video_camera_resolution", RoundVideoSession.CameraResolution.HIGH);

    public static final EnumSetting<RoundVideoSession.FrameRate> roundVideoFrameRate =
        EnumSetting.of("round_video_frame_rate", RoundVideoSession.FrameRate.FPS_30);

    public static final IntSetting roundVideoVideoBitrate =
        IntSetting.of("round_video_video_bitrate", 1_200_000);

    public static final BooleanSetting roundVideoComposition =
        BooleanSetting.of("round_video_composition", true);

    public static final EnumSetting<RoundVideoSession.CameraFacing> roundVideoLastCamera =
        EnumSetting.of("round_video_last_camera", RoundVideoSession.CameraFacing.FRONT);

    public static final EnumSetting<SimpleActionBarDoneButton.Style> headerDoneButtonStyle =
        EnumSetting.of("header_done_button_style", SimpleActionBarDoneButton.Style.GLASS);

    public static final EnumSetting<SimpleActionBarDoneButton.Shape> headerDoneButtonShape =
        EnumSetting.of("header_done_button_shape", SimpleActionBarDoneButton.Shape.TEXT);

    public static final BooleanSetting backgroundOptimization =
        BooleanSetting.of("mod_background_optimization", isGalaxyM33(Build.MANUFACTURER, Build.MODEL));

    public static final BooleanSetting hideOutgoingTyping =
        BooleanSetting.of("mod_hide_outgoing_typing", false);

    public static final BooleanSetting confirmOutgoingCall =
        BooleanSetting.of("mod_confirm_outgoing_call", false);

    public static final BooleanSetting confirmQuickMediaSend =
        BooleanSetting.of("mod_confirm_quick_media_send", false);

    public static final BooleanSetting hideMainStoryStrip =
        BooleanSetting.of("mod_hide_main_story_strip", false);

    public static final BooleanSetting disableDoubleTapReactions =
        BooleanSetting.of("mod_disable_double_tap_reactions", false);

    public static final BooleanSetting maskOwnPhoneNumber =
        BooleanSetting.of("mod_mask_own_phone_number", false);

    private static final BooleanSetting disablePullToNext =
        BooleanSetting.of("mod_disable_pull_to_next", false);
    private static volatile long pullToNextRevision;

    public static boolean isPullToNextDisabled() {
        return disablePullToNext.get();
    }

    /** Local revision changes synchronously with a setting toggle, independent of UI event delivery. */
    public static synchronized boolean toggleDisablePullToNext() {
        boolean disabled = disablePullToNext.toggle();
        pullToNextRevision++;
        return disabled;
    }

    public static long getPullToNextRevision() {
        return pullToNextRevision;
    }

    public static final BooleanSetting hideKeyboardOnChatDrag =
        BooleanSetting.of("mod_hide_keyboard_on_chat_drag", false);

    private static boolean isGalaxyM33(String manufacturer, String model) {
        return "samsung".equalsIgnoreCase(manufacturer) &&
            ("SM-M336B".equalsIgnoreCase(model) || "SM-M336B/DS".equalsIgnoreCase(model) ||
                "SM-M336BU".equalsIgnoreCase(model) || "SM-M336BU/DS".equalsIgnoreCase(model));
    }

    private SharedSettings() {
    }
}
