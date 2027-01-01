package org.telegram.messenger;

import android.app.backup.BackupAgentHelper;
import android.app.backup.BackupManager;
import android.app.backup.FullBackupDataOutput;
import android.app.backup.SharedPreferencesBackupHelper;

import java.io.IOException;

public class BackupAgent extends BackupAgentHelper {

    private static BackupManager backupManager;

    @Override
    public void onCreate() {
        if (BuildConfig.PRIVATE_MOD) {
            // Do not register the saved-token backup/restore helper in private builds.
            return;
        }
        SharedPreferencesBackupHelper helper = new SharedPreferencesBackupHelper(this, "saved_tokens", "saved_tokens_login");
        addHelper("prefs", helper);
    }

    @Override
    public void onFullBackup(FullBackupDataOutput data) throws IOException {
        if (!BuildConfig.PRIVATE_MOD) {
            super.onFullBackup(data);
        }
    }

    public static void requestBackup() {
        if (BuildConfig.PRIVATE_MOD) {
            return;
        }
        if (backupManager == null) {
            backupManager = new BackupManager(ApplicationLoader.applicationContext);
        }
        backupManager.dataChanged();
    }
}
