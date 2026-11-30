
package com.example.bulletinboard;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class OrgAdapter extends RecyclerView.Adapter<OrgAdapter.OrganizationViewHolder> {

    private List<String> organizations;
    private List<String> organizationIds;
    private OnOrganizationClickListener listener;

    public interface OnOrganizationClickListener {
        void onOrganizationClick(String organization);
    }

    public OrgAdapter(OnOrganizationClickListener listener) {
        organizations = new ArrayList<>();
        organizationIds = new ArrayList<>();
        this.listener = listener;
    }

    public void setOrganizations(List<String> newOrganizations, List<String> newOrganizationIds) {
        organizations.clear();
        organizations.addAll(newOrganizations);
        organizationIds.addAll(newOrganizationIds);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OrganizationViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.recycle_listorg, parent, false);

        return new OrganizationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull OrganizationViewHolder holder, int position) {

        String organizationId = organizationIds.get(position);

        holder.organizationName.setText(organizations.get(position));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onOrganizationClick(organizationId);
            }
        });
    }

    @Override
    public int getItemCount() {
        return organizations.size();
    }

    static class OrganizationViewHolder extends RecyclerView.ViewHolder {

        TextView organizationName;

        OrganizationViewHolder(@NonNull View itemView) {
            super(itemView);

            organizationName = itemView.findViewById(R.id.organizationName);
        }
    }
}
