package gr.hua.dit.petCareAthens.core.repository;

import gr.hua.dit.petCareAthens.core.model.Appointment;
import gr.hua.dit.petCareAthens.core.model.AppointmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Appointment e where e.id = :id")
    Optional<Appointment> lockById(@Param("id") long id);

    List<Appointment> findAllByOwnerId(Long ownerId);

    List<Appointment> findAllByVetId(Long vetId);

    List<Appointment> findAllByPetId(Long petId);

    List<Appointment> findByStatusAndQueuedAtBefore(final AppointmentStatus status, Instant before);

    @Query("""
        select a.id from Appointment a where a.status = :status
        and a.remindedAt is null and a.queuedAt < :before
    """)
    List<Long> pendingReminders(@Param("status") AppointmentStatus status,
                                @Param("before") Instant before);

    //TODO not ideal, might change it to: existsOverlappingAppointment
    boolean existsByOwnerIdAndVetIdAndPetIdAndStatusIn(final Long ownerId, final Long vetId, final Long petId, final Collection<AppointmentStatus> statuses);

    long countByOwnerIdAndStatusIn(final long ownerId, final Collection<AppointmentStatus> statuses);
}
