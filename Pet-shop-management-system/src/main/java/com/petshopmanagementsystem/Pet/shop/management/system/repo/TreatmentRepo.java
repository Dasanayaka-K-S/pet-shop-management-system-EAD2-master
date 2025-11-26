package com.petshopmanagementsystem.Pet.shop.management.system.repo;

import com.petshopmanagementsystem.Pet.shop.management.system.model.Treatment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface TreatmentRepo extends JpaRepository<Treatment, Integer> {

    // ✅ Find treatments by appointment ID
    @Query("SELECT t FROM Treatment t WHERE t.appointment.appointment_id = :appointmentId ORDER BY t.treatment_date DESC")
    List<Treatment> findByAppointmentId(@Param("appointmentId") int appointmentId);

    // ✅ Find treatments by pet ID (through appointment)
    @Query("SELECT t FROM Treatment t WHERE t.appointment.pet.pet_id = :petId ORDER BY t.treatment_date DESC")
    List<Treatment> findByPetId(@Param("petId") int petId);

    // ✅ Find treatments requiring follow-up
    @Query("SELECT t FROM Treatment t WHERE t.follow_up_date IS NOT NULL " +
            "AND t.follow_up_date >= :startDate AND t.follow_up_date <= :endDate " +
            "ORDER BY t.follow_up_date ASC")
    List<Treatment> findUpcomingFollowUps(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    // ✅ Find treatments by date range
    @Query("SELECT t FROM Treatment t WHERE t.treatment_date >= :startDate " +
            "AND t.treatment_date <= :endDate ORDER BY t.treatment_date DESC")
    List<Treatment> findByDateRange(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    // ✅ Find all treatments ordered by date
    @Query("SELECT t FROM Treatment t ORDER BY t.treatment_date DESC")
    List<Treatment> findAllOrderedByDate();

    // ✅ Count treatments for a specific vet
    @Query("SELECT COUNT(t) FROM Treatment t WHERE t.appointment.vet.vet_id = :vetId")
    long countTreatmentsByVetId(@Param("vetId") int vetId);

    // ✅ Check if appointment already has treatment
    @Query("SELECT COUNT(t) FROM Treatment t WHERE t.appointment.appointment_id = :appointmentId")
    long countByAppointmentId(@Param("appointmentId") int appointmentId);
}