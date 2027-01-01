package de.baarflieger.mobilewebcam;

import androidx.appcompat.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.preference.DialogPreference;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import com.flask.colorpicker.ColorPickerView;
import com.flask.colorpicker.OnColorSelectedListener;
import com.flask.colorpicker.builder.ColorPickerClickListener;
import com.flask.colorpicker.builder.ColorPickerDialogBuilder;

public class ColorDialogPreference extends DialogPreference {
	private String color = "#FFFFFFFF"; // Default color as string
	private Context mContext;

	public ColorDialogPreference(Context context, AttributeSet attrs) {
		super(context, attrs);
		mContext = context;
		setPersistent(true);
	}

	public ColorDialogPreference(Context context, AttributeSet attrs, int defStyle) {
		super(context, attrs, defStyle);
		mContext = context;
		setPersistent(true);
	}

	@Override
	protected void onClick() {
		int initialColor = convertColorStringToInt(color); // Convert stored string color to integer

		AlertDialog dialog = ColorPickerDialogBuilder
				.with(mContext)
				.setTitle("Choose color")
				.initialColor(initialColor)
				.wheelType(ColorPickerView.WHEEL_TYPE.FLOWER)
				.density(12)
				.showColorEdit(true)
				.setColorEditTextColor(Color.BLACK)
				.showAlphaSlider(true)
				.showColorPreview(true)
				.setOnColorSelectedListener(new OnColorSelectedListener() {
					@Override
					public void onColorSelected(int selectedColor) {
						// Optional: Handle live color selection
					}
				})
				.setPositiveButton("ok", new ColorPickerClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int selectedColor, Integer[] allColors) {
						color = String.format("#%08X", selectedColor);
						persistString(color); // Persist the selected color as string
						callChangeListener(color); // Notify the change listener
					}
				})
				.setNegativeButton("cancel", (d, which) -> {
					// Handle cancellation
				})
				.build();

		dialog.setOnShowListener(dialogInterface -> {
			try {
				if (dialog.getWindow() != null) {
					EditText colorEdit = findEditText(dialog.getWindow().getDecorView());
					if (colorEdit != null) {
						colorEdit.setTextColor(Color.BLACK);
						colorEdit.setBackgroundColor(Color.WHITE);
						colorEdit.setPadding(16, 12, 16, 12);
						colorEdit.setSingleLine(true);
						colorEdit.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);

						colorEdit.addTextChangedListener(new TextWatcher() {
							@Override
							public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

							@Override
							public void onTextChanged(CharSequence s, int start, int before, int count) {}

							@Override
							public void afterTextChanged(Editable s) {
								colorEdit.setTextColor(Color.BLACK);
								colorEdit.setBackgroundColor(Color.WHITE);
							}
						});

						colorEdit.setOnEditorActionListener((v, actionId, event) -> {
							if (actionId == EditorInfo.IME_ACTION_DONE || 
								actionId == EditorInfo.IME_ACTION_NEXT || 
								actionId == EditorInfo.IME_ACTION_GO || 
								actionId == EditorInfo.IME_NULL || 
								(event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {

								InputMethodManager imm = (InputMethodManager) mContext.getSystemService(Context.INPUT_METHOD_SERVICE);
								if (imm != null) {
									imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
								}
								colorEdit.clearFocus();
								return true;
							}
							return false;
						});
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
			}
		});

		dialog.show();
	}

	private EditText findEditText(View view) {
		if (view instanceof EditText) {
			return (EditText) view;
		}
		if (view instanceof ViewGroup) {
			ViewGroup vg = (ViewGroup) view;
			for (int i = 0; i < vg.getChildCount(); i++) {
				EditText et = findEditText(vg.getChildAt(i));
				if (et != null) return et;
			}
		}
		return null;
	}

	private int convertColorStringToInt(String colorStr) {
		try {
			if (colorStr != null && !colorStr.trim().isEmpty()) {
				return Color.parseColor(colorStr);
			}
		} catch (Exception ignored) {}
		return 0xFFFFFFFF; // Default color in case of error
	}

	@Override
	protected void onSetInitialValue(boolean restorePersistedValue, Object defaultValue) {
		if (restorePersistedValue) {
			// Restore existing state
			color = getPersistedString("#FFFFFFFF"); // Default to white
		} else {
			// Set default state from the XML attribute
			color = (String) defaultValue;
			persistString(color);
		}
	}
}
