package com.example.bulletinboard;

import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.example.bulletinboard.models.Report;
import com.example.bulletinboard.models.User;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FieldValue;

public class OrgInfoPopup extends DialogFragment {

    private static final String ARG_ORG_ID = "ARG_ORG_ID";

    private String orgId;
    private User currentOrg;

    private TextView tvOrgName;
    private TextView tvFollowerCount;
    private TextView tvOrgDescription;
    private Button btnFollow;

    private boolean currentlyFollowing;

    public OrgInfoPopup() {
        // Required empty public constructor
    }

    public static OrgInfoPopup newInstance(String orgId) {
        OrgInfoPopup fragment = new OrgInfoPopup();
        Bundle args = new Bundle();
        args.putString(ARG_ORG_ID, orgId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            orgId = getArguments().getString(ARG_ORG_ID);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.popup_org_info, container, false);
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() != null && getDialog().getWindow() != null && getContext() != null) {
            DisplayMetrics metrics = getResources().getDisplayMetrics();
            int maxHeight = (int) (metrics.heightPixels * 0.78);

            getDialog().getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    maxHeight
            );
            getDialog().getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView btnClose = view.findViewById(R.id.btn_close);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> dismiss());
        }

        tvOrgName = view.findViewById(R.id.tv_orgName);
        tvFollowerCount = view.findViewById(R.id.tv_followerCount);
        tvOrgDescription = view.findViewById(R.id.tv_orgDescription);
        btnFollow = view.findViewById(R.id.btn_orgFollow);
        Button btnReport = view.findViewById(R.id.btn_reportOrg);

        if (btnReport != null) {
            btnReport.setOnClickListener(v -> submitReport());
        }

        if (orgId != null) {
            loadOrganization();
            bindFollowLogic();
        }
    }

    private void loadOrganization() {
        FirebaseHelper.getDb()
                .collection("users")
                .document(orgId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        currentOrg = snapshot.toObject(User.class);
                        if (currentOrg != null) {
                            if (tvOrgName != null) {
                                String name = currentOrg.getOrgName() != null ? currentOrg.getOrgName() : "Organization";
                                tvOrgName.setText(name);
                            }

                            updateFollowerCountDisplay(currentOrg.getFollowerCount());

                            if (tvOrgDescription != null) {
                                String desc = currentOrg.getDescription();
                                if (desc != null && !desc.trim().isEmpty()) {
                                    tvOrgDescription.setText(desc);
                                } else {
                                    tvOrgDescription.setText("No description provided.");
                                }
                            }
                        }
                    }
                });
    }

    private void updateFollowerCountDisplay(int count) {
        if (tvFollowerCount != null) {
            String text = count + (count == 1 ? " follower" : " followers");
            tvFollowerCount.setText(text);
        }
    }

    private void followOrganization() {
        String currentUid = FirebaseHelper.getCurrentUid();
        if (currentUid == null || orgId == null) return;

        if (btnFollow != null) btnFollow.setEnabled(false);

        FirebaseHelper.getDb()
                .collection("users")
                .document(currentUid)
                .update("followedOrgs", FieldValue.arrayUnion(orgId))
                .addOnSuccessListener(v -> {
                    Toast.makeText(getContext(), "Organization followed!", Toast.LENGTH_SHORT).show();
                    if (currentOrg != null) {
                        currentOrg.setFollowerCount(currentOrg.getFollowerCount() + 1);
                        updateFollowerCountDisplay(currentOrg.getFollowerCount());
                    }
                    bindFollowLogic();
                })
                .addOnFailureListener(e -> {
                    if (btnFollow != null) btnFollow.setEnabled(true);
                });

        FirebaseHelper.getDb()
                .collection("users")
                .document(orgId)
                .update("followerCount", FieldValue.increment(1));
    }

    private void unfollowOrganization() {
        String currentUid = FirebaseHelper.getCurrentUid();
        if (currentUid == null || orgId == null) return;

        if (btnFollow != null) btnFollow.setEnabled(false);

        FirebaseHelper.getDb()
                .collection("users")
                .document(currentUid)
                .update("followedOrgs", FieldValue.arrayRemove(orgId))
                .addOnSuccessListener(v -> {
                    Toast.makeText(getContext(), "Organization unfollowed!", Toast.LENGTH_SHORT).show();
                    if (currentOrg != null) {
                        currentOrg.setFollowerCount(Math.max(0, currentOrg.getFollowerCount() - 1));
                        updateFollowerCountDisplay(currentOrg.getFollowerCount());
                    }
                    bindFollowLogic();
                })
                .addOnFailureListener(e -> {
                    if (btnFollow != null) btnFollow.setEnabled(true);
                });

        FirebaseHelper.getDb()
                .collection("users")
                .document(orgId)
                .update("followerCount", FieldValue.increment(-1));
    }

    private void bindFollowLogic() {
        String currentUid = FirebaseHelper.getCurrentUid();
        if (currentUid == null || orgId == null) return;

        FirebaseHelper.getDb()
                .collection("users")
                .document(currentUid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    User user = snapshot.toObject(User.class);
                    if (user != null) {
                        currentlyFollowing = user.getFollowedOrgs() != null && user.getFollowedOrgs().contains(orgId);

                        if (btnFollow != null) {
                            btnFollow.setText(currentlyFollowing ? "UNFOLLOW" : "FOLLOW");

                            if (currentlyFollowing) {
                                btnFollow.setOnClickListener(v -> unfollowOrganization());
                            } else {
                                btnFollow.setOnClickListener(v -> followOrganization());
                            }
                            btnFollow.setEnabled(true);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    if (btnFollow != null) btnFollow.setEnabled(true);
                });
    }

    private void submitReport() {
        if (orgId == null) return;
        String currentUid = FirebaseHelper.getCurrentUid();

        Report report = new Report(
                null,
                "org",
                orgId,
                currentUid,
                Timestamp.now()
        );

        FirebaseHelper.getDb().collection("reports")
                .add(report)
                .addOnSuccessListener(ref -> Toast.makeText(getContext(), "Report submitted. Thank you for keeping campus safe.", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Failed to submit report: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}