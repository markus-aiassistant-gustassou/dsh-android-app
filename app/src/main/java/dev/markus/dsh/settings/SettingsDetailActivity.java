package dev.markus.dsh.settings;

import dev.markus.dsh.R;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import dev.markus.dsh.DshApp;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.config.SettingsCatalog;
import dev.markus.dsh.diagnostics.DiagnosticsActivity;
import dev.markus.dsh.lock.AppLockGuard;
import dev.markus.dsh.lock.SecureScreen;
import dev.markus.dsh.main.MainActivityRef;
import dev.markus.dsh.notifications.NotifyService;
import dev.markus.dsh.ui.SwipeDismissLayout;
import dev.markus.dsh.ui.ThemeUtil;



/**
 * Página própria de uma seção de Configurar. A raiz guarda perfis, busca,
 * banner e diálogos; esta tela monta apenas o cartão recebido no intent.
 * Ações que moram na raiz voltam por resultado com EXTRA_ACTION.
 */
public class SettingsDetailActivity extends AppCompatActivity {

    public static final String EXTRA_CARD_ID = "cardId";
    public static final String EXTRA_FOCUS_KEY = "focusKey";
    public static final String EXTRA_ACTION = "action";

    private static final int REQ_NOTIF = 2002;
    private static final String STATE_SCROLL_Y = "scrollY";

