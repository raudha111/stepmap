package com.finalyear.stepmap.utils;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import java.util.function.Consumer;

public final class InputUtils {
    private InputUtils() { }
    public static String value(EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }
    public static void hideKeyboard(Context context, View view) {
        InputMethodManager manager = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null) manager.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }
    public static TextWatcher simpleWatcher(Consumer<CharSequence> action) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { action.accept(s); }
            @Override public void afterTextChanged(Editable s) { }
        };
    }
}
