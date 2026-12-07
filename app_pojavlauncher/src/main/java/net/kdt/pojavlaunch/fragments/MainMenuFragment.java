package net.kdt.pojavlaunch.fragments;

import static net.kdt.pojavlaunch.Tools.openPath;
import static net.kdt.pojavlaunch.Tools.shareLog;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.kdt.mcgui.mcAccountSpinner;
import com.kdt.mcgui.mcVersionSpinner;

import net.kdt.pojavlaunch.CustomControlsActivity;
import net.kdt.pojavlaunch.LauncherActivity;
import net.kdt.pojavlaunch.PojavProfile;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.prefs.screens.LauncherPreferenceFragment;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;
import net.kdt.pojavlaunch.value.MinecraftAccount;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;

/**
 * Vortex dashboard.
 *
 * This is the landing screen of the launcher. It is a re-skin of the historical
 * {@code MainMenuFragment}: every control is still bound to the exact same launcher
 * state (selected account, selected instance, launch intent, installers) so the
 * dashboard stays a pure presentation layer on top of the existing plumbing.
 */
public class MainMenuFragment extends Fragment {
    public static final String TAG = "MainMenuFragment";

    /** Trimmed account name shown in the top-right account card. */
    private static final int MAX_PLAYER_NAME_LENGTH = 16;

    private mcVersionSpinner mVersionSpinner;
    private TextView mPlayerNameView;

    private int mSelectedSkinSwatch = R.id.vx_skin_2;
    private int mSelectedOutfitSwatch = R.id.vx_outfit_1;

    public MainMenuFragment(){
        super(R.layout.fragment_launcher);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        mVersionSpinner = view.findViewById(R.id.mc_version_spinner);
        mPlayerNameView = view.findViewById(R.id.vx_player_name);

        // The dashboard draws its own account card, so the spinner is reduced to the
        // avatar: no text, no "add account" entry in its dropdown.
        mcAccountSpinner accountSpinner = view.findViewById(R.id.account_spinner);
        if(accountSpinner != null) accountSpinner.setCompactMode(true);

        // ---- primary actions -------------------------------------------------
        View playButton = view.findViewById(R.id.play_button);
        View capeButton = view.findViewById(R.id.vx_cape);
        View armorButton = view.findViewById(R.id.vx_armor);

        playButton.setOnClickListener(v -> {
            // The version spinner owns the "an instance is required" validation, the
            // activity throws the proper error toast if nothing is selected.
            ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true);
        });
        // Long press on the launch button doubles as the classic "edit instance" shortcut
        playButton.setOnLongClickListener(v -> {
            mVersionSpinner.openProfileEditor(requireActivity());
            return true;
        });

        View editProfileButton = view.findViewById(R.id.edit_profile_button);
        editProfileButton.setOnClickListener(v -> mVersionSpinner.openProfileEditor(requireActivity()));

        // ---- secondary navigation -------------------------------------------
        // Every entry point below already existed in the legacy menu, the rail just
        // re-exposes them with the new visual language.
        bindClick(view, R.id.vx_rail_dashboard, () -> { /* already here */ });
        bindClick(view, R.id.vx_rail_instances, this::openSettings);
        bindClick(view, R.id.vx_rail_settings, this::openSettings);
        bindClick(view, R.id.vx_rail_mods, () -> swapFragment(SearchModFragment.class, SearchModFragment.TAG));
        bindClick(view, R.id.vx_rail_packs, () -> swapFragment(SearchModFragment.class, SearchModFragment.TAG));
        bindClick(view, R.id.vx_rail_skins, () -> mVersionSpinner.openProfileEditor(requireActivity()));
        bindClick(view, R.id.vx_rail_themes, this::openSettings);
        bindClick(view, R.id.vx_rail_resources, this::openControls);
        bindClick(view, R.id.vx_nav_dashboard, () -> { /* already here */ });
        bindClick(view, R.id.vx_nav_instances, this::openSettings);
        bindClick(view, R.id.vx_nav_mods, () -> swapFragment(SearchModFragment.class, SearchModFragment.TAG));
        bindClick(view, R.id.vx_nav_packs, () -> swapFragment(SearchModFragment.class, SearchModFragment.TAG));
        bindClick(view, R.id.vx_nav_servers, this::openFiles);

        // ---- social / footer links ------------------------------------------
        bindClick(view, R.id.vx_social_github, () -> Tools.openURL(requireActivity(), Tools.URL_HOME));
        bindClick(view, R.id.vx_social_discord, () -> Tools.openURL(requireActivity(), getString(R.string.discord_invite)));
        bindClick(view, R.id.vx_news_view_all, () -> Tools.openURL(requireActivity(), Tools.URL_HOME));

        // ---- featured pack / news cards -------------------------------------
        bindClick(view, R.id.vx_featured_pack, () -> swapFragment(SearchModFragment.class, SearchModFragment.TAG));
        bindClick(view, R.id.vx_featured_install, () -> swapFragment(SearchModFragment.class, SearchModFragment.TAG));
        bindClick(view, R.id.vx_featured_more, () -> swapFragment(SearchModFragment.class, SearchModFragment.TAG));

        // ---- cosmetic pickers -----------------------------------------------
        bindSwatch(view, R.id.vx_skin_1, true);
        bindSwatch(view, R.id.vx_skin_2, true);
        bindSwatch(view, R.id.vx_skin_3, true);
        bindSwatch(view, R.id.vx_skin_4, true);
        bindSwatch(view, R.id.vx_outfit_1, false);
        bindSwatch(view, R.id.vx_outfit_2, false);
        bindSwatch(view, R.id.vx_outfit_3, false);
        bindSwatch(view, R.id.vx_outfit_4, false);
        syncSwatchSelection(view);

        capeButton.setOnClickListener(v -> toastComingSoon());
        armorButton.setOnClickListener(v -> toastComingSoon());

        // ---- legacy hidden entry points -------------------------------------
        // The old menu exposed these as full-width buttons. They are still reachable
        // through the launch button long-press and the account card long-press.
        if(mPlayerNameView != null) mPlayerNameView.setOnLongClickListener(v -> {
            swapFragment(SelectAuthFragment.class, SelectAuthFragment.TAG);
            return true;
        });
        View accountCard = view.findViewById(R.id.vx_account_card);
        if(accountCard != null) accountCard.setOnLongClickListener(v -> {
            swapFragment(SelectAuthFragment.class, SelectAuthFragment.TAG);
            return true;
        });

        bindClick(view, R.id.vx_search, () -> swapFragment(SearchModFragment.class, SearchModFragment.TAG));
    }

    @Override
    public void onResume() {
        super.onResume();
        mVersionSpinner.reloadProfiles();
        refreshAccountCard();
        refreshReadiness();
        refreshInstanceLabel();
    }

    /** Updates the top-right name to match the account currently in use. */
    private void refreshAccountCard() {
        if(mPlayerNameView == null) return;
        Context context = getContext();
        if(context == null) return;

        MinecraftAccount account = PojavProfile.getCurrentProfileContent(context, null);
        if(account == null || !Tools.isValidString(account.username)) {
            mPlayerNameView.setText(R.string.main_add_account);
            return;
        }
        String name = account.username;
        if(name.length() > MAX_PLAYER_NAME_LENGTH) name = name.substring(0, MAX_PLAYER_NAME_LENGTH);
        mPlayerNameView.setText(name);
    }

    /** Drives the "ready to launch" meter. */
    private void refreshReadiness() {
        View fill = getView() == null ? null : getView().findViewById(R.id.vx_ready_fill);
        TextView label = getView() == null ? null : getView().findViewById(R.id.vx_ready_label);
        if(fill == null || label == null) return;

        boolean hasInstance = hasSelectedInstance();
        if(ProgressKeeper.getTaskCount() > 0) {
            label.setText(R.string.tasks_ongoing);
            fill.setAlpha(0.55f);
            return;
        }
        fill.setAlpha(1f);
        label.setText(hasInstance ? R.string.vx_ready_to_launch : R.string.vx_select_version_hint);
    }

    /** Mirrors the instance into the brand line, similarly to the design mock. */
    private void refreshInstanceLabel() {
        View view = getView();
        if(view == null) return;
        TextView brandVersion = view.findViewById(R.id.vx_brand_version);
        if(brandVersion == null) return;

        String instance = getSelectedInstanceName();
        brandVersion.setText(instance == null ? getString(R.string.vx_brand_version) : instance);
    }

    @Nullable
    private String getSelectedInstanceName() {
        Context context = getContext();
        if(context == null) return null;
        String current = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, null);
        if(!Tools.isValidString(current)) return null;
        return current;
    }

    private boolean hasSelectedInstance() {
        Context context = getContext();
        if(context == null) return false;
        String current = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, "");
        if(!Tools.isValidString(current)) return false;
        LauncherProfiles.load();
        if(LauncherProfiles.mainProfileJson == null) return false;
        if(!LauncherProfiles.mainProfileJson.profiles.containsKey(current)) return false;
        MinecraftProfile profile = LauncherProfiles.mainProfileJson.profiles.get(current);
        return profile != null && profile.lastVersionId != null && !"Unknown".equals(profile.lastVersionId);
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private interface ClickAction {
        void run();
    }

    private void bindClick(View root, int id, ClickAction action) {
        View target = root.findViewById(id);
        if(target == null) return;
        target.setOnClickListener(v -> action.run());
    }

    @SuppressLint("NonConstantResourceId")
    private void bindSwatch(View root, int id, boolean skinGroup) {
        View swatch = root.findViewById(id);
        if(swatch == null) return;
        swatch.setOnClickListener(v -> {
            if(skinGroup) mSelectedSkinSwatch = id;
            else mSelectedOutfitSwatch = id;
            syncSwatchSelection(root);
        });
    }

    /** The selected swatch gets the white outline, just like the reference design. */
    private void syncSwatchSelection(View root) {
        int[] skins = {R.id.vx_skin_1, R.id.vx_skin_2, R.id.vx_skin_3, R.id.vx_skin_4};
        int[] outfits = {R.id.vx_outfit_1, R.id.vx_outfit_2, R.id.vx_outfit_3, R.id.vx_outfit_4};
        applyRing(root, skins, mSelectedSkinSwatch);
        applyRing(root, outfits, mSelectedOutfitSwatch);
    }

    /**
     * Swatches are drawn programmatically: a tinted oval plus an optional white ring.
     * Using a GradientDrawable keeps the ring untinted, which a tinted layer-list
     * could not guarantee.
     */
    private void applyRing(View root, int[] ids, int selectedId) {
        float density = getResources().getDisplayMetrics().density;
        int ringWidth = Math.max(1, Math.round(2.5f * density));
        for(int id : ids) {
            View swatch = root.findViewById(id);
            if(swatch == null) continue;
            boolean selected = id == selectedId;
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(ContextCompat.getColor(requireContext(), colorForSwatch(id)));
            if(selected) shape.setStroke(ringWidth, ContextCompat.getColor(requireContext(), R.color.vx_text_primary));
            swatch.setBackground(shape);
            swatch.setScaleX(selected ? 1.02f : 1f);
            swatch.setScaleY(selected ? 1.02f : 1f);
        }
    }

    private int colorForSwatch(int id) {
        if(id == R.id.vx_skin_1) return R.color.vx_skin_1;
        if(id == R.id.vx_skin_2) return R.color.vx_skin_2;
        if(id == R.id.vx_skin_3) return R.color.vx_skin_3;
        if(id == R.id.vx_skin_4) return R.color.vx_skin_4;
        if(id == R.id.vx_outfit_1) return R.color.vx_violet;
        if(id == R.id.vx_outfit_2) return R.color.vx_dot_red;
        if(id == R.id.vx_outfit_3) return R.color.vx_dot_green;
        return R.color.vx_dot_orange;
    }

    private void swapFragment(Class<? extends Fragment> fragmentClass, String tag) {
        Tools.swapFragment(requireActivity(), fragmentClass, tag, null);
    }

    private void openSettings() {
        Tools.swapFragment(requireActivity(), LauncherPreferenceFragment.class,
                LauncherActivity.SETTING_FRAGMENT_TAG, null);
    }

    private void openControls() {
        startActivity(new Intent(requireContext(), CustomControlsActivity.class));
    }

    private void openFiles() {
        Tools.switchDemo(Tools.isDemoProfile(requireContext()));
        if(Tools.isDemoProfile(requireContext())){
            Toast.makeText(requireContext(), R.string.toast_not_available_demo, Toast.LENGTH_LONG).show();
            return;
        }
        openPath(requireContext(), getCurrentProfileDirectory(), false);
    }

    private void toastComingSoon() {
        Toast.makeText(requireContext(), R.string.vx_coming_soon, Toast.LENGTH_SHORT).show();
    }

    private File getCurrentProfileDirectory() {
        String currentProfile = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, null);
        if(!Tools.isValidString(currentProfile)) return new File(Tools.DIR_GAME_NEW);
        LauncherProfiles.load();
        MinecraftProfile profileObject = LauncherProfiles.mainProfileJson.profiles.get(currentProfile);
        if(profileObject == null) return new File(Tools.DIR_GAME_NEW);
        return Tools.getGameDirPath(profileObject);
    }
}
