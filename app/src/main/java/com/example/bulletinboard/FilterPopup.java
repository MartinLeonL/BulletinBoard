package com.example.bulletinboard;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;

import java.util.HashSet;
import java.util.Set;

public class FilterPopup extends DialogFragment {

    private CheckBox cbClub;
    private CheckBox cbFood;
    private CheckBox cbSport;
    private CheckBox cbSocial;
    private CheckBox cbStudentGov;
    private CheckBox cbOther;

    public FilterPopup() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.popup_filter, container, false);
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

        cbClub = view.findViewById(R.id.cb_catClub);
        cbFood = view.findViewById(R.id.cb_catFood);
        cbSport = view.findViewById(R.id.cb_catSport);
        cbSocial = view.findViewById(R.id.cb_catSocial);
        cbStudentGov = view.findViewById(R.id.cb_catStudentGov);
        cbOther = view.findViewById(R.id.cb_catOther);

        setupChipBackgrounds(view);
        loadCurrentFilterStates();

        Button btnSave = view.findViewById(R.id.btn_saveFilter);
        if (btnSave != null) {
            btnSave.setOnClickListener(v -> saveFilterSelection());
        }
    }

    private void setupChipBackgrounds(View view) {
        setChipStyle(view.findViewById(R.id.tv_chipClub), "#8A2BE2");
        setChipStyle(view.findViewById(R.id.tv_chipFood), "#D32F2F");
        setChipStyle(view.findViewById(R.id.tv_chipSport), "#388E3C");
        setChipStyle(view.findViewById(R.id.tv_chipSocial), "#F57C00");
        setChipStyle(view.findViewById(R.id.tv_chipStudentGov), "#1976D2");
        setChipStyle(view.findViewById(R.id.tv_chipOther), "#616161");
    }

    private void setChipStyle(TextView tv, String colorHex) {
        if (tv == null) return;
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setCornerRadius(20f);
        shape.setColor(Color.parseColor(colorHex));
        tv.setBackground(shape);
    }

    private void loadCurrentFilterStates() {
        Set<String> active = FilterManager.getActiveCategories();
        if (cbClub != null) cbClub.setChecked(active.contains("CLUB"));
        if (cbFood != null) cbFood.setChecked(active.contains("FOOD"));
        if (cbSport != null) cbSport.setChecked(active.contains("SPORT"));
        if (cbSocial != null) cbSocial.setChecked(active.contains("SOCIAL"));
        if (cbStudentGov != null) cbStudentGov.setChecked(active.contains("STUDENT GOV"));
        if (cbOther != null) cbOther.setChecked(active.contains("OTHER"));
    }

    private void saveFilterSelection() {
        Set<String> selected = new HashSet<>();
        if (cbClub != null && cbClub.isChecked()) selected.add("CLUB");
        if (cbFood != null && cbFood.isChecked()) selected.add("FOOD");
        if (cbSport != null && cbSport.isChecked()) selected.add("SPORT");
        if (cbSocial != null && cbSocial.isChecked()) selected.add("SOCIAL");
        if (cbStudentGov != null && cbStudentGov.isChecked()) selected.add("STUDENT GOV");
        if (cbOther != null && cbOther.isChecked()) selected.add("OTHER");

        FilterManager.setActiveCategories(selected);

        Fragment currentFragment = getParentFragmentManager().findFragmentById(R.id.fcv_fragmentContainer);
        if (currentFragment instanceof ListScreen) {
            ((ListScreen) currentFragment).refreshFilters();
        } else if (currentFragment instanceof MapScreen) {
            ((MapScreen) currentFragment).refreshFilters();
        }

        dismiss();
    }
}