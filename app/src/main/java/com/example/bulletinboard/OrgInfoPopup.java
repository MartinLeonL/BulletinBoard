package com.example.bulletinboard;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import com.example.bulletinboard.models.User;
import com.google.firebase.firestore.FieldValue;

public class OrgInfoPopup extends DialogFragment {

    private static final String ARG_ORG_ID = "ARG_ORG_ID";

    private String orgId;
    private User currentOrg;

    Button btnFollow;

    boolean currentlyFollowing;

    public OrgInfoPopup() {
        // Required empty public constructor
    }

    public static OrgInfoPopup newInstance(String orgId)
    {
        OrgInfoPopup fragment = new OrgInfoPopup();

        Bundle args = new Bundle();
        args.putString(ARG_ORG_ID, orgId);

        fragment.setArguments(args);

        return fragment;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        if (getArguments() != null)
        {
            orgId = getArguments().getString(ARG_ORG_ID);
        }

        loadOrganization();

        //bindFollowLogic();

        return inflater.inflate(R.layout.popup_org_info, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Button btnClose = view.findViewById(R.id.btn_close);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> dismiss());
        }

        btnFollow = view.findViewById(R.id.btn_orgFollow);


    }

    private void loadOrganization()
    {
        FirebaseHelper.getDb()
                .collection("users")
                .document(orgId)
                .get()
                .addOnSuccessListener(snapshot ->
                {
                    currentOrg = snapshot.toObject(User.class);

                    if (currentOrg != null)
                    {
                        bindFollowLogic();
                    }
                });
    }

    private void followOrganization()
    {
        String currentUid = FirebaseHelper.getCurrentUid();

        if (currentUid == null || orgId == null)
            return;

        btnFollow.setEnabled(false);

        FirebaseHelper.getDb()
                .collection("users")
                .document(currentUid)
                .update("followedOrgs", FieldValue.arrayUnion(orgId))
                .addOnSuccessListener(v ->
                {
                    Toast.makeText(requireContext(), "Organization followed!", Toast.LENGTH_SHORT).show();

                    bindFollowLogic();
                }).addOnFailureListener(e ->
                {
                    btnFollow.setEnabled(true);
                });

        FirebaseHelper.getDb()
                .collection("users")
                .document(orgId)
                .update("followerCount", FieldValue.increment(1));
    }

    private void unfollowOrganization()
    {
        String currentUid = FirebaseHelper.getCurrentUid();

        if (currentUid == null || orgId == null)
            return;

        btnFollow.setEnabled(false);

        FirebaseHelper.getDb()
                .collection("users")
                .document(currentUid)
                .update("followedOrgs", FieldValue.arrayRemove(orgId))
                .addOnSuccessListener(v ->
                {
                    Toast.makeText(requireContext(), "Organization unfollowed!", Toast.LENGTH_SHORT).show();

                    bindFollowLogic();
                }).addOnFailureListener(e ->
                {
                    btnFollow.setEnabled(true);
                });

        FirebaseHelper.getDb()
                .collection("users")
                .document(orgId)
                .update("followerCount", FieldValue.increment(-1));
    }

    private void bindFollowLogic()
    {
        String currentUid = FirebaseHelper.getCurrentUid();

        if (currentUid == null || orgId == null)
            return;

        FirebaseHelper.getDb()
                .collection("users")
                .document(currentUid)
                .get()
                .addOnSuccessListener(snapshot ->
                {
                    User user = snapshot.toObject(User.class);

                    if (user != null)
                    {
                        currentlyFollowing = user.getFollowedOrgs() != null && user.getFollowedOrgs().contains(orgId);

                        btnFollow.setText(currentlyFollowing ? "Unfollow" : "Follow");

                        if(currentlyFollowing)
                            btnFollow.setOnClickListener(v -> unfollowOrganization());
                        else
                            btnFollow.setOnClickListener(v -> followOrganization());
                    }

                    btnFollow.setEnabled(true);
                }).addOnFailureListener(e ->
                {
                    btnFollow.setEnabled(true);
                });
    }
}