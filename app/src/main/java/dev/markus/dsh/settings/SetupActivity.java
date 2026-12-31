package dev.markus.dsh.settings;

import dev.markus.dsh.R;

import android.Manifest;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import dev.markus.dsh.DshApp;
import dev.markus.dsh.config.AccessProfileSnapshot;
import dev.markus.dsh.config.AccessProfileSnapshotCodec;
import dev.markus.dsh.config.AccessProfileStore;
import dev.markus.dsh.config.AppConfig;
import dev.markus.dsh.config.AppModules;
import dev.markus.dsh.config.AppProfiles;
import dev.markus.dsh.config.ProfileApplyRules;
import dev.markus.dsh.config.ModuleId;
import dev.markus.dsh.config.ProfileSettings;
import dev.markus.dsh.config.SettingsCatalog;
import dev.markus.dsh.config.SettingsSearchRules;
import dev.markus.dsh.config.SettingOptions;
import dev.markus.dsh.connection.ServerAddresses;
import dev.markus.dsh.credentials.AccessProfileEditorActivity;
import dev.markus.dsh.credentials.AccessProfilesActivity;
import dev.markus.dsh.credentials.CredentialFormMessages;
import dev.markus.dsh.credentials.CredentialsActivity;
import dev.markus.dsh.diagnostics.DiagnosticsActivity;
import dev.markus.dsh.integrations.AppShareTarget;
import dev.markus.dsh.integrations.AppShortcuts;
import dev.markus.dsh.lock.AppLockGuard;
import dev.markus.dsh.lock.SecureScreen;
import dev.markus.dsh.lock.StepUpPrompt;
import dev.markus.dsh.main.MainActivity;
import dev.markus.dsh.main.MainActivityRef;
import dev.markus.dsh.notifications.NotificationCenter;
import dev.markus.dsh.notifications.NotifyService;
import dev.markus.dsh.ui.ChangelogActivity;
import dev.markus.dsh.ui.SwipeDismissLayout;
import dev.markus.dsh.ui.ThemeUtil;
import dev.markus.dsh.updates.UpdateFlow;
import dev.markus.dsh.updates.UpdateNoticeManager;
import dev.markus.dsh.updates.UpdateRelease;



/**
 * Tela de configuração: coordena perfis, cartões, permissões, ações e
 * atualização do app.
 */
public class SetupActivity extends AppCompatActivity {

    private static final int REQ_CREDENTIALS = 2001;
    private static final int REQ_NOTIF = 2002;
    private static final int REQ_SETTINGS_DETAIL = 2004;
    private static final int REQ_ACCESS_PROFILES = 2005;
    private static final String STATE_SCROLL_Y = "scrollY";
    private static final String STATE_SEARCH_QUERY = "searchQuery";
    private static final String STATE_PENDING_ACTION = "pendingDetailAction";
    private static final String STATE_ADDRESSES_OPEN = "addressesDialogOpen";
    private static final String STATE_ADDRESSES_TEXT = "addressesDialogText";

