package com.sarbondhu.app.ui.admin;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputLayout;
import com.sarbondhu.app.ui.common.PhotoPicker;
import com.sarbondhu.app.ui.common.PhotoBox;
import com.sarbondhu.app.R;
import com.sarbondhu.app.data.model.Fertilizer;
import com.sarbondhu.app.session.Session;
import com.sarbondhu.app.util.BanglaNumber;

import java.util.Map;

public class FertilizerFormActivity extends AppCompatActivity {

    private static final String EXTRA_ID = "fertilizer_id";

    private FertilizerFormViewModel viewModel;
    private EditText name;
    private EditText category;
    private EditText npk;
    private EditText price;
    private MaterialAutoCompleteTextView unit;
    private MaterialAutoCompleteTextView type;
    private String[] typeLabels;
    private EditText description;
    private EditText usage;
    private EditText crops;

    /** @param fertilizerId null to add a new fertilizer */
    public static Intent newIntent(Context context, String fertilizerId) {
        return new Intent(context, FertilizerFormActivity.class).putExtra(EXTRA_ID, fertilizerId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        PhotoPicker picker = new PhotoPicker(this, uri -> viewModel.getPhoto().picked(uri));
        if (!Session.get().isAdmin()) {
            finish();
            return;
        }
        setContentView(R.layout.activity_fertilizer_form);

        name = findViewById(R.id.name);
        category = findViewById(R.id.category);
        npk = findViewById(R.id.npk);
        price = findViewById(R.id.price);
        unit = findViewById(R.id.unit);
        type = findViewById(R.id.type);
        typeLabels = getResources().getStringArray(R.array.fertilizer_type_labels);
        type.setSimpleItems(typeLabels);
        unit.setSimpleItems(R.array.unit_labels);
        description = findViewById(R.id.description);
        usage = findViewById(R.id.usage);
        crops = findViewById(R.id.crops);

        String id = getIntent().getStringExtra(EXTRA_ID);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(id == null ? R.string.add_fertilizer : R.string.edit_fertilizer);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());
        if (id != null) {
            toolbar.inflateMenu(R.menu.form_delete);
            toolbar.setOnMenuItemClickListener(item -> {
                confirmDelete();
                return true;
            });
        }
        if (savedInstanceState == null && id == null) {
            unit.setText(getString(R.string.default_unit), false);
        }

        viewModel = new ViewModelProvider(this).get(FertilizerFormViewModel.class);
        PhotoBox.bind(findViewById(R.id.photo_section), this, viewModel.getPhoto(), picker,
                R.drawable.ic_fertilizer, false);
        // Fill once; after rotation the fields restore themselves.
        boolean restoring = savedInstanceState != null;
        viewModel.getExisting().observe(this, f -> {
            if (!restoring) {
                fill(f);
            }
        });
        viewModel.getFieldErrors().observe(this, this::showErrors);
        viewModel.getSaving().observe(this, busy -> updateSaveButton());
        viewModel.getPhoto().getBusy().observe(this, busy -> updateSaveButton());
        viewModel.getDone().observe(this, event -> {
            Integer message = event.take();
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        viewModel.getFailure().observe(this, event -> {
            Integer message = event.take();
            if (message != null) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            }
        });
        viewModel.start(id);

        findViewById(R.id.save_button).setOnClickListener(v -> viewModel.save(
                text(name), typeCode(), text(category), text(npk), text(price), text(unit),
                text(description), text(usage), text(crops)));
    }

    private void fill(Fertilizer f) {
        name.setText(f.getName());
        category.setText(f.getCategory());
        npk.setText(f.getNpkRatio());
        price.setText(BanglaNumber.plain(f.getUnitPrice()));
        unit.setText(f.getUnit(), false);
        int typeIndex = FertilizerFormViewModel.typeIndex(f.getType());
        type.setText(typeIndex < 0 ? "" : typeLabels[typeIndex], false);
        description.setText(f.getDescription());
        usage.setText(f.getUsage());
        crops.setText(String.join(", ", f.getRecommendedCrops()));
    }

    private void showErrors(Map<FertilizerFormViewModel.Field, Integer> errors) {
        setError(R.id.name_layout, errors.get(FertilizerFormViewModel.Field.NAME));
        setError(R.id.type_layout, errors.get(FertilizerFormViewModel.Field.TYPE));
        setError(R.id.price_layout, errors.get(FertilizerFormViewModel.Field.PRICE));
        setError(R.id.unit_layout, errors.get(FertilizerFormViewModel.Field.UNIT));
    }

    private void setError(int layoutId, Integer message) {
        TextInputLayout layout = findViewById(layoutId);
        layout.setError(message == null ? null : getString(message));
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setMessage(getString(R.string.confirm_delete_fertilizer, text(name)))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> viewModel.delete())
                .show();
    }

    /** The picked type as its server code, or "" when none is picked. */
    private String typeCode() {
        String label = text(type);
        for (int i = 0; i < typeLabels.length; i++) {
            if (typeLabels[i].equals(label)) {
                return FertilizerFormViewModel.TYPE_CODES[i];
            }
        }
        return "";
    }

    static String text(EditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }

    /** Saving waits while a photo is still being prepared or uploaded. */
    private void updateSaveButton() {
        boolean saving = Boolean.TRUE.equals(viewModel.getSaving().getValue());
        boolean photoBusy = Boolean.TRUE.equals(viewModel.getPhoto().getBusy().getValue());
        findViewById(R.id.save_button).setEnabled(!saving && !photoBusy);
    }
}
