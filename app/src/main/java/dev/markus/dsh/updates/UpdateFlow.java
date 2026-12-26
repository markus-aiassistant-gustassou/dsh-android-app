package dev.markus.dsh.updates;

import dev.markus.dsh.R;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import java.io.File;





/**
 * Fluxo de verificação, download e instalação de uma versão nova do APK.
 */
public final class UpdateFlow {

    private static final int REQ_INSTALL_PERMISSION = 2003;
    private static final String STATE_PENDING_UPDATE_FILE =
            "update.pendingUpdateFile";

    private final Activity activity;
    private final String currentVersion;
    private final Runnable onNoticeChanged;
    private AlertDialog updateDialog;
    private AlertDialog noticeDialog;
    private TextView updateProgressText;
    private LinearProgressIndicator updateProgressBar;
    private UpdateDownloader.Task updateTask;
    private UpdateChecker.Task checkTask;
    private File pendingUpdateFile;
    private boolean updateChecking;
    private boolean updateCancelled;
    private int updateGeneration;

    public UpdateFlow(Activity activity, String currentVersion) {
        this(activity, currentVersion, null);
    }

    public UpdateFlow(Activity activity, String currentVersion, Runnable onNoticeChanged) {
        this.activity = activity;
        this.currentVersion = currentVersion;
        this.onNoticeChanged = onNoticeChanged;
    }

    public void checkForUpdates() {
        if (updateChecking || updateTask != null) {
            return;
        }
        UpdateNoticeManager.cancelInFlightCheck();
        updateChecking = true;
        showUpdateProgress(activity.getString(R.string.update_checking), true, false);
        checkTask = UpdateChecker.check(activity, new UpdateChecker.Callback() {
            @Override
            public void onUpdate(UpdateRelease release) {
                checkTask = null;
                updateChecking = false;
                UpdateNoticeManager.recordUpdateAvailable(activity, release);
                UpdateNoticeManager.syncUpdateNotification(activity);
                notifyNoticeChanged();
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                dismissUpdateDialog();
                showUpdateAvailable(release);
            }

            @Override
            public void onUpToDate(String version) {
                checkTask = null;
                updateChecking = false;
                UpdateNoticeManager.recordUpToDate(activity);
                notifyNoticeChanged();
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                dismissUpdateDialog();
                Toast.makeText(activity,
                        activity.getString(R.string.update_up_to_date,
                                version.isEmpty() ? currentVersion : version),
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(int messageRes) {
                checkTask = null;
                updateChecking = false;
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                dismissUpdateDialog();
                showUpdateError(messageRes);
            }
        });
    }

    public void showAvailableUpdate(UpdateRelease release) {
        if (release == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (updateChecking || updateTask != null) {
            return;
        }
        dismissUpdateDialog();
        showUpdateAvailable(release);
    }

    private void notifyNoticeChanged() {
        if (onNoticeChanged != null) {
            onNoticeChanged.run();
        }
    }

    public void onDestroy() {
        updateCancelled = true;
        updateGeneration++;
        if (checkTask != null) {
            checkTask.cancel();
            checkTask = null;
        }
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        dismissUpdateDialog();
        dismissNoticeDialog();
    }

    public void savePendingState(Bundle outState) {
        if (outState != null && pendingUpdateFile != null) {
            outState.putString(STATE_PENDING_UPDATE_FILE,
                    pendingUpdateFile.getAbsolutePath());
        }
    }

    public void restorePendingState(Bundle savedInstanceState) {
        if (savedInstanceState == null || pendingUpdateFile != null) {
            return;
        }
        String path = savedInstanceState.getString(STATE_PENDING_UPDATE_FILE);
        if (path == null || path.isEmpty()) {
            return;
        }
        File updates = new File(activity.getCacheDir(), "updates");
        File restored = UpdateDownloader.resolveUpdateFile(updates, path);
        if (restored != null) {
            pendingUpdateFile = restored;
        }
    }

    public boolean onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_INSTALL_PERMISSION) {
            return false;
        }
        if (activity.getPackageManager().canRequestPackageInstalls()
                && pendingUpdateFile != null) {
            File file = pendingUpdateFile;
            pendingUpdateFile = null;
            installApk(file);
        } else {
            pendingUpdateFile = null;
            Toast.makeText(activity, R.string.update_permission_needed,
                    Toast.LENGTH_LONG).show();
        }
        return true;
    }

    private void showUpdateAvailable(UpdateRelease release) {
        String notes = release.notes == null ? "" : release.notes.trim();
        if (notes.length() > 600) {
            notes = notes.substring(0, 599) + "…";
        }
        String message = notes.isEmpty()
                ? activity.getString(R.string.update_available_message_no_notes, release.version)
                : activity.getString(R.string.update_available_message, release.version, notes);
        dismissNoticeDialog();
        noticeDialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.update_available_title)
                .setMessage(message)
                .setPositiveButton(R.string.btn_download_install,
                        (dialog, which) -> downloadUpdate(release))
                .setNeutralButton(R.string.btn_open_release,
                        (dialog, which) -> openReleasePage(release.releaseUrl))
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        noticeDialog.setOnDismissListener(dialog -> {
            if (noticeDialog == dialog) {
                noticeDialog = null;
            }
        });
        noticeDialog.show();
    }

    private void downloadUpdate(UpdateRelease release) {
        updateCancelled = false;
        final int generation = ++updateGeneration;
        showUpdateProgress(activity.getString(R.string.update_downloading, release.version),
                false, true);
        updateTask = UpdateDownloader.start(activity, release,
                new UpdateDownloader.Listener() {
                    @Override
                    public void onProgress(int percent) {
                        if (generation != updateGeneration || updateCancelled
                                || updateProgressBar == null) {
                            return;
                        }
                        if (percent < 0) {
                            updateProgressBar.setIndeterminate(true);
                            updateProgressText.setText(activity.getString(
                                    R.string.update_downloading, release.version));
                        } else {
                            updateProgressBar.setIndeterminate(false);
                            updateProgressBar.setProgress(percent);
                            updateProgressText.setText(activity.getString(
                                    R.string.update_downloading_progress,
                                    release.version, percent));
                        }
                    }

                    @Override
                    public void onComplete(File file) {
                        if (generation != updateGeneration || updateCancelled) {
                            return;
                        }
                        updateTask = null;
                        if (activity.isFinishing() || activity.isDestroyed()) {
                            return;
                        }
                        dismissUpdateDialog();
                        pendingUpdateFile = file;
                        requestInstall(file);
                    }

                    @Override
                    public void onError(int messageRes) {
                        if (generation != updateGeneration || updateCancelled) {
                            return;
                        }
                        updateTask = null;
                        if (activity.isFinishing() || activity.isDestroyed()) {
                            return;
                        }
                        dismissUpdateDialog();
                        showUpdateError(messageRes);
                    }
                });
    }

    private void showUpdateProgress(String message, boolean indeterminate,
                                    boolean cancelable) {
        dismissUpdateDialog();
        View view = activity.getLayoutInflater().inflate(
                R.layout.dialog_update_progress, null);
        updateProgressText = view.findViewById(R.id.updateProgressText);
        updateProgressBar = view.findViewById(R.id.updateProgressBar);
        updateProgressText.setText(message);
        updateProgressBar.setIndeterminate(indeterminate);
        updateProgressBar.setProgress(0);
        updateDialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.update_progress_title)
                .setView(view)
                .setCancelable(cancelable)
                .create();
        if (cancelable) {
            updateDialog.setOnCancelListener(dialog -> cancelUpdateDownload());
        }
        updateDialog.show();
    }

    private void cancelUpdateDownload() {
        updateCancelled = true;
        updateGeneration++;
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        dismissUpdateDialog();
    }

    private void showUpdateError(int messageRes) {
        dismissNoticeDialog();
        noticeDialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.update_error_title)
                .setMessage(messageRes)
                .setPositiveButton(R.string.btn_open_release,
                        (dialog, which) -> openReleasePage(UpdateChecker.RELEASES_URL))
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        noticeDialog.setOnDismissListener(dialog -> {
            if (noticeDialog == dialog) {
                noticeDialog = null;
            }
        });
        noticeDialog.show();
    }

    private void openReleasePage(String url) {
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception error) {
            Toast.makeText(activity, R.string.toast_link, Toast.LENGTH_SHORT).show();
        }
    }

    private void requestInstall(File file) {
        if (!activity.getPackageManager().canRequestPackageInstalls()) {
            pendingUpdateFile = file;
            try {
                activity.startActivityForResult(new Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + activity.getPackageName())),
                        REQ_INSTALL_PERMISSION);
            } catch (Exception error) {
                pendingUpdateFile = null;
                showUpdateError(R.string.update_install_permission_failed);
            }
            return;
        }
        installApk(file);
    }

    private void installApk(File file) {
        try {
            Uri uri = FileProvider.getUriForFile(activity,
                    activity.getPackageName() + ".fileprovider", file);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
            pendingUpdateFile = null;
        } catch (Exception error) {
            showUpdateError(R.string.update_install_failed);
        }
    }

    private void dismissUpdateDialog() {
        if (updateDialog != null) {
            if (updateDialog.isShowing()) {
                updateDialog.dismiss();
            }
            updateDialog = null;
        }
        updateProgressText = null;
        updateProgressBar = null;
    }

    private void dismissNoticeDialog() {
        if (noticeDialog != null) {
            if (noticeDialog.isShowing()) {
                noticeDialog.dismiss();
            }
            noticeDialog = null;
        }
    }
}
