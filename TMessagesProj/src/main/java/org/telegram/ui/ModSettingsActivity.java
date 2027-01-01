package org.telegram.ui;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.utils.settings.SharedSettings;

import java.util.ArrayList;

/** Device-local settings available only in the isolated private mod. */
public class ModSettingsActivity extends UniversalFragment {

    private static final int ID_HIDE_OUTGOING_TYPING = 1;
    private static final int ID_CONFIRM_OUTGOING_CALL = 2;
    private static final int ID_CONFIRM_QUICK_MEDIA_SEND = 3;
    private static final int ID_HIDE_MAIN_STORY_STRIP = 4;
    private static final int ID_DISABLE_DOUBLE_TAP_REACTIONS = 5;
    private static final int ID_MASK_OWN_PHONE_NUMBER = 6;
    private static final int ID_DISABLE_PULL_TO_NEXT = 7;
    private static final int ID_HIDE_KEYBOARD_ON_CHAT_DRAG = 8;

    @Override
    public boolean onFragmentCreate() {
        return BuildConfig.PRIVATE_MOD && super.onFragmentCreate();
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        return fragmentView;
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.ModSettings);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (!BuildConfig.PRIVATE_MOD) {
            return;
        }
        items.add(UItem.asCheck(ID_HIDE_OUTGOING_TYPING, getString(R.string.ModHideOutgoingTyping)).setChecked(SharedSettings.hideOutgoingTyping.get()));
        items.add(UItem.asShadow(getString(R.string.ModHideOutgoingTypingInfo)));
        items.add(UItem.asCheck(ID_CONFIRM_OUTGOING_CALL, getString(R.string.ModConfirmOutgoingCall)).setChecked(SharedSettings.confirmOutgoingCall.get()));
        items.add(UItem.asShadow(getString(R.string.ModConfirmOutgoingCallInfo)));
        items.add(UItem.asCheck(ID_CONFIRM_QUICK_MEDIA_SEND, getString(R.string.ModConfirmQuickMediaSend)).setChecked(SharedSettings.confirmQuickMediaSend.get()));
        items.add(UItem.asShadow(getString(R.string.ModConfirmQuickMediaSendInfo)));
        items.add(UItem.asCheck(ID_HIDE_MAIN_STORY_STRIP, getString(R.string.ModHideMainStoryStrip)).setChecked(SharedSettings.hideMainStoryStrip.get()));
        items.add(UItem.asShadow(getString(R.string.ModHideMainStoryStripInfo)));
        items.add(UItem.asCheck(ID_DISABLE_DOUBLE_TAP_REACTIONS, getString(R.string.ModDisableDoubleTapReactions)).setChecked(SharedSettings.disableDoubleTapReactions.get()));
        items.add(UItem.asShadow(getString(R.string.ModDisableDoubleTapReactionsInfo)));
        items.add(UItem.asCheck(ID_MASK_OWN_PHONE_NUMBER, getString(R.string.ModMaskOwnPhoneNumber)).setChecked(SharedSettings.maskOwnPhoneNumber.get()));
        items.add(UItem.asShadow(getString(R.string.ModMaskOwnPhoneNumberInfo)));
        items.add(UItem.asCheck(ID_DISABLE_PULL_TO_NEXT, getString(R.string.ModDisablePullToNext)).setChecked(SharedSettings.isPullToNextDisabled()));
        items.add(UItem.asShadow(getString(R.string.ModDisablePullToNextInfo)));
        items.add(UItem.asCheck(ID_HIDE_KEYBOARD_ON_CHAT_DRAG, getString(R.string.ModHideKeyboardOnChatDrag)).setChecked(SharedSettings.hideKeyboardOnChatDrag.get()));
        items.add(UItem.asShadow(getString(R.string.ModHideKeyboardOnChatDragInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (!BuildConfig.PRIVATE_MOD) {
            return;
        }
        switch (item.id) {
            case ID_HIDE_OUTGOING_TYPING:
                SharedSettings.hideOutgoingTyping.toggle();
                break;
            case ID_CONFIRM_OUTGOING_CALL:
                SharedSettings.confirmOutgoingCall.toggle();
                break;
            case ID_CONFIRM_QUICK_MEDIA_SEND:
                SharedSettings.confirmQuickMediaSend.toggle();
                break;
            case ID_HIDE_MAIN_STORY_STRIP:
                SharedSettings.hideMainStoryStrip.toggle();
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.modStoryStripChanged);
                break;
            case ID_DISABLE_DOUBLE_TAP_REACTIONS:
                SharedSettings.disableDoubleTapReactions.toggle();
                break;
            case ID_MASK_OWN_PHONE_NUMBER:
                SharedSettings.maskOwnPhoneNumber.toggle();
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.modOwnPhoneMaskChanged);
                break;
            case ID_DISABLE_PULL_TO_NEXT:
                boolean pullToNextDisabled = SharedSettings.toggleDisablePullToNext();
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.modPullToNextChanged,
                        pullToNextDisabled, SharedSettings.getPullToNextRevision());
                break;
            case ID_HIDE_KEYBOARD_ON_CHAT_DRAG:
                SharedSettings.hideKeyboardOnChatDrag.toggle();
                break;
            default:
                return;
        }
        listView.adapter.update(true);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
