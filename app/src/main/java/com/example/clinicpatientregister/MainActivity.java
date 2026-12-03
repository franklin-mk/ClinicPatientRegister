package com.example.clinicpatientregister;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private CollectionReference patientsRef;
    private ListenerRegistration activeListener;

    private EditText etPatientId, etFullName, etAge, etPhone;
    private RadioGroup rgGender;
    private RadioButton rbFemale, rbMale;
    private Spinner spnWard, spnFilterWard;
    private SwitchCompat swAdmitted, swFilterAdmitted;

    private final List<Patient> patientList = new ArrayList<>();
    private PatientAdapter adapter;
    private ArrayAdapter<CharSequence> wardAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        patientsRef = FirebaseFirestore.getInstance().collection("patients");

        etPatientId = findViewById(R.id.etPatientId);
        etFullName = findViewById(R.id.etFullName);
        rgGender = findViewById(R.id.rgGender);
        rbFemale = findViewById(R.id.rbFemale);
        rbMale = findViewById(R.id.rbMale);
        etAge = findViewById(R.id.etAge);
        etPhone = findViewById(R.id.etPhone);
        spnWard = findViewById(R.id.spnWard);
        swAdmitted = findViewById(R.id.swAdmitted);

        spnFilterWard = findViewById(R.id.spnFilterWard);
        swFilterAdmitted = findViewById(R.id.swFilterAdmitted);

        // Form Ward Spinner (high-contrast spinner_item)
        wardAdapter = ArrayAdapter.createFromResource(
                this, R.array.wards_array, R.layout.spinner_item);
        wardAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnWard.setAdapter(wardAdapter);

        // Bonus Filter Ward Spinner
        ArrayAdapter<CharSequence> filterAdapter = ArrayAdapter.createFromResource(
                this, R.array.wards_filter_array, R.layout.spinner_item);
        filterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnFilterWard.setAdapter(filterAdapter);

        RecyclerView rvPatients = findViewById(R.id.rvPatients);
        rvPatients.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PatientAdapter(patientList, this::populateForm);
        rvPatients.setAdapter(adapter);

        Button btnAdd = findViewById(R.id.btnAdd);
        Button btnFind = findViewById(R.id.btnFind);
        Button btnUpdate = findViewById(R.id.btnUpdate);
        Button btnDelete = findViewById(R.id.btnDelete);

        btnAdd.setOnClickListener(v -> addPatient());
        btnFind.setOnClickListener(v -> findPatient());
        btnUpdate.setOnClickListener(v -> updatePatient());
        btnDelete.setOnClickListener(v -> deletePatient());

        // Re-query Firestore whenever Ward filter or Admitted-only switch changes
        spnFilterWard.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                listenToFilteredPatients();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        swFilterAdmitted.setOnCheckedChangeListener((buttonView, isChecked) ->
                listenToFilteredPatients());
    }

    @Override
    protected void onStart() {
        super.onStart();
        listenToFilteredPatients();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (activeListener != null) {
            activeListener.remove();
            activeListener = null;
        }
    }

    // BONUS: Dynamic Firestore Query using whereEqualTo()
    private void listenToFilteredPatients() {
        if (activeListener != null) {
            activeListener.remove();
        }

        Query query = patientsRef;

        String selectedWard = spnFilterWard.getSelectedItem().toString();
        if (!"All Wards".equals(selectedWard)) {
            query = query.whereEqualTo("ward", selectedWard);
        }

        if (swFilterAdmitted.isChecked()) {
            query = query.whereEqualTo("admitted", true);
        }

        activeListener = query.addSnapshotListener((snapshots, e) -> {
            if (e != null || snapshots == null) {
                toast("Filter error: " + (e != null ? e.getMessage() : ""));
                return;
            }
            patientList.clear();
            patientList.addAll(snapshots.toObjects(Patient.class));
            adapter.notifyDataSetChanged();
        });
    }

    // CREATE
    private void addPatient() {
        Patient patient = validateAndBuildPatient();
        if (patient == null) return;

        DocumentReference doc = patientsRef.document(patient.getPatientId());
        doc.get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                etPatientId.setError("ID already exists. Use Update.");
                toast(patient.getPatientId() + " already exists!");
                return;
            }
            doc.set(patient)
                    .addOnSuccessListener(unused -> {
                        toast("Patient " + patient.getPatientId() + " registered");
                        clearForm();
                    })
                    .addOnFailureListener(e -> toast("Add failed: " + e.getMessage()));
        }).addOnFailureListener(e -> toast("Check failed: " + e.getMessage()));
    }

    // READ (Single)
    private void findPatient() {
        String id = validIdOrNull();
        if (id == null) return;

        patientsRef.document(id).get()
                .addOnSuccessListener(snapshot -> {
                    Patient p = snapshot.toObject(Patient.class);
                    if (p == null) {
                        toast("No patient found with ID " + id);
                    } else {
                        populateForm(p);
                        toast("Patient loaded");
                    }
                })
                .addOnFailureListener(e -> toast("Search failed: " + e.getMessage()));
    }

    // UPDATE
    private void updatePatient() {
        Patient patient = validateAndBuildPatient();
        if (patient == null) return;

        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", patient.getFullName());
        updates.put("gender", patient.getGender());
        updates.put("age", patient.getAge());
        updates.put("phone", patient.getPhone());
        updates.put("ward", patient.getWard());
        updates.put("admitted", patient.isAdmitted());

        patientsRef.document(patient.getPatientId()).update(updates)
                .addOnSuccessListener(unused ->
                        toast("Patient " + patient.getPatientId() + " updated"))
                .addOnFailureListener(e ->
                        toast("Update failed: " + e.getMessage()));
    }

    // DELETE
    private void deletePatient() {
        String id = validIdOrNull();
        if (id == null) return;

        new AlertDialog.Builder(this)
                .setTitle("Delete Patient " + id + "?")
                .setMessage("This action will permanently remove the patient record.")
                .setPositiveButton("Delete", (dialog, which) ->
                        patientsRef.document(id).delete()
                                .addOnSuccessListener(unused -> {
                                    toast("Patient " + id + " deleted");
                                    clearForm();
                                })
                                .addOnFailureListener(e ->
                                        toast("Delete failed: " + e.getMessage())))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private String validIdOrNull() {
        String id = etPatientId.getText().toString().trim().toUpperCase();
        if (!id.matches("^P\\d{4}$")) {
            etPatientId.setError("Format must be P followed by 4 digits (e.g. P0001)");
            etPatientId.requestFocus();
            return null;
        }
        etPatientId.setText(id);
        return id;
    }

    private Patient validateAndBuildPatient() {
        String id = validIdOrNull();
        if (id == null) return null;

        String name = etFullName.getText().toString().trim();
        if (name.length() < 3) {
            etFullName.setError("Name required (at least 3 characters)");
            etFullName.requestFocus();
            return null;
        }

        int checkedGenderId = rgGender.getCheckedRadioButtonId();
        if (checkedGenderId == -1) {
            toast("Please select Female or Male");
            return null;
        }
        String gender = (checkedGenderId == R.id.rbFemale) ? "Female" : "Male";

        int age;
        try {
            age = Integer.parseInt(etAge.getText().toString().trim());
        } catch (NumberFormatException ex) {
            etAge.setError("Enter a valid age (0-120)");
            etAge.requestFocus();
            return null;
        }
        if (age < 0 || age > 120) {
            etAge.setError("Age must be between 0 and 120");
            etAge.requestFocus();
            return null;
        }

        String phone = etPhone.getText().toString().trim();
        if (!phone.matches("^(07|01)\\d{8}$")) {
            etPhone.setError("Must be 10 digits starting with 07 or 01");
            etPhone.requestFocus();
            return null;
        }

        String ward = spnWard.getSelectedItem().toString();
        boolean admitted = swAdmitted.isChecked();

        return new Patient(id, name, gender, age, phone, ward, admitted);
    }

    private void populateForm(Patient p) {
        etPatientId.setText(p.getPatientId());
        etFullName.setText(p.getFullName());
        if ("Female".equalsIgnoreCase(p.getGender())) {
            rbFemale.setChecked(true);
        } else {
            rbMale.setChecked(true);
        }
        etAge.setText(String.valueOf(p.getAge()));
        etPhone.setText(p.getPhone());

        int pos = wardAdapter.getPosition(p.getWard());
        if (pos >= 0) spnWard.setSelection(pos);

        swAdmitted.setChecked(p.isAdmitted());
    }

    private void clearForm() {
        etPatientId.setText("");
        etFullName.setText("");
        rgGender.clearCheck();
        etAge.setText("");
        etPhone.setText("");
        spnWard.setSelection(0);
        swAdmitted.setChecked(false);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}