    private SettingsPanel settingsPanel;
    private ScrollView scrollView;
    private ViewTreeObserver.OnGlobalLayoutListener focusLayoutListener;
    private AppLockGuard lockGuard;
    private Bundle pendingState;
    private boolean contentReady;
    private boolean appliedDark;
    private int appliedAccent;
    private SwipeDismissLayout swipeDismiss;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.applySwipeSettings(this);
        super.onCreate(savedInstanceState);
        ThemeUtil.applySwipeSystemBars(this);
        SecureScreen.apply(this);
        lockGuard = new AppLockGuard(this);
        lockGuard.restoreState(savedInstanceState);
        pendingState = savedInstanceState;
        if (lockGuard.blocksOnCreate()) {
            return;
        }
        buildContent(savedInstanceState);
    }

    private void buildContent(Bundle savedInstanceState) {
        pendingState = null;
        SecureScreen.apply(this);
        appliedDark = ThemeUtil.isDark(this);
        appliedAccent = ThemeUtil.accentIndex(this);
        SettingsCatalog.Card card = SettingsCatalog.cardById(
                getIntent().getStringExtra(EXTRA_CARD_ID));
        if (card == null) {
            finish();
            return;
        }
        setContentView(R.layout.activity_settings_detail);
        swipeDismiss = findViewById(R.id.settingsSwipe);
        swipeDismiss.setOnDismissListener(this::finishFromSwipe);
        applySettingsSwipe();
        scrollView = findViewById(R.id.detailScroll);
        findViewById(R.id.btnDetailBack).setOnClickListener(v -> finish());
        LinearLayout container = findViewById(R.id.detailContainer);
        settingsPanel = new SettingsPanel(this, container, new SettingsPanel.Listener() {
            @Override
            public void onModuleChanged(ModuleId id) {
                if (id == ModuleId.LOCK_SECURE_SCREEN || id == ModuleId.APP_LOCK) {
                    SecureScreen.apply(SettingsDetailActivity.this);
                }
                applySettingsSwipe();
                SetupActivity.applyModuleSideEffects(SettingsDetailActivity.this, id,
                        () -> MainActivityRef.applySettingsLive());
                MainActivityRef.applySettingsLive();
                if (settingsPanel != null) {
                    settingsPanel.refreshRows();
                    settingsPanel.refreshCardState();
                    settingsPanel.updateNotifyUi();
                }
            }

            @Override
            public void onOptionChanged() {
                if (settingsPanel != null) {
                    settingsPanel.refreshCardState();
                }
                MainActivityRef.applySettingsLive();
            }

            @Override
            public void onThemeChanged() {
                if (ThemeUtil.isDark(SettingsDetailActivity.this) != appliedDark
                        || ThemeUtil.accentIndex(SettingsDetailActivity.this) != appliedAccent) {
                    MainActivityRef.applySettingsLive();
                    DshApp.recreate(SettingsDetailActivity.this);
                } else {
                    onOptionChanged();
                }
            }

            @Override
            public void onAccentChanged() {
                if (ThemeUtil.isDark(SettingsDetailActivity.this) != appliedDark
                        || ThemeUtil.accentIndex(SettingsDetailActivity.this) != appliedAccent) {
                    MainActivityRef.applySettingsLive();
                    DshApp.recreate(SettingsDetailActivity.this);
                } else {
                    onOptionChanged();
                }
            }

            @Override
            public void onAction(String actionId) {
                handleAction(actionId);
            }

            @Override
            public void onPermissionButton() {
                requestNotifyPermission();
            }

            @Override
            public void onCardOpen(String cardId, String focusKey) {
                // A página de detalhes não abre outra seção.
            }
        });
        settingsPanel.rebuildDetail(card.id);
        contentReady = true;
        String focusKey = getIntent().getStringExtra(EXTRA_FOCUS_KEY);
        boolean restoreScroll = savedInstanceState != null
                && savedInstanceState.containsKey(STATE_SCROLL_Y);
        if (focusKey != null && !restoreScroll && scrollView != null) {
            scrollToFocusRow(focusKey);
        } else if (restoreScroll && scrollView != null) {
            int scrollY = savedInstanceState.getInt(STATE_SCROLL_Y, 0);
            scrollView.post(() -> scrollView.scrollTo(0, scrollY));
        }
    }

    private void scrollToFocusRow(String focusKey) {
        View row = settingsPanel.rowViewForFocus(focusKey);
        if (row == null) {
            return;
        }
        // As posições das linhas só existem depois do primeiro layout.
        focusLayoutListener = () -> {
            scrollView.getViewTreeObserver()
                    .removeOnGlobalLayoutListener(focusLayoutListener);
            focusLayoutListener = null;
            int top = topInScroll(row);
            if (top >= 0) {
                scrollView.scrollTo(0, top);
            }
        };
        scrollView.getViewTreeObserver().addOnGlobalLayoutListener(focusLayoutListener);
    }

    private int topInScroll(View view) {
        if (view == null || scrollView == null) {
            return -1;
        }
        int top = 0;
        View current = view;
        while (current != null && current != scrollView) {
            top += current.getTop();
            Object parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return top;
    }

    private void handleAction(String actionId) {
        if (SettingsCatalog.ACTION_BATTERY.equals(actionId)) {
            openBatterySettings();
        } else if (SettingsCatalog.ACTION_DIAGNOSTICS.equals(actionId)) {
            startActivity(new Intent(this, DiagnosticsActivity.class));
        } else {
            Intent result = new Intent();
            result.putExtra(EXTRA_ACTION, actionId);
            setResult(RESULT_OK, result);
            finish();
        }
    }

    private void openBatterySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception ignored) {
            // Alguns fabricantes não expõem a tela de detalhes.
        }
    }

    private void requestNotifyPermission() {
        if (!AppConfig.isNotifyAsked(this)) {
            AppConfig.setNotifyAsked(this, true);
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
            return;
        }
        openNotificationSettings();
    }

    private void openNotificationSettings() {
        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        try {
            startActivity(intent);
        } catch (Exception error) {
            Toast.makeText(this, R.string.notify_permission_missing, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        if (requestCode == REQ_NOTIF) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                NotifyService.refresh(this);
            }
            if (settingsPanel != null && contentReady) {
                settingsPanel.updateNotifyUi();
                settingsPanel.refreshRows();
            }
            return;
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }

    @Override
    protected void onPause() {
        if (swipeDismiss != null && !isFinishing()) {
            swipeDismiss.cancelInteraction();
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtil.applySwipeSystemBars(this);
        SecureScreen.apply(this);
        if (contentReady && (ThemeUtil.isDark(this) != appliedDark
                || ThemeUtil.accentIndex(this) != appliedAccent)) {
            DshApp.recreate(this);
            return;
        }
        if (!contentReady || lockGuard.blocksWithCover()) {
            return;
        }
        applySettingsSwipe();
        if (settingsPanel != null) {
            settingsPanel.refreshRows();
            settingsPanel.refreshCardState();
            settingsPanel.updateNotifyUi();
        }
    }

    @SuppressWarnings("deprecation")
    private void finishFromSwipe() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0);
        } else {
            overridePendingTransition(0, 0);
        }
        finish();
    }

    private void applySettingsSwipe() {
        if (swipeDismiss != null) {
            swipeDismiss.setSwipeEnabled(
                    AppModules.isEnabled(this, ModuleId.SETTINGS_SWIPE));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (lockGuard != null) {
            lockGuard.onSaveInstanceState(outState);
        }
        if (scrollView != null) {
            outState.putInt(STATE_SCROLL_Y, scrollView.getScrollY());
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (focusLayoutListener != null && scrollView != null) {
            scrollView.getViewTreeObserver()
                    .removeOnGlobalLayoutListener(focusLayoutListener);
            focusLayoutListener = null;
        }
        if (settingsPanel != null) {
            settingsPanel.shutdown();
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (lockGuard.handleResult(requestCode, resultCode)) {
            if (resultCode == RESULT_OK && !isFinishing() && !contentReady) {
                buildContent(pendingState);
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }
}
