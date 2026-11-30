package com.pennytrack.app.util;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.R;

import java.util.function.Function;

public final class Dialogs {
    private Dialogs() {}

    public static int dp(Context c, int v) {
        return (int) (v * c.getResources().getDisplayMetrics().density);
    }

    private static void prompt(Context ctx, String title, String message, String hint, String prefill,
                               int inputType, final Function<String, String> onSubmit) {
        final EditText et = new EditText(ctx);
        et.setInputType(inputType);
        et.setBackgroundResource(R.drawable.bg_input);
        et.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        et.setTextColor(ctx.getColor(R.color.text_primary));
        et.setHintTextColor(0xFF6E6E73);
        et.setHint(hint);
        if (prefill != null) et.setText(prefill);
        FrameLayout wrap = new FrameLayout(ctx);
        wrap.setPadding(dp(ctx, 22), dp(ctx, 8), dp(ctx, 22), 0);
        wrap.addView(et);
        final AlertDialog d = new MaterialAlertDialogBuilder(ctx)
                .setTitle(title).setMessage(message).setView(wrap)
                .setPositiveButton("Save", null).setNegativeButton("Cancel", null).create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String err = onSubmit.apply(et.getText().toString().trim());
            if (err != null) et.setError(err); else d.dismiss();
        });
    }

    /** onSubmit returns an error message to keep the dialog open, or null to accept. */
    public static void promptNumber(Context ctx, String title, String message, String prefill,
                                    final Function<Double, String> onSubmit) {
        prompt(ctx, title, message, "Amount", prefill,
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, s -> {
                    double v;
                    try {
                        v = Double.parseDouble(s);
                    } catch (Exception e) {
                        return "Enter a valid number";
                    }
                    return onSubmit.apply(v);
                });
    }

    public static void promptText(Context ctx, String title, String message, String hint, String prefill,
                                  Function<String, String> onSubmit) {
        prompt(ctx, title, message, hint, prefill,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, onSubmit);
    }
}
