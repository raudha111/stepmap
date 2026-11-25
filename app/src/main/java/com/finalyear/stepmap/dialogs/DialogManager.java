package com.finalyear.stepmap.dialogs;

// This is the dialog manager

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.AdminRepository;
import com.finalyear.stepmap.utils.InputUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public final class DialogManager {
    private final Context context;
    private final AdminRepository adminRepository;
    private final AdminAuthenticationListener onAdminAuthenticated;
    public interface AdminAuthenticationListener {
        void onAuthenticated(
                String adminId,
                String username,
                String pedestrianId
        );
    }
    public DialogManager(
            Context context,
            AdminRepository adminRepository,
            AdminAuthenticationListener onAdminAuthenticated
    ) {
        this.context = context;
        this.adminRepository = adminRepository;
        this.onAdminAuthenticated = onAdminAuthenticated;
    }
    public void showRestrictedAccessDialog(String resourceName) {
        View content = LayoutInflater.from(context).inflate(R.layout.dialog_restricted_access, null, false);
        TextInputLayout pinLayout = content.findViewById(R.id.restricted_pin_layout);
        TextInputEditText pin = content.findViewById(R.id.restricted_pin);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle("Restricted access")
                .setMessage(resourceName + " requires a PIN.")
                .setView(content).setNegativeButton("Cancel", (d, which) -> d.dismiss())
                .setPositiveButton("Continue", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (InputUtils.value(pin).isEmpty()) pinLayout.setError("Enter the PIN");
            else pinLayout.setError("PIN verification is not configured. This content remains locked.");
            pin.requestFocus();
        }));
        dialog.show();
    }

    public void showFloorPinDialog(
            String resourceName,
            String expectedPin,
            Runnable onSuccess
    ) {
        View content = LayoutInflater.from(context)
                .inflate(R.layout.dialog_restricted_access, null, false);

        TextInputLayout pinLayout =
                content.findViewById(R.id.restricted_pin_layout);

        TextInputEditText pin =
                content.findViewById(R.id.restricted_pin);

        androidx.appcompat.app.AlertDialog dialog =
                new MaterialAlertDialogBuilder(context)
                        .setTitle("Restricted access")
                        .setMessage(resourceName + " requires an access PIN.")
                        .setView(content)
                        .setNegativeButton("Cancel", (d, which) -> d.dismiss())
                        .setPositiveButton("Continue", null)
                        .create();

        dialog.setOnShowListener(ignored -> {

            dialog.getButton(
                    androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener(v -> {

                String enteredPin = InputUtils.value(pin);

                pinLayout.setError(null);

                if (enteredPin.isEmpty()) {
                    pinLayout.setError("Enter the PIN");
                    return;
                }

                if (enteredPin.equals(expectedPin)) {
                    dialog.dismiss();

                    if (onSuccess != null) {
                        onSuccess.run();
                    }

                } else {
                    pinLayout.setError("Incorrect PIN");
                    pin.setText("");
                    pin.requestFocus();
                }
            });
        });

        dialog.show();
    }

    public void showConfirmation(String title, String message, String confirm, Runnable onConfirm) {
        View content = LayoutInflater.from(context).inflate(R.layout.dialog_confirmation, null, false);
        ((TextView) content.findViewById(R.id.confirmation_title)).setText(title);
        ((TextView) content.findViewById(R.id.confirmation_message)).setText(message);
        new MaterialAlertDialogBuilder(context).setView(content)
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setPositiveButton(confirm, (dialog, which) -> onConfirm.run()).show();
    }

    public void showError(String title, String message) {
        View content = LayoutInflater.from(context).inflate(R.layout.dialog_error, null, false);
        ((TextView) content.findViewById(R.id.error_title)).setText(title);
        ((TextView) content.findViewById(R.id.error_message)).setText(message);
        new MaterialAlertDialogBuilder(context).setView(content)
                .setPositiveButton("Got it", (dialog, which) -> dialog.dismiss()).show();
    }

    public void showTooFar(Runnable onDismiss) {
        View content = LayoutInflater.from(context)
                .inflate(R.layout.dialog_too_far, null, false);

        new MaterialAlertDialogBuilder(context)
                .setView(content)
                .setPositiveButton("Got it", (dialog, which) -> {
                    dialog.dismiss();
                    if (onDismiss != null) {
                        onDismiss.run();
                    }
                })
                .show();
    }

    public void showAdminLoginDialog(String pedestrianId) {
        View content = LayoutInflater.from(context)
                .inflate(R.layout.dialog_admin, null, false);

        TextInputLayout passwordLayout =
                content.findViewById(R.id.admin_pass_layout);
        TextInputLayout usernameLayout =
                content.findViewById(R.id.admin_username_layout);

        TextInputEditText passwordInput =
                content.findViewById(R.id.admin_pass);
        TextInputEditText usernameInput =
                content.findViewById(R.id.admin_username);

        androidx.appcompat.app.AlertDialog dialog =
                new MaterialAlertDialogBuilder(context)
                        .setView(content)
                        .setNegativeButton("Cancel", (d, which) -> d.dismiss())
                        .setPositiveButton("Enter", null)
                        .create();

        dialog.setOnShowListener(ignored -> {
            dialog.getButton(
                    androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener(v -> {
                String password = InputUtils.value(passwordInput);
                String username = InputUtils.value(usernameInput);

                passwordLayout.setError(null);
                usernameLayout.setError(null);

                if (username.isEmpty()) {
                    usernameLayout.setError("Enter the admin username");
                    usernameInput.requestFocus();
                    return;
                }

                if (password.isEmpty()) {
                    passwordLayout.setError("Enter the admin password");
                    passwordInput.requestFocus();
                    return;
                }

                // Authenticate admin and associate with current pedestrian if the ped_id is null
                String adminId = adminRepository.authenticateAndAssociate(
                        username,
                        password,
                        pedestrianId
                );

                if (adminId != null) {
                    dialog.dismiss();

                    if (onAdminAuthenticated != null) {
                        onAdminAuthenticated.onAuthenticated(
                                adminId,
                                username,
                                pedestrianId
                        );
                    }
                } else {
                    passwordLayout.setError("Incorrect username or password, or account belongs to another profile");
                    passwordInput.setText("");
                    passwordInput.requestFocus();
                }
            });
        });

        dialog.show();
    }
}
