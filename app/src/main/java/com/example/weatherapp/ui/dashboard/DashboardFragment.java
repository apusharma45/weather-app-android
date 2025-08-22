package com.example.weatherapp.ui.dashboard;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.weatherapp.R;
import com.example.weatherapp.SignInActivity;
import com.example.weatherapp.databinding.FragmentDashboardBinding;
import com.example.weatherapp.UserProfile; // Import your UserProfile class
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.database.DataSnapshot;

import java.util.Calendar;

public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;
    private EditText textEmail, textName, textDob, textPhone;
    private Button btnEdit, btnLogout, btnDelete;

    private boolean isEditing = false;

    private FirebaseAuth mAuth;
    private DatabaseReference databaseReference;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        mAuth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance().getReference("Users");

        textEmail = binding.textEmail;
        textName = binding.textName;
        textDob = binding.textDob;
        textPhone = binding.textPhone;
        btnEdit = binding.btnEdit;
        btnLogout = binding.btnLogout;
        btnDelete = binding.btnDeleteAccount;

        // function call for loading user data from Firebase
        loadUserData();

        setEditable(false);

        btnEdit.setOnClickListener(v -> toggleEditingState());

        textDob.setOnClickListener(v -> showDatePicker());
        btnLogout.setOnClickListener(v -> logoutUser());
        btnDelete.setOnClickListener(v -> confirmDeleteAccount());

        return root;
    }

    //function for loading user data in the Profile section
    private void loadUserData() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser != null) {
            String userId = currentUser.getUid();
            String email = currentUser.getEmail();

            textEmail.setText(email);

            // Fetching user data from Firebase Realtime Database
            databaseReference.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                    if (dataSnapshot.exists()) {
                        UserProfile userProfile = dataSnapshot.getValue(UserProfile.class);
                        if (userProfile != null) {
                            textName.setText(userProfile.getName());
                            textPhone.setText(userProfile.getPhone());
                            textDob.setText(userProfile.getDob());
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError databaseError) {
                    Log.e("DashboardFragment", "DatabaseError: " + databaseError.getMessage());
                    Toast.makeText(requireContext(), "Failed to load user data. Please try again.", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
    //editing state change to toggle between editing staee and non-editing state
    private void toggleEditingState() {
        isEditing = !isEditing;
        setEditable(isEditing);

        if (isEditing) {
            btnEdit.setText("Done");
            btnEdit.setOnClickListener(v -> {
                saveUserData();
                toggleEditingState();
            });
        } else {
            btnEdit.setText("Edit");
            btnEdit.setOnClickListener(v -> toggleEditingState());
        }
    }

    private void setEditable(boolean editable) {
        int background = editable? R.drawable.edit_text_background2:R.drawable.edit_text_background;
        textName.setFocusable(editable);
        textName.setFocusableInTouchMode(editable);
        textName.setClickable(editable);
        textName.setBackgroundResource(background);

        textPhone.setFocusable(editable);
        textPhone.setFocusableInTouchMode(editable);
        textPhone.setClickable(editable);
        textPhone.setBackgroundResource(background);

        textDob.setFocusable(editable);
        textDob.setFocusableInTouchMode(editable);
        textDob.setClickable(editable);
        textDob.setBackgroundResource(background);
    }

    //to save user data after editing
    private void saveUserData() {
        // Get the current user's data
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();
            String name = textName.getText().toString().trim();
            String phone = textPhone.getText().toString().trim();
            String dob = textDob.getText().toString().trim();

            UserProfile updatedUserProfile = new UserProfile(name, phone, dob);

            databaseReference.child(userId).setValue(updatedUserProfile)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(requireContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(requireContext(), "Failed to update profile", Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    private void showDatePicker() {
        if (isEditing) {
            final Calendar calendar = Calendar.getInstance();
            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    requireContext(),
                    (view, selectedYear, selectedMonth, selectedDay) -> {
                        String date = String.format("%02d-%02d-%04d", selectedDay, selectedMonth + 1, selectedYear);
                        textDob.setText(date);
                    },
                    year, month, day
            );

            datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis());
            datePickerDialog.show();
        }
    }

    private void logoutUser() {
        mAuth.signOut();
        Intent intent = new Intent(getContext(), SignInActivity.class);
        startActivity(intent);
        requireActivity().finish();
    }

    private void confirmDeleteAccount() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Account")
                .setMessage("Are you sure you want to delete your account? This action cannot be undone.")
                .setPositiveButton("Yes", (dialog, which) -> deleteUserAccount())
                .setNegativeButton("No", null)
                .show();
    }

    private void deleteUserAccount() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();

            databaseReference.child(userId).removeValue().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    currentUser.delete().addOnCompleteListener(authTask -> {
                        if (authTask.isSuccessful()) {
                            Toast.makeText(requireContext(), "Account deleted successfully", Toast.LENGTH_SHORT).show();
                            logoutUser();
                        } else {
                            Toast.makeText(requireContext(), "Failed to delete account from authentication", Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    Toast.makeText(requireContext(), "Failed to delete account from database", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