    private ProfileSection profileSection;
    private SettingsPanel settingsPanel;
    private UpdateFlow updateFlow;
    private ScrollView scrollView;
    private View profileCard;
    private View rootActions;
    private View btnRootCheckUpdate;
    private View btnRootChangelog;
    private View btnRootResetDefaults;
    private EditText settingsSearchInput;
    private TextView settingsSearchEmpty;
    private View settingsSearchLayout;
    private ImageButton btnSettingsSearchToggle;
    private boolean searchExpanded;
    private boolean searchActive;
    private View updateBanner;
    private TextView updateBannerText;
    private AlertDialog addressesDialog;
    private EditText addressesInput;
    private AlertDialog resetDialog;
    private AlertDialog replaceAccessDialog;
    private StepUpPrompt pendingProfileStepUp;
    private StepUpPrompt pendingResetStepUp;
    private boolean appliedDark;
    private int appliedAccent;
    private AppLockGuard lockGuard;
    private Bundle pendingState;
    private boolean contentReady;
    private String pendingDetailAction;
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
        if (savedInstanceState != null) {
            String pending = savedInstanceState.getString(STATE_PENDING_ACTION);
            if (pending != null && !pending.isEmpty()) {
                pendingDetailAction = pending;
            }
        }
        appliedDark = ThemeUtil.isDark(this);
        appliedAccent = ThemeUtil.accentIndex(this);
        setContentView(R.layout.activity_setup);
        swipeDismiss = findViewById(R.id.settingsSwipe);
        swipeDismiss.setOnDismissListener(this::finishFromSwipe);
        applySettingsSwipe();
        scrollView = findViewById(R.id.setupScroll);
        profileCard = findViewById(R.id.profileCard);
        updateBanner = findViewById(R.id.updateBanner);
        updateBannerText = findViewById(R.id.updateBannerText);
        findViewById(R.id.btnUpdateBannerClose)
                .setOnClickListener(v -> closeUpdateBanner());
        findViewById(R.id.btnUpdateBannerUpdate)
                .setOnClickListener(v -> openUpdateFromBanner());
        updateBanner.setOnClickListener(v -> openUpdateFromBanner());
        rootActions = findViewById(R.id.rootActions);
        btnRootCheckUpdate = findViewById(R.id.btnRootCheckUpdate);
        btnRootChangelog = findViewById(R.id.btnRootChangelog);
        btnRootResetDefaults = findViewById(R.id.btnRootResetDefaults);
        btnRootCheckUpdate.setOnClickListener(
                v -> handleAction(SettingsCatalog.ACTION_UPDATE));
        btnRootChangelog.setOnClickListener(
                v -> handleAction(SettingsCatalog.ACTION_CHANGELOG));
        btnRootResetDefaults.setOnClickListener(
                v -> handleAction(SettingsCatalog.ACTION_RESET));
        LinearLayout container = findViewById(R.id.settingsContainer);
        settingsPanel = new SettingsPanel(this, container, new SettingsPanel.Listener() {
            @Override
            public void onModuleChanged(ModuleId id) {
                SetupActivity.this.onModuleChanged(id);
            }

            @Override
            public void onOptionChanged() {
                SetupActivity.this.onOptionChanged();
            }

            @Override
            public void onThemeChanged() {
                SetupActivity.this.onThemeChanged();
            }

            @Override
            public void onAccentChanged() {
                SetupActivity.this.onAccentChanged();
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
                openCard(cardId, focusKey);
            }
        });
        settingsSearchInput = findViewById(R.id.settingsSearchInput);
        settingsSearchEmpty = findViewById(R.id.settingsSearchEmpty);
        settingsSearchLayout = findViewById(R.id.settingsSearchLayout);
        btnSettingsSearchToggle = findViewById(R.id.btnSettingsSearchToggle);
        btnSettingsSearchToggle.setOnClickListener(v -> toggleSettingsSearch());
        boolean restoredQuery = false;
        if (savedInstanceState != null) {
            String savedQuery = savedInstanceState.getString(STATE_SEARCH_QUERY, "");
            if (savedQuery != null && !savedQuery.isEmpty()) {
                settingsSearchInput.setText(savedQuery);
                settingsSearchInput.setSelection(savedQuery.length());
                restoredQuery = true;
            }
        }
        setSearchExpanded(restoredQuery, false);
        settingsSearchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                applySettingsSearch(s.toString());
            }
        });
        settingsSearchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                InputMethodManager manager = (InputMethodManager) getSystemService(
                        INPUT_METHOD_SERVICE);
                if (manager != null) {
                    manager.hideSoftInputFromWindow(v.getWindowToken(), 0);
                }
                v.clearFocus();
                return true;
            }
            return false;
        });
        LinearLayout profileList = findViewById(R.id.profileList);
        TextView profileStatus = findViewById(R.id.profileStatus);
        TextView profileEmpty = findViewById(R.id.profileEmpty);
        profileSection = new ProfileSection(this, profileList, profileStatus, profileEmpty,
                new ProfileSection.Listener() {
                    @Override
                    public void onApplyProfile(ProfileSettings settings, String name) {
                        applySettingsProfile(settings, name);
                    }

                    @Override
                    public void onProfileSaved() {
                        rebuildUi();
                    }

                    @Override
                    public void onProfilesChanged() {
                        rebuildUi();
                    }
                });
        if (savedInstanceState != null) {
            profileSection.restoreImportState(savedInstanceState);
            if (savedInstanceState.getBoolean(STATE_ADDRESSES_OPEN, false)) {
                showAddressesDialog();
                if (addressesInput != null) {
                    addressesInput.setText(
                            savedInstanceState.getString(STATE_ADDRESSES_TEXT, ""));
                }
            }
        }
        Button btnSaveProfile = findViewById(R.id.btnSaveProfile);
        btnSaveProfile.setOnClickListener(v -> profileSection.showSaveDialog());
        findViewById(R.id.btnProfileResetDefaults).setOnClickListener(
                v -> handleAction(SettingsCatalog.ACTION_RESET));
        TextView versionInfo = findViewById(R.id.versionInfo);
        String version = "";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
            // sem versão: o texto fica só "Versão"
        }
        versionInfo.setText(getString(R.string.version_info, version));
        updateFlow = new UpdateFlow(this, version, this::onUpdateNoticeChanged);
        updateFlow.restorePendingState(savedInstanceState);
        rebuildUi();
        if (savedInstanceState != null) {
            int scrollY = savedInstanceState.getInt(STATE_SCROLL_Y, 0);
            scrollView.post(() -> scrollView.scrollTo(0, scrollY));
        }
        contentReady = true;
        if (pendingDetailAction != null) {
            final String action = pendingDetailAction;
            pendingDetailAction = null;
            scrollView.post(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    handleAction(action);
                }
            });
        }
    }

    private void rebuildUi() {
        applySettingsSwipe();
        settingsPanel.rebuildRoot();
        profileSection.refresh();
        settingsPanel.updateNotifyUi();
        refreshUpdateBanner();
        UpdateNoticeManager.syncUpdateNotification(this);
        syncSettingsSearch();
    }

    private void openCard(String cardId, String focusKey) {
        Intent intent = new Intent(this, SettingsDetailActivity.class);
        intent.putExtra(SettingsDetailActivity.EXTRA_CARD_ID, cardId);
        if (focusKey != null) {
            intent.putExtra(SettingsDetailActivity.EXTRA_FOCUS_KEY, focusKey);
        }
        startActivityForResult(intent, REQ_SETTINGS_DETAIL);
    }

    private void syncSettingsSearch() {
        if (settingsSearchInput != null) {
            applySettingsSearch(settingsSearchInput.getText().toString());
        }
    }

    private void toggleSettingsSearch() {
        if (!searchExpanded) {
            setSearchExpanded(true, true);
        } else {
            settingsSearchInput.setText("");
            settingsSearchInput.clearFocus();
            InputMethodManager manager = (InputMethodManager) getSystemService(
                    INPUT_METHOD_SERVICE);
            if (manager != null) {
                manager.hideSoftInputFromWindow(
                        settingsSearchInput.getWindowToken(), 0);
            }
            setSearchExpanded(false, false);
        }
    }

    private void setSearchExpanded(boolean expanded, boolean focusField) {
        boolean changed = searchExpanded != expanded;
        ViewGroup parent = settingsSearchParent();
        boolean animate = changed && contentReady && parent != null
                && settingsSearchLayout != null
                && settingsSearchLayout.isAttachedToWindow();
        if (animate) {
            AutoTransition transition = new AutoTransition();
            transition.setDuration(SettingOptions.motionDuration(
                    AppConfig.animationDuration(this)));
            TransitionManager.beginDelayedTransition(parent, transition);
        }
        searchExpanded = expanded;
        if (settingsSearchLayout != null) {
            settingsSearchLayout.setVisibility(expanded ? View.VISIBLE : View.GONE);
        }
        if (btnSettingsSearchToggle != null) {
            btnSettingsSearchToggle.setImageResource(expanded
                    ? R.drawable.ic_close : R.drawable.ic_search);
            btnSettingsSearchToggle.setContentDescription(getString(expanded
                    ? R.string.settings_search_close : R.string.settings_search_open));
        }
        if (expanded && focusField && settingsSearchInput != null) {
            settingsSearchInput.requestFocus();
            InputMethodManager manager = (InputMethodManager) getSystemService(
                    INPUT_METHOD_SERVICE);
            if (manager != null) {
                manager.showSoftInput(settingsSearchInput, 0);
            }
        }
    }

    private ViewGroup settingsSearchParent() {
        if (settingsSearchLayout == null) {
            return null;
        }
        Object parent = settingsSearchLayout.getParent();
        return parent instanceof ViewGroup ? (ViewGroup) parent : null;
    }

    private void endSearchTransition() {
        ViewGroup parent = settingsSearchParent();
        if (parent != null) {
            TransitionManager.endTransitions(parent);
        }
    }

    private void applySettingsSearch(String query) {
        if (settingsPanel == null) {
            return;
        }
        boolean active = !SettingsSearchRules.normalize(query).isEmpty();
        int visibleCards = settingsPanel.setFilterQuery(query);
        boolean rootMatching = false;
        if (btnRootCheckUpdate != null && btnRootChangelog != null
                && btnRootResetDefaults != null) {
            boolean checkMatch = SettingsSearchRules.matches(query,
                    getString(R.string.btn_check_update));
            boolean changelogMatch = SettingsSearchRules.matches(query,
                    getString(R.string.btn_changelog));
            boolean resetMatch = SettingsSearchRules.matches(query,
                    getString(R.string.btn_reset_defaults));
            btnRootCheckUpdate.setVisibility(checkMatch ? View.VISIBLE : View.GONE);
            btnRootChangelog.setVisibility(changelogMatch ? View.VISIBLE : View.GONE);
            btnRootResetDefaults.setVisibility(resetMatch ? View.VISIBLE : View.GONE);
            rootMatching = checkMatch || changelogMatch || resetMatch;
        } else {
            rootMatching = active && settingsPanel.queryMatchesRootAction();
        }
        if (profileCard != null) {
            profileCard.setVisibility(active ? View.GONE : View.VISIBLE);
        }
        if (rootActions != null) {
            rootActions.setVisibility(!active || rootMatching ? View.VISIBLE : View.GONE);
        }
        if (settingsSearchEmpty != null) {
            settingsSearchEmpty.setVisibility(
                    active && visibleCards == 0 && !rootMatching ? View.VISIBLE : View.GONE);
        }
        if (active && !searchActive && settingsSearchInput != null && scrollView != null) {
            int top = topInScroll(settingsSearchInput);
            if (top >= 0) {
                scrollView.post(() -> scrollView.scrollTo(0, top));
            }
        }
        searchActive = active;
    }

    private int topInScroll(View view) {
        if (view == null) {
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

    private void applySettingsProfile(ProfileSettings settings, String name) {
        if (pendingProfileStepUp != null || settings == null) {
            return;
        }
        ProfileSettings atual = AppProfiles.capture(this);
        String rawAccess = settings.get(ProfileSettings.KEY_ACCESS_PROFILES);
        if (rawAccess != null) {
            AccessProfileSnapshot novo =
                    AccessProfileSnapshotCodec.decodeStored(rawAccess);
            if (novo == null) {
                Toast.makeText(this, R.string.profile_import_failed,
                        Toast.LENGTH_SHORT).show();
                profileSection.refresh();
                return;
            }
            if (ProfileApplyRules.replacesExistingAccessProfiles(
                    AccessProfileStore.loadAll(this), novo)) {
                confirmReplaceAccessProfiles(settings, name, atual);
                return;
            }
        }
        confirmSecurityIfNeeded(settings, name, atual);
    }

    private void confirmReplaceAccessProfiles(
            final ProfileSettings settings, final String name,
            final ProfileSettings atual) {
        if (replaceAccessDialog != null) {
            replaceAccessDialog.dismiss();
        }
        replaceAccessDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profile_apply_replace_access_title)
                .setMessage(R.string.profile_apply_replace_access_message)
                .setPositiveButton(android.R.string.ok,
                        (dialog, which) -> confirmSecurityIfNeeded(settings, name, atual))
                .setNegativeButton(android.R.string.cancel,
                        (dialog, which) -> profileSection.refresh())
                .create();
        replaceAccessDialog.setOnDismissListener(dismissed -> {
            if (replaceAccessDialog == dismissed) {
                replaceAccessDialog = null;
            }
        });
        replaceAccessDialog.show();
    }

    private void confirmSecurityIfNeeded(
            final ProfileSettings settings, final String name,
            final ProfileSettings atual) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (!ProfileApplyRules.requiresSecurityConfirmation(
                atual, settings, isDeviceSecure())) {
            applyProfileNow(settings, name);
            return;
        }
        pendingProfileStepUp = new StepUpPrompt(this,
                R.string.security_confirm_disable_title,
                R.string.security_confirm_disable_subtitle,
                new StepUpPrompt.Callback() {
                    @Override
                    public void onSuccess() {
                        pendingProfileStepUp = null;
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        applyProfileNow(settings, name);
                    }

                    @Override
                    public void onCancel() {
                        pendingProfileStepUp = null;
                        if (!isFinishing() && !isDestroyed()) {
                            profileSection.refresh();
                        }
                    }

                    @Override
                    public void onError(int errorCode) {
                        pendingProfileStepUp = null;
                        if (!isFinishing() && !isDestroyed()) {
                            profileSection.refresh();
                        }
                    }
                });
        pendingProfileStepUp.start();
    }

    private void applyProfileNow(ProfileSettings settings, String name) {
        java.util.EnumMap<ModuleId, Boolean> antes = new java.util.EnumMap<>(ModuleId.class);
        for (ModuleId module : ModuleId.values()) {
            antes.put(module, AppModules.isEnabled(this, module));
        }
        AppProfiles.ApplyResult result = AppProfiles.apply(this, settings);
        if (!result.applied) {
            Toast.makeText(this, R.string.profile_import_failed,
                    Toast.LENGTH_SHORT).show();
            profileSection.refresh();
            return;
        }
        for (ModuleId module : ModuleId.values()) {
            if (!Boolean.valueOf(AppModules.isEnabled(this, module)).equals(antes.get(module))) {
                applyModuleSideEffects(this, module, this::onUpdateNoticeChanged);
            }
        }
        syncAllModules();
        SecureScreen.apply(this);
        MainActivityRef.applySettingsLive();
        if (result.reloadActiveAccess) {
            MainActivityRef.reloadActiveAccess(result.clearCookies);
        }
        Toast.makeText(this,
                getString(R.string.toast_profile_applied, name),
                Toast.LENGTH_SHORT).show();
        if (ThemeUtil.isDark(this) != appliedDark
                || ThemeUtil.accentIndex(this) != appliedAccent) {
            DshApp.recreate(this);
        } else {
            rebuildUi();
        }
    }

    private boolean isDeviceSecure() {
        KeyguardManager manager =
                (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        return manager != null && manager.isDeviceSecure();
    }

    private void onModuleChanged(ModuleId id) {
        if (id == ModuleId.LOCK_SECURE_SCREEN || id == ModuleId.APP_LOCK) {
            SecureScreen.apply(this);
        }
        applySettingsSwipe();
        applyModuleSideEffects(this, id, this::onUpdateNoticeChanged);
        MainActivityRef.applySettingsLive();
        settingsPanel.refreshRows();
        settingsPanel.refreshCardState();
        profileSection.refresh();
        settingsPanel.updateNotifyUi();
        refreshUpdateBanner();
    }

    /**
     * Efeitos de um módulo que não dependem da tela. A raiz e a página de
     * detalhes chamam este método; cada uma recarrega as próprias views.
     */
    static void applyModuleSideEffects(Context context, ModuleId id,
                                       Runnable updateNoticeChanged) {
        if (id == ModuleId.UPDATE_NOTIFY) {
            if (AppModules.isEnabled(context, ModuleId.UPDATE_NOTIFY)) {
                UpdateNoticeManager.checkIfDue(context, updateNoticeChanged);
            } else {
                UpdateNoticeManager.cancelPendingCheck();
            }
            UpdateNoticeManager.syncUpdateNotification(context);
        } else if (id == ModuleId.UPDATE_NOTIFY_ANDROID) {
            UpdateNoticeManager.syncUpdateNotification(context);
        }
        if (id == ModuleId.NOTIFICATIONS) {
            if (!AppModules.isEnabled(context, ModuleId.NOTIFICATIONS)) {
                NotifyService.refresh(context);
                NotificationCenter.cancelAll(context);
            } else {
                NotifyService.refresh(context);
            }
        } else if (id == ModuleId.NOTIFY_PRIVATE
                || id == ModuleId.LOCK_HIDE_NOTIFICATION_ACTIONS) {
            NotificationCenter.refreshVisibleAlerts(context);
        } else if (id == ModuleId.NOTIFY_BACKGROUND
                || id == ModuleId.NOTIFY_BACKGROUND_SMART
                || id == ModuleId.NOTIFY_SCREEN_OFF) {
            NotifyService.refresh(context);
        } else if (id == ModuleId.SHARE_TARGET) {
            AppShareTarget.sync(context);
        } else if (id == ModuleId.SHORTCUT_RELOAD
                || id == ModuleId.SHORTCUT_VOICE
                || id == ModuleId.SHORTCUT_NEW_CHAT) {
            AppShortcuts.sync(context);
        }
    }

    private void onOptionChanged() {
        settingsPanel.refreshCardState();
        profileSection.refresh();
        MainActivityRef.applySettingsLive();
    }

    private void onThemeChanged() {
        onAppearanceChanged();
    }

    private void onAccentChanged() {
        onAppearanceChanged();
    }

    private void onAppearanceChanged() {
        if (ThemeUtil.isDark(this) != appliedDark
                || ThemeUtil.accentIndex(this) != appliedAccent) {
            MainActivityRef.applySettingsLive();
            DshApp.recreate(this);
        } else {
            onOptionChanged();
        }
    }

    private void syncAllModules() {
        if (!AppModules.isEnabled(this, ModuleId.NOTIFICATIONS)) {
            NotificationCenter.cancelAll(this);
        }
        NotifyService.refresh(this);
        UpdateNoticeManager.syncUpdateNotification(this);
        NotificationCenter.refreshVisibleAlerts(this);
        AppShareTarget.sync(this);
        AppShortcuts.sync(this);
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
        if (!contentReady || lockGuard.blocksWithCover()) {
            return;
        }
        applySettingsSwipe();
        if (ThemeUtil.isDark(this) != appliedDark
                || ThemeUtil.accentIndex(this) != appliedAccent) {
            DshApp.recreate(this);
            return;
        }
        settingsPanel.refreshRows();
        settingsPanel.refreshCardState();
        profileSection.refresh();
        settingsPanel.updateNotifyUi();
        refreshUpdateBanner();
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
        endSearchTransition();
        if (lockGuard != null) {
            lockGuard.onSaveInstanceState(outState);
        }
        if (scrollView != null) {
            outState.putInt(STATE_SCROLL_Y, scrollView.getScrollY());
        }
        if (settingsSearchInput != null) {
            outState.putString(STATE_SEARCH_QUERY,
                    settingsSearchInput.getText().toString());
        }
        if (pendingDetailAction != null && !pendingDetailAction.isEmpty()) {
            outState.putString(STATE_PENDING_ACTION, pendingDetailAction);
        }
        if (updateFlow != null) {
            updateFlow.savePendingState(outState);
        }
        if (profileSection != null) {
            profileSection.saveImportState(outState);
        }
        if (addressesDialog != null && addressesDialog.isShowing()) {
            outState.putBoolean(STATE_ADDRESSES_OPEN, true);
            outState.putString(STATE_ADDRESSES_TEXT,
                    addressesInput == null ? "" : addressesInput.getText().toString());
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        endSearchTransition();
        dismissDialog(addressesDialog);
        addressesDialog = null;
        dismissDialog(resetDialog);
        resetDialog = null;
        dismissDialog(replaceAccessDialog);
        replaceAccessDialog = null;
        if (pendingProfileStepUp != null) {
            pendingProfileStepUp.cancel();
            pendingProfileStepUp = null;
        }
        if (pendingResetStepUp != null) {
            pendingResetStepUp.cancel();
            pendingResetStepUp = null;
        }
        if (updateFlow != null) {
            updateFlow.onDestroy();
        }
        if (profileSection != null) {
            profileSection.shutdown();
        }
        if (settingsPanel != null) {
            settingsPanel.shutdown();
        }
        super.onDestroy();
    }

    private static void dismissDialog(AlertDialog dialog) {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
    }

    private void refreshUpdateBanner() {
        if (updateBanner == null || updateBannerText == null || isDestroyed()) {
            return;
        }
        if (!UpdateNoticeManager.shouldShowBanner(this)) {
            updateBanner.setVisibility(View.GONE);
            return;
        }
        String version = UpdateNoticeManager.availableVersion(this);
        updateBannerText.setText(getString(R.string.update_banner_version, version));
        updateBanner.setVisibility(View.VISIBLE);
    }

    private void closeUpdateBanner() {
        UpdateNoticeManager.dismissBanner(this);
        if (updateBanner != null) {
            updateBanner.setVisibility(View.GONE);
        }
    }

    private void openUpdateFromBanner() {
        if (updateFlow == null) {
            return;
        }
        UpdateRelease release = UpdateNoticeManager.cachedReleaseFor(this);
        if (release != null) {
            updateFlow.showAvailableUpdate(release);
        } else {
            updateFlow.checkForUpdates();
        }
    }

    private void onUpdateNoticeChanged() {
        if (!isFinishing() && !isDestroyed()) {
            refreshUpdateBanner();
        }
        MainActivityRef.applySettingsLive();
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

    private void openBatterySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception ignored) {
            // Alguns fabricantes não expõem a tela de detalhes.
        }
    }

    private void handleAction(String id) {
        if (SettingsCatalog.ACTION_BATTERY.equals(id)) {
            openBatterySettings();
        } else if (SettingsCatalog.ACTION_CREDENTIALS.equals(id)) {
            startActivityForResult(new Intent(SetupActivity.this, CredentialsActivity.class),
                    REQ_CREDENTIALS);
        } else if (SettingsCatalog.ACTION_ACCESS_PROFILES.equals(id)) {
            startActivityForResult(
                    new Intent(SetupActivity.this, AccessProfilesActivity.class),
                    REQ_ACCESS_PROFILES);
        } else if (SettingsCatalog.ACTION_RECOVERY.equals(id)) {
            finishWithAction("recovery");
        } else if (SettingsCatalog.ACTION_UPDATE.equals(id)) {
            if (updateFlow != null) {
                updateFlow.checkForUpdates();
            }
        } else if (SettingsCatalog.ACTION_CHANGELOG.equals(id)) {
            startActivity(new Intent(SetupActivity.this, ChangelogActivity.class));
        } else if (SettingsCatalog.ACTION_EXPORT_PROFILES.equals(id)) {
            if (profileSection != null) {
                profileSection.startExport();
            }
        } else if (SettingsCatalog.ACTION_IMPORT_PROFILES.equals(id)) {
            if (profileSection != null) {
                profileSection.startImport();
            }
        } else if (SettingsCatalog.ACTION_ADDRESSES.equals(id)) {
            showAddressesDialog();
        } else if (SettingsCatalog.ACTION_DIAGNOSTICS.equals(id)) {
            startActivity(new Intent(SetupActivity.this, DiagnosticsActivity.class));
        } else if (SettingsCatalog.ACTION_RESET.equals(id)) {
            confirmReset();
        }
    }

    private void showAddressesDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_addresses, null);
        TextView primary = view.findViewById(R.id.addressesPrimary);
        EditText input = view.findViewById(R.id.addressesInput);
        TextView error = view.findViewById(R.id.addressesError);
        primary.setText(getString(R.string.addresses_primary, AppConfig.url(this)));
        input.setText(TextUtils.join("\n", AppConfig.alternativeUrls(this)));
        if (addressesDialog != null) {
            addressesDialog.dismiss();
        }
        final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.addresses_title)
                .setView(view)
                .setPositiveButton(android.R.string.ok, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        addressesDialog = dialog;
        addressesInput = input;
        dialog.setOnDismissListener(dismissed -> {
            if (addressesDialog == dismissed) {
                addressesDialog = null;
                addressesInput = null;
            }
        });
        dialog.setOnShowListener(ignored -> dialog.getButton(
                DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            ServerAddresses.SaveResult result = ServerAddresses.parseForSave(
                    AppConfig.url(this), input.getText().toString());
            if (result.error != ServerAddresses.Error.NONE) {
                error.setText(CredentialFormMessages.addressesError(this, result));
                error.setVisibility(View.VISIBLE);
                return;
            }
            AppConfig.setAlternativeUrls(this, result.urls);
            MainActivityRef.applySettingsLive();
            Toast.makeText(this, R.string.addresses_saved, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        }));
        dialog.show();
    }

    private void confirmReset() {
        if (resetDialog != null) {
            resetDialog.dismiss();
        }
        resetDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_defaults_title)
                .setMessage(R.string.reset_defaults_message)
                .setPositiveButton(android.R.string.yes,
                        (dialog, which) -> confirmResetSecurity())
                .setNegativeButton(android.R.string.no, null)
                .create();
        resetDialog.setOnDismissListener(dismissed -> {
            if (resetDialog == dismissed) {
                resetDialog = null;
            }
        });
        resetDialog.show();
    }

    private void confirmResetSecurity() {
        if (pendingResetStepUp != null || isFinishing() || isDestroyed()) {
            return;
        }
        if (!ProfileApplyRules.requiresResetSecurityConfirmation(
                AppProfiles.capture(this), isDeviceSecure())) {
            restoreDefaults();
            return;
        }
        pendingResetStepUp = new StepUpPrompt(this,
                R.string.security_confirm_disable_title,
                R.string.security_confirm_disable_subtitle,
                new StepUpPrompt.Callback() {
                    @Override
                    public void onSuccess() {
                        pendingResetStepUp = null;
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        restoreDefaults();
                    }

                    @Override
                    public void onCancel() {
                        pendingResetStepUp = null;
                    }

                    @Override
                    public void onError(int errorCode) {
                        pendingResetStepUp = null;
                    }
                });
        pendingResetStepUp.start();
    }

    private void restoreDefaults() {
        AppConfig.resetDefaults(this);
        syncAllModules();
        SecureScreen.apply(this);
        MainActivityRef.applySettingsLive();
        Toast.makeText(this, R.string.toast_defaults_restored, Toast.LENGTH_SHORT).show();
        DshApp.recreate(this);
    }

    private void finishWithAction(String action) {
        if (getCallingActivity() != null) {
            Intent result = new Intent();
            result.putExtra(MainActivity.EXTRA_SETUP_ACTION, action);
            setResult(RESULT_OK, result);
            finish();
            return;
        }
        // A notificação pode abrir esta tela sem uma MainActivity esperando o
        // resultado. Nesse caso, devolvemos a ação abrindo a MainActivity.
        try {
            Intent intent = new Intent(this, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_SINGLE_TOP
                            | Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra(MainActivity.EXTRA_SETUP_ACTION, action);
            startActivity(intent);
        } catch (RuntimeException ignored) {
            // Sem estado para abrir a tela principal; a tela atual apenas fecha.
        }
        finish();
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
            if (settingsPanel == null || !contentReady) {
                return;
            }
            settingsPanel.updateNotifyUi();
            settingsPanel.refreshRows();
            return;
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (lockGuard.handleResult(requestCode, resultCode)) {
            if (resultCode == RESULT_OK && !isFinishing() && !contentReady) {
                buildContent(pendingState);
            }
            return;
        }
        if (profileSection != null
                && profileSection.onActivityResult(requestCode, resultCode, data)) {
            return;
        }
        if (updateFlow != null
                && updateFlow.onActivityResult(requestCode, resultCode, data)) {
            return;
        }
        if (requestCode == REQ_SETTINGS_DETAIL) {
            if (resultCode == RESULT_OK && data != null) {
                String action = data.getStringExtra(
                        SettingsDetailActivity.EXTRA_ACTION);
                if (action != null) {
                    pendingDetailAction = action;
                    if (ThemeUtil.isDark(this) != appliedDark
                            || ThemeUtil.accentIndex(this) != appliedAccent) {
                        DshApp.recreate(this);
                        return;
                    }
                    String pending = pendingDetailAction;
                    pendingDetailAction = null;
                    handleAction(pending);
                }
            }
            return;
        }
        if (requestCode == REQ_ACCESS_PROFILES) {
            if (resultCode == RESULT_OK && data != null
                    && data.getBooleanExtra(
                            AccessProfileEditorActivity.EXTRA_ACTIVE_CHANGED, false)) {
                finishWithAction("credentials");
            }
            return;
        }
        if (requestCode == REQ_CREDENTIALS) {
            if (resultCode == RESULT_OK) {
                finishWithAction("credentials");
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }
}
