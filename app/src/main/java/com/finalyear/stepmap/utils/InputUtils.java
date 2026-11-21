package com.finalyear.stepmap.utils;

import android.content.Context;

import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputFilter;

import android.view.View;
import android.view.inputmethod.InputMethodManager;

import android.widget.EditText;

import java.util.function.Consumer;

/** Provides shared helpers for reading text fields and handling keyboard input. */
public final class InputUtils {

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Prevents instances of this utility class.
    private InputUtils() {
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Returns the trimmed text value of an input field.
    public static String value(EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    // Hides the keyboard associated with the provided view.
    public static void hideKeyboard(Context context, View view) {
        InputMethodManager manager = (InputMethodManager) context.getSystemService(
                Context.INPUT_METHOD_SERVICE
        );
        if (manager != null) {
            manager.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    // Creates a text watcher that forwards text changes to the supplied action.
    public static TextWatcher simpleWatcher(Consumer<CharSequence> action) {
        return new TextWatcher() {
            // Leaves pre-change text handling unused.
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            // Forwards the updated text to the supplied action.
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                action.accept(s);
            }

            // Leaves post-edit text handling unused.
            @Override
            public void afterTextChanged(Editable s) {
            }
        };
    }

    // Restricts an input field to alphabetic characters and spaces with a maximum length.
    public static void setAlphabeticInputFilter(EditText input, int maxLength) {
        input.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(maxLength),
                (source, start, end, dest, dstart, dend) -> {
                    for (int i = start; i < end; i++) {
                        if (!Character.isLetter(source.charAt(i))
                                && !Character.isWhitespace(source.charAt(i))) {
                            return "";
                        }
                    }
                    return null;
                }
        });
    }

    // Restricts an input field to a maximum number of characters.
    public static void setMaxLength(EditText input, int maxLength) {
        input.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(maxLength)
        });
    }
}
