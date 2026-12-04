package com.dekut.register;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Activity 1 – student details. */
public class MainActivity extends BaseActivity {

    private EditText etFullNames, etIdNo, etRegNo;
    private RadioGroup rgGender;
    private Spinner spCourse;
    private TextView tvDepartment;
    private Button btnNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        watchConnection();

        etFullNames = findViewById(R.id.etFullNames);
        etIdNo = findViewById(R.id.etIdNo);
        etRegNo = findViewById(R.id.etRegNo);
        rgGender = findViewById(R.id.rgGender);
        spCourse = findViewById(R.id.spCourse);
        tvDepartment = findViewById(R.id.tvDepartment);
        btnNext = findViewById(R.id.btnNext);

        spCourse.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Courses.dropdownNames()));

        // The department follows the course, so the two can never disagree.
        spCourse.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                tvDepartment.setText(pos == 0
                        ? "Chosen automatically from the course"
                        : Courses.ALL[pos - 1].department);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        btnNext.setOnClickListener(v -> register());
        findViewById(R.id.btnSummary).setOnClickListener(v ->
                startActivity(new Intent(this, SummaryActivity.class)));
    }

    private void register() {
        String name = text(etFullNames);
        String regNo = text(etRegNo).toUpperCase(Locale.ROOT);

        if (name.isEmpty()) { etFullNames.setError("Required"); return; }
        if (!validId(etIdNo)) return;
        int genderId = rgGender.getCheckedRadioButtonId();
        if (genderId == -1) { toast("Please select gender"); return; }
        if (notChosen(spCourse, "a course")) return;

        Courses.Course course = Courses.ALL[spCourse.getSelectedItemPosition() - 1];
        String regError = Courses.checkRegNo(regNo, course, Calendar.getInstance().get(Calendar.YEAR));
        if (regError != null) { etRegNo.setError(regError); return; }

        String idNo = text(etIdNo);
        String gender = ((RadioButton) findViewById(genderId)).getText().toString();

        Map<String, Object> student = new HashMap<>();
        student.put("fullNames", name);
        student.put("idNo", idNo);
        student.put("regNo", regNo);
        student.put("gender", gender);
        student.put("course", course.name);
        student.put("department", course.department);
        student.put("status", "PENDING_PAYMENT");
        student.put("createdAt", ServerValue.TIMESTAMP);

        checkDuplicatesThenSave(idNo, regNo, student);
    }

    /** Looks for an existing student with this ID or reg number before saving. */
    private void checkDuplicatesThenSave(String idNo, String regNo, Map<String, Object> student) {
        btnNext.setEnabled(false); // stops double taps while we check
        DatabaseReference students = FirebaseDatabase.getInstance().getReference("students");

        students.child(idNo).get().addOnCompleteListener(t1 -> {
            if (!t1.isSuccessful()) {
                // Offline (or Firebase unreachable): we cannot check, so save as before.
                btnNext.setEnabled(true);
                save(idNo, student);
                return;
            }

            DataSnapshot existing = t1.getResult();
            if (existing.exists()) {
                btnNext.setEnabled(true);
                String oldReg = existing.child("regNo").getValue(String.class);
                String status = existing.child("status").getValue(String.class);
                if (!regNo.equals(oldReg)) {
                    etIdNo.setError("This ID number is already registered to another student");
                } else if ("CONFIRMED".equals(status)) {
                    etIdNo.setError("You are already registered and paid");
                } else {
                    // Same student, not paid yet: carry on without overwriting anything.
                    toast("Welcome back – continuing your registration");
                    goToLibrary(idNo);
                }
                return;
            }

            // New ID: make sure nobody else already uses this reg number.
            students.orderByChild("regNo").equalTo(regNo).get().addOnCompleteListener(t2 -> {
                btnNext.setEnabled(true);
                if (t2.isSuccessful() && t2.getResult().exists()) {
                    etRegNo.setError("This registration number is already used");
                    return;
                }
                save(idNo, student);
            });
        });
    }

    private void save(String idNo, Map<String, Object> student) {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("students").child(idNo);
        // The completion listener only fires once the SERVER has acknowledged the write,
        // so offline it fires later, automatically, when connectivity returns.
        ref.updateChildren(student).addOnSuccessListener(x ->
                toast("✔ Registration details for " + idNo + " uploaded to Firebase"));

        if (!isOnline()) {
            toast("Offline: details saved on this device. They will upload when internet returns.");
        }
        goToLibrary(idNo);
    }

    private void goToLibrary(String idNo) {
        Intent i = new Intent(this, LibraryActivity.class);
        i.putExtra("idNo", idNo);
        startActivity(i);
    }
}