package gr.hua.dit.petCareAthens.core.repository;

import gr.hua.dit.petCareAthens.core.model.Person;
import gr.hua.dit.petCareAthens.core.model.Pet;
import gr.hua.dit.petCareAthens.core.model.PetType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PetRepository extends JpaRepository<Pet, Long> {

    Optional<Pet> findByIdAndOwner_id(Long id, Long ownerId);

    List<Pet> findAllByPetType(PetType petType);

    List<Pet> findAllByOwner_Id(Long ownerId);

    boolean existsByPetIdIgnoreCase(final String petId);
}
