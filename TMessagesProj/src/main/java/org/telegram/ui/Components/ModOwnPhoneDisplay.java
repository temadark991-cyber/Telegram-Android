package org.telegram.ui.Components;

import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tlgen.TLGen_User;
import org.telegram.utils.settings.SharedSettings;

/** Display-only substitution for the phone fallback in our passive own-profile headers. */
public final class ModOwnPhoneDisplay {

    private ModOwnPhoneDisplay() {}

    public static String getUserName(TLGen_User user, long ownId) {
        if (BuildConfig.PRIVATE_MOD && SharedSettings.maskOwnPhoneNumber.get() &&
                user != null && ownId != 0 && user.id == ownId && !UserObject.isDeleted(user) &&
                !TextUtils.isEmpty(user.phone)) {
            // Match UserObject's empty-name test, not the formatted string: a real display name
            // must remain untouched, even if it happens to contain digits or resemble a phone.
            String name = AndroidUtilities.removeRTL(AndroidUtilities.removeDiacritics(
                    ContactsController.formatName(user.first_name, user.last_name)));
            if (name.length() == 0) {
                return LocaleController.getString(R.string.ModOwnPhoneNumberMasked);
            }
        }
        return UserObject.getUserName(user);
    }
}
