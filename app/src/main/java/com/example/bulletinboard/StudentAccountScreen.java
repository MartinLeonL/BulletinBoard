package com.example.bulletinboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

import com.example.bulletinboard.models.User;

public class StudentAccountScreen extends Fragment {

    private RecyclerView rvFollowedOrganizations;
    private OrgAdapter orgAdapter;

    public StudentAccountScreen() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_student_account_screen, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Button btnSignOut = view.findViewById(R.id.btn_signOut);
        if (btnSignOut != null) {
            btnSignOut.setOnClickListener(v -> logout());
        }

        rvFollowedOrganizations = view.findViewById(R.id.followingRecyclerView);

        rvFollowedOrganizations.setLayoutManager(
                new LinearLayoutManager(requireContext())
        );

        orgAdapter = new OrgAdapter(organization -> {

            OrgInfoPopup popup = OrgInfoPopup.newInstance(organization);

            popup.show(
                    getParentFragmentManager(),
                    "OrgInfoPopup"
            );

        });

        rvFollowedOrganizations.setAdapter(orgAdapter);

        loadUserProfile(view);
        loadFollowedOrganizations();
    }

    private void loadUserProfile(View view) {
        String uid = FirebaseHelper.getCurrentUid();
        if (uid == null) {
            navigateTo(new LoginScreen());
            return;
        }

        TextView tvUsernameTitle = view.findViewById(R.id.username_title);
        TextView tvAccountType = view.findViewById(R.id.username);

        FirebaseHelper.getDb().collection("users").document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        User user = doc.toObject(User.class);
                        if (user != null && tvUsernameTitle != null) {
                            String displayName = user.getUsername() != null ? user.getUsername() : user.getEmail();
                            tvUsernameTitle.setText(displayName);
                        }
                        if (tvAccountType != null) {
                            tvAccountType.setText("(Student)");
                        }
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Failed to load profile", Toast.LENGTH_SHORT).show());
    }
    private void loadFollowedOrganizations() {

        String uid = FirebaseHelper.getCurrentUid();

        if (uid == null) {
            return;
        }

        FirebaseHelper.getDb()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(userDoc -> {

                    if (!userDoc.exists()) {
                        return;
                    }

                    List<String> orgIds = (List<String>) userDoc.get("followedOrgs");

                    if (orgIds == null || orgIds.isEmpty()) {
                        orgAdapter.setOrganizations(new ArrayList<>(), new ArrayList<>());
                        return;
                    }

                    List<Task<DocumentSnapshot>> tasks = new ArrayList<>();

                    for (String orgId : orgIds) {

                        tasks.add(
                                FirebaseHelper.getDb()
                                        .collection("users")
                                        .document(orgId)
                                        .get()
                        );
                    }

                    Tasks.whenAllSuccess(tasks)
                            .addOnSuccessListener(results -> {

                                List<String> organizationNames = new ArrayList<>();
                                List<String> organizationIds = new ArrayList<>();

                                for (Object result : results) {

                                    DocumentSnapshot orgDoc =
                                            (DocumentSnapshot) result;

                                    if (orgDoc.exists()) {

                                        String name = orgDoc.getString("orgName");
                                        String id = orgDoc.getString("uid");

                                        if (name != null) {
                                            organizationNames.add(name);
                                            organizationIds.add(id);
                                        }
                                    }
                                }

                                if (isAdded()) {
                                    orgAdapter.setOrganizations(organizationNames, organizationIds);
                                }
                            })
                            .addOnFailureListener(e -> {
                                if (isAdded()) {
                                    Toast.makeText(requireContext(),
                                            "Failed to load organizations",
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(),
                                "Failed to retrieve followed organizations",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void logout() {
        FirebaseHelper.logout();
        navigateTo(new LoginScreen());
    }

    private void navigateTo(Fragment fragment) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).replaceFragment(fragment);
        }
    }
}