package gr.hua.dit.petCareAthens.core.port.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import gr.hua.dit.petCareAthens.core.port.LookupPort;
import gr.hua.dit.petCareAthens.core.port.dto.VeterinarianDirectoryDto;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class LookupAdapter implements LookupPort {

    private final Set<String> authorizedVeterinarians;

    public LookupAdapter(ObjectMapper objectMapper) {

        try (InputStream inputStream =
                     new ClassPathResource("veterinarians.json").getInputStream()) {

            VeterinarianDirectoryDto directory =
                    objectMapper.readValue(
                            inputStream,
                            VeterinarianDirectoryDto.class
                    );

            this.authorizedVeterinarians =
                    directory.veterinarians().stream()
                            .collect(Collectors.toUnmodifiableSet());

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not load veterinarian directory", e
            );
        }
    }

    @Override
    public boolean isAuthorizedVeterinarian(String personId) {

        if (personId == null || personId.isBlank()) {
            return false;
        }

        return authorizedVeterinarians.contains(personId.trim());
    }
}