package de.baumann.browser.view;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONException;

import java.util.ArrayList;
import java.util.Objects;

import de.baumann.browser.R;
import de.baumann.browser.unit.CustomItemsUtils;
import de.baumann.browser.unit.HelperUtils;

public class CustomRedirectsDialog extends DialogFragment {
    AdapterCustomList adapter;

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        View dialogView = View.inflate(getContext(), R.layout.custom_redirects_list, null);
        RecyclerView recyclerView = dialogView.findViewById(R.id.redirects_recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(requireContext());

        ArrayList<CustomItemsUtils.CustomItem> redirects = new ArrayList<>();
        try {
            redirects = CustomItemsUtils.getRedirects(sp);
        } catch (JSONException e) {
            Log.e("Redirects parsing", e.toString());
        }

        // HIER ANGEPASST: context zuerst übergeben und Speicher-Lambda hinzugefügt
        adapter = new AdapterCustomList(requireContext(), redirects, list -> {
            try {
                CustomItemsUtils.saveRedirects(list);
            } catch (JSONException e) {
                Log.e("Redirects saving", e.toString());
            }
        });
        recyclerView.setAdapter(adapter);

        builder.setTitle(R.string.privacy_redirect_title);
        builder.setIcon(R.drawable.icon_redirect);
        builder.setNegativeButton(R.string.app_cancel, null);
        builder.setPositiveButton(R.string.create_new, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        HelperUtils.setupDialog(requireContext(), dialog);

        dialog.setOnShowListener(dI -> {
            Button b = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            b.setOnClickListener(view -> showCreateNewDialog());
        });
        return dialog;
    }

    private void showCreateNewDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        View dialogView = View.inflate(getContext(), R.layout.create_new_redirect, null);
        TextInputEditText source = dialogView.findViewById(R.id.source);
        TextInputEditText target = dialogView.findViewById(R.id.target);

        TextInputLayout sourceLayout = dialogView.findViewById(R.id.sourceLayout);
        TextInputLayout targetLayout = dialogView.findViewById(R.id.targetLayout);

        sourceLayout.setHint(getString(R.string.source));
        targetLayout.setHint(getString(R.string.target));

        builder.setTitle(R.string.privacy_redirect_title);
        builder.setIcon(R.drawable.icon_redirect);
        builder.setNegativeButton(R.string.app_cancel, null);
        builder.setPositiveButton(R.string.app_ok, ((dialogInterface, i) -> {
            String sourceText = Objects.requireNonNull(source.getText()).toString();
            String targetText = Objects.requireNonNull(target.getText()).toString();
            if (targetText.isEmpty() && sourceText.isEmpty()) {
                NinjaToast.show(requireContext(), R.string.toast_input_empty);
                return;
            }
            adapter.addRedirect(new CustomItemsUtils.CustomItem(sourceText, targetText));
            try {
                CustomItemsUtils.saveRedirects(adapter.getRedirects());
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
        }));
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        dialog.show();
        HelperUtils.setupDialog(requireContext(), dialog);
    }
}