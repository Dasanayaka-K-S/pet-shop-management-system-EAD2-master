package com.petshopmanagementsystem.Pet.shop.management.system.service;

import com.petshopmanagementsystem.Pet.shop.management.system.model.Appointment;
import com.petshopmanagementsystem.Pet.shop.management.system.model.Vet;
import com.petshopmanagementsystem.Pet.shop.management.system.repo.AppointmentRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class VetAvailabilityService {

    @Autowired
    private vetService vetService;

    @Autowired
    private AppointmentRepo appointmentRepo;

    /**
     * 🔄 SMART VET AVAILABILITY LOGIC
     * Updates vet availability based on their appointments
     */
    @Transactional
    public void updateVetAvailability(int vetId) {
        Vet vet = vetService.getVetById(vetId);
        if (vet == null) {
            System.err.println("❌ Vet not found: " + vetId);
            return;
        }

        String currentAvailability = vet.getAvailability();
        String newAvailability = calculateVetAvailability(vetId);

        if (!newAvailability.equals(currentAvailability)) {
            vet.setAvailability(newAvailability);
            vetService.updateVet(vet);
            System.out.println("✅ Updated Dr. " + vet.getVet_name() + " availability: "
                    + currentAvailability + " → " + newAvailability);
        }
    }

    /**
     * 🧠 CALCULATE VET AVAILABILITY LOGIC
     * Priority order:
     * 1. On Leave (manual override - highest priority)
     * 2. Busy (has active "In Progress" appointments)
     * 3. Available (no active appointments)
     */
    private String calculateVetAvailability(int vetId) {
        Vet vet = vetService.getVetById(vetId);

        // Don't auto-change if manually set to "On Leave"
        if ("On Leave".equals(vet.getAvailability())) {
            return "On Leave";
        }

        // Check for "In Progress" appointments (currently treating patient)
        long inProgressCount = appointmentRepo.countAppointmentsByVetIdAndStatus(vetId, "In Progress");
        if (inProgressCount > 0) {
            return "Busy";
        }

        // Check for upcoming appointments starting within next 15 minutes
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next15Min = now.plusMinutes(15);
        long upcomingSoon = appointmentRepo.countUpcomingAppointmentsForVet(vetId, now, next15Min);
        if (upcomingSoon > 0) {
            return "Busy"; // Preparing for upcoming appointment
        }

        // Default: Available
        return "Available";
    }

    /**
     * 🔄 Update all vets' availability
     * Call this when you need to refresh all vets
     */
    @Transactional
    public void updateAllVetsAvailability() {
        List<Vet> allVets = vetService.getAllVets();
        System.out.println("\n🔄 Updating availability for " + allVets.size() + " veterinarians...");

        for (Vet vet : allVets) {
            updateVetAvailability(vet.getVet_id());
        }

        System.out.println("✅ All vet availabilities updated!\n");
    }

    /**
     * ⏰ SCHEDULED TASK: Auto-check and update appointments every 5 minutes
     * This will:
     * 1. Start scheduled appointments that should be "In Progress"
     * 2. Complete appointments that have passed their end time
     * 3. Update vet availability accordingly
     */
    @Scheduled(fixedRate = 300000) // Run every 5 minutes (300,000 ms)
    @Transactional
    public void autoUpdateAppointmentsAndVetAvailability() {
        System.out.println("\n⏰ [SCHEDULED TASK] Auto-checking appointments at " + LocalDateTime.now());

        LocalDateTime now = LocalDateTime.now();

        // 1️⃣ Auto-start scheduled appointments that should be in progress
        List<Appointment> scheduledAppointments = appointmentRepo.findByStatus("Scheduled");
        int autoStarted = 0;

        for (Appointment apt : scheduledAppointments) {
            // If appointment time has arrived (within last 5 minutes)
            if (apt.getAppointment_date().isBefore(now) &&
                    apt.getAppointment_date().isAfter(now.minusMinutes(5))) {

                apt.setStatus("In Progress");
                apt.setUpdated_at(now);
                appointmentRepo.save(apt);

                System.out.println("🟢 Auto-started: " + apt.getPet().getPet_name()
                        + " with Dr. " + apt.getVet().getVet_name());

                // Update vet to "Busy"
                updateVetAvailability(apt.getVet().getVet_id());
                autoStarted++;
            }
        }

        // 2️⃣ Auto-complete appointments that have passed their end time
        List<Appointment> inProgressAppointments = appointmentRepo.findByStatus("In Progress");
        int autoCompleted = 0;

        for (Appointment apt : inProgressAppointments) {
            apt.calculateEndTime(); // Ensure end time is calculated

            // If appointment end time has passed (more than 5 minutes ago)
            if (apt.getAppointment_end_time() != null &&
                    apt.getAppointment_end_time().isBefore(now.minusMinutes(5))) {

                apt.setStatus("Completed");
                apt.setUpdated_at(now);
                appointmentRepo.save(apt);

                System.out.println("✅ Auto-completed: " + apt.getPet().getPet_name()
                        + " with Dr. " + apt.getVet().getVet_name());

                // Update vet availability
                updateVetAvailability(apt.getVet().getVet_id());
                autoCompleted++;
            }
        }

        // 3️⃣ Update all vets' availability
        if (autoStarted > 0 || autoCompleted > 0) {
            System.out.println("📊 Summary: " + autoStarted + " started, " + autoCompleted + " completed");
            updateAllVetsAvailability();
        } else {
            System.out.println("✓ No appointments need auto-update");
        }

        System.out.println("⏰ [SCHEDULED TASK] Completed\n");
    }

    /**
     * 📊 Get vet's current workload statistics
     */
    public VetWorkload getVetWorkload(int vetId) {
        LocalDateTime now = LocalDateTime.now();

        long inProgress = appointmentRepo.countAppointmentsByVetIdAndStatus(vetId, "In Progress");
        long scheduledToday = appointmentRepo.countScheduledAppointmentsTodayForVet(vetId,
                now.toLocalDate().atStartOfDay(),
                now.toLocalDate().atTime(23, 59, 59));
        long totalActive = appointmentRepo.countActiveAppointmentsByVetId(vetId);

        return new VetWorkload(inProgress, scheduledToday, totalActive);
    }

    /**
     * 📊 Workload data class
     */
    public static class VetWorkload {
        private long currentlyInProgress;
        private long scheduledToday;
        private long totalActive;

        public VetWorkload(long currentlyInProgress, long scheduledToday, long totalActive) {
            this.currentlyInProgress = currentlyInProgress;
            this.scheduledToday = scheduledToday;
            this.totalActive = totalActive;
        }

        public long getCurrentlyInProgress() {
            return currentlyInProgress;
        }

        public long getScheduledToday() {
            return scheduledToday;
        }

        public long getTotalActive() {
            return totalActive;
        }
    }
}