package org.telegram.messenger;

import androidx.annotation.IntDef;
import androidx.annotation.Keep;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;

import org.telegram.tgnet.ConnectionsManager;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/** Foreground test: no remote push receiver, registration, decryption or payload logging. */
@Keep
public class PushListenerController {
    public static final int PUSH_TYPE_FIREBASE = 2,
        PUSH_TYPE_HUAWEI = 13;

    @Retention(RetentionPolicy.SOURCE)
    @IntDef({PUSH_TYPE_FIREBASE, PUSH_TYPE_HUAWEI})
    public @interface PushType {}

    public static final int NOTIFICATION_ID = 1;

    public static void sendRegistrationToServer(@PushType int pushType, String token) {
        // Ignore all tokens. The existing no-services status is not a push registration.
        if (token == null) {
            Utilities.stageQueue.postRunnable(() ->
                ConnectionsManager.setRegId(null, PUSH_TYPE_FIREBASE, "__NO_GOOGLE_PLAY_SERVICES__"));
        }
    }

    public static void processRemoteMessage(@PushType int pushType, String data, long time) {
        // Foreground-only: discard any push input without decoding or logging it.
    }

    @Keep
    public interface IPushListenerServiceProvider {
        boolean hasServices();
        String getLogTitle();
        void onRequestPushToken();
        @PushType
        int getPushType();
    }

    public final static class GooglePushListenerServiceProvider implements IPushListenerServiceProvider {
        public final static GooglePushListenerServiceProvider INSTANCE = new GooglePushListenerServiceProvider();

        private Boolean hasServices;

        private GooglePushListenerServiceProvider() {}

        @Override
        public String getLogTitle() {
            return "Google Play Services";
        }

        @Override
        public int getPushType() {
            return PUSH_TYPE_FIREBASE;
        }

        @Override
        public void onRequestPushToken() {
            // Foreground-only: never initialize Firebase or request a registration token.
        }

        @Override
        public boolean hasServices() {
            if (hasServices == null) {
                try {
                    int resultCode = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(ApplicationLoader.applicationContext);
                    hasServices = resultCode == ConnectionResult.SUCCESS;
                } catch (Exception e) {
                    FileLog.e(e);
                    hasServices = false;
                }
            }
            return hasServices;
        }
    }
}
