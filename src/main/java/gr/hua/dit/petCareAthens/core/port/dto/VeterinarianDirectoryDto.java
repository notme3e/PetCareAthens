package gr.hua.dit.petCareAthens.core.port.dto;

import java.util.List;

public record VeterinarianDirectoryDto(
        List<String> veterinarians
) {}