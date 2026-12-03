package com.example.clinicpatientregister;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.PatientViewHolder> {

    public interface OnPatientClickListener {
        void onPatientClick(Patient patient);
    }

    private final List<Patient> patientList;
    private final OnPatientClickListener listener;

    public PatientAdapter(List<Patient> patientList, OnPatientClickListener listener) {
        this.patientList = patientList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_patient, parent, false);
        return new PatientViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {
        Patient p = patientList.get(position);
        holder.tvHeader.setText(p.getPatientId() + " - " + p.getFullName());
        holder.tvDetails.setText(p.getGender() + " • " + p.getAge() + " yrs • "
                + p.getPhone() + " • " + p.getWard());

        if (p.isAdmitted()) {
            holder.tvStatus.setText("ADMITTED");
            holder.tvStatus.setTextColor(Color.parseColor("#C62828"));
        } else {
            holder.tvStatus.setText("OUTPATIENT");
            holder.tvStatus.setTextColor(Color.parseColor("#2E7D32"));
        }

        holder.itemView.setOnClickListener(v -> listener.onPatientClick(p));
    }

    @Override
    public int getItemCount() {
        return patientList.size();
    }

    static class PatientViewHolder extends RecyclerView.ViewHolder {
        TextView tvHeader, tvStatus, tvDetails;

        public PatientViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHeader = itemView.findViewById(R.id.tvRowHeader);
            tvStatus = itemView.findViewById(R.id.tvRowStatus);
            tvDetails = itemView.findViewById(R.id.tvRowDetails);
        }
    }
}