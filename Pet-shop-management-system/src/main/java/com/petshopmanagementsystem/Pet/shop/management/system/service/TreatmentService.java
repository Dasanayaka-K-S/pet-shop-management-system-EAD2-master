package com.petshopmanagementsystem.Pet.shop.management.system.service;

import com.petshopmanagementsystem.Pet.shop.management.system.model.Appointment;
import com.petshopmanagementsystem.Pet.shop.management.system.model.Treatment;
import com.petshopmanagementsystem.Pet.shop.management.system.repo.TreatmentRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TreatmentService {

    @Autowired
    private TreatmentRepo treatmentRepo;

    @Autowired
    private AppointmentService appointmentService;

    public Treatment saveTreatment(Treatment treatment) {
        System.out.println("=== New Treatment Record Request ===");

        // ✅ Validate required fields
        if (treatment.getDiagnosis() == null || treatment.getDiagnosis().trim().isEmpty()) {
            throw new RuntimeException("Diagnosis is required");
        }

        if (treatment.getTreatment_date() == null) {
            throw new RuntimeException("Treatment date is required");
        }

        // ✅ Set appointment entity if only ID is provided
        if (treatment.getAppointment() == null && treatment.getAppointmentIdForJson() != null) {
            Appointment appointment = appointmentService.findAppointmentById(treatment.getAppointmentIdForJson());
            if (appointment == null) {
                throw new RuntimeException("Appointment not found with ID: " + treatment.getAppointmentIdForJson());
            }

            // ✅ Validate appointment is completed
            if (!"Completed".equals(appointment.getStatus())) {
                throw new RuntimeException("Treatment can only be created for completed appointments");
            }

            treatment.setAppointment(appointment);
        }

        if (treatment.getAppointment() == null) {
            throw new RuntimeException("Appointment is required for treatment record");
        }

        // ✅ Validate treatment date is not in the future
        if (treatment.getTreatment_date().isAfter(LocalDate.now())) {
            throw new RuntimeException("Treatment date cannot be in the future");
        }

        // ✅ Validate follow-up date is after treatment date
        if (treatment.getFollow_up_date() != null &&
                treatment.getFollow_up_date().isBefore(treatment.getTreatment_date())) {
            throw new RuntimeException("Follow-up date must be after treatment date");
        }

        // ✅ Set timestamps
        treatment.setCreated_at(LocalDateTime.now());
        treatment.setUpdated_at(LocalDateTime.now());

        Treatment saved = treatmentRepo.save(treatment);
        enrichTreatment(saved);

        System.out.println("✅ Treatment record created successfully: ID=" + saved.getTreatment_id());
        return saved;
    }

    public Treatment findTreatmentById(int id) {
        Treatment treatment = treatmentRepo.findById(id).orElse(null);
        if (treatment != null) {
            enrichTreatment(treatment);
        }
        return treatment;
    }

    public List<Treatment> findAllTreatments() {
        List<Treatment> treatments = treatmentRepo.findAllOrderedByDate();
        return treatments.stream()
                .map(this::enrichTreatment)
                .collect(Collectors.toList());
    }

    public List<Treatment> findTreatmentsByAppointmentId(int appointmentId) {
        List<Treatment> treatments = treatmentRepo.findByAppointmentId(appointmentId);
        return treatments.stream()
                .map(this::enrichTreatment)
                .collect(Collectors.toList());
    }

    public List<Treatment> findTreatmentsByPetId(int petId) {
        List<Treatment> treatments = treatmentRepo.findByPetId(petId);
        return treatments.stream()
                .map(this::enrichTreatment)
                .collect(Collectors.toList());
    }

    public List<Treatment> findUpcomingFollowUps(int days) {
        LocalDate today = LocalDate.now();
        LocalDate endDate = today.plusDays(days);

        List<Treatment> treatments = treatmentRepo.findUpcomingFollowUps(today, endDate);
        return treatments.stream()
                .map(this::enrichTreatment)
                .collect(Collectors.toList());
    }

    public Treatment updateTreatment(Treatment treatment) {
        System.out.println("=== Update Treatment Record Request: ID=" + treatment.getTreatment_id() + " ===");

        // ✅ Check if treatment exists
        Treatment existing = treatmentRepo.findById(treatment.getTreatment_id()).orElse(null);
        if (existing == null) {
            throw new RuntimeException("Treatment record not found with ID: " + treatment.getTreatment_id());
        }

        // ✅ Validate required fields
        if (treatment.getDiagnosis() == null || treatment.getDiagnosis().trim().isEmpty()) {
            throw new RuntimeException("Diagnosis is required");
        }

        if (treatment.getTreatment_date() == null) {
            throw new RuntimeException("Treatment date is required");
        }

        // ✅ Set appointment entity if only ID is provided
        if (treatment.getAppointment() == null && treatment.getAppointmentIdForJson() != null) {
            Appointment appointment = appointmentService.findAppointmentById(treatment.getAppointmentIdForJson());
            if (appointment == null) {
                throw new RuntimeException("Appointment not found with ID: " + treatment.getAppointmentIdForJson());
            }
            treatment.setAppointment(appointment);
        }

        // ✅ Validate treatment date is not in the future
        if (treatment.getTreatment_date().isAfter(LocalDate.now())) {
            throw new RuntimeException("Treatment date cannot be in the future");
        }

        // ✅ Validate follow-up date is after treatment date
        if (treatment.getFollow_up_date() != null &&
                treatment.getFollow_up_date().isBefore(treatment.getTreatment_date())) {
            throw new RuntimeException("Follow-up date must be after treatment date");
        }

        // ✅ Update timestamp
        treatment.setUpdated_at(LocalDateTime.now());

        Treatment updated = treatmentRepo.save(treatment);
        enrichTreatment(updated);

        System.out.println("✅ Treatment record updated successfully");
        return updated;
    }

    public void deleteTreatment(int id) {
        Treatment treatment = treatmentRepo.findById(id).orElse(null);
        if (treatment != null) {
            System.out.println("🗑️ Deleting treatment record: ID=" + id);
            treatmentRepo.deleteById(id);
        }
    }

    public boolean hasAppointmentTreatment(int appointmentId) {
        return treatmentRepo.countByAppointmentId(appointmentId) > 0;
    }

    // ✅ Enrich treatment with pet, vet, and owner names
    private Treatment enrichTreatment(Treatment treatment) {
        if (treatment.getAppointment() != null) {
            Appointment appointment = treatment.getAppointment();

            treatment.setAppointmentIdForJson(appointment.getAppointment_id());

            if (appointment.getPet() != null) {
                treatment.setPetName(appointment.getPet().getPet_name());

                if (appointment.getPet().getOwner() != null) {
                    treatment.setOwnerName(appointment.getPet().getOwner().getOwner_name());
                }
            }

            if (appointment.getVet() != null) {
                treatment.setVetName(appointment.getVet().getVet_name());
            }
        }
        return treatment;
    }
}