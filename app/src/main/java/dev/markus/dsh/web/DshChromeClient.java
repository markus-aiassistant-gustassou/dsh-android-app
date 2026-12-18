package dev.markus.dsh.web;

import android.net.Uri;
import android.content.pm.ApplicationInfo;
import android.util.Log;
import android.webkit.ConsoleMessage;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import dev.markus.dsh.main.MainActivity;



/**
 * Progresso, console e seletor de arquivos do WebView.
 */
public final class DshChromeClient extends WebChromeClient {

    private static final String TAG = "DSH";

    private final MainActivity activity;

    public DshChromeClient(MainActivity activity) {
        this.activity = activity;
    }

    @Override
    public void onProgressChanged(WebView view, int newProgress) {
        activity.onProgress(newProgress);
    }

    @Override
    public boolean onConsoleMessage(ConsoleMessage message) {
        boolean debuggable = (activity.getApplicationInfo().flags
                & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (debuggable) {
            Log.d(TAG, "console: " + message.message() + " (" + message.lineNumber() + ")");
        }
        return true;
    }

    @Override
    public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                     FileChooserParams params) {
        return activity.onFileChooser(callback, params);
    }
}
