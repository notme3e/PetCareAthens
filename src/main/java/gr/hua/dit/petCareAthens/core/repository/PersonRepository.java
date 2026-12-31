package gr.hua.dit.petCareAthens.core.repository;

import gr.hua.dit.petCareAthens.core.model.Person;
import gr.hua.dit.petCareAthens.core.model.PersonType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PersonRepository extends JpaRepository<Person, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Person e where e.id = :id")
    Optional<Person> lockById(@Param("id") long id);

    List<Person> findAllByPersonType(PersonType type);

    Optional<Person> findByEmailIgnoreCase(final String email);

    Optional<Person> findFirstByOrderByCreatedAtDesc();

    boolean existsByEmailIgnoreCase(final String email);

    boolean existsByPhone(final String phone);

    boolean existsByPersonIdIgnoreCase(final String personId);
}
