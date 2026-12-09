package com.unilus.livestocktraceability.ui.common;

import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Turns a date text field into a tap-to-pick field that always holds a valid yyyy-MM-dd string. */
public final class DatePickerHelper {
    private DatePickerHelper() {
    }

    public static void attach(AppCompatActivity activity, TextInputEditText field, String title) {
        field.setFocusable(false);
        field.setCursorVisible(false);
        field.setOnClickListener(v -> {
            MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                    .setTitleText(title)
                    .build();
            picker.addOnPositiveButtonClickListener(millis -> {
                // The picker reports midnight UTC; format in UTC to avoid off-by-one days.
                SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
                field.setText(fmt.format(new Date(millis)));
                field.setError(null);
            });
            picker.show(activity.getSupportFragmentManager(), "date_" + field.getId());
        });
        field.setOnLongClickListener(v -> {
            if (field.getText() != null && field.getText().length() > 0) {
                field.setText("");
                Toast.makeText(activity, "Date cleared", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
    }
}
