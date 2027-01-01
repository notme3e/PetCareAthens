package gr.hua.dit.petCareAthens.core.port.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LookupAdapterTest {

    private final LookupAdapter lookupAdapter =
            new LookupAdapter(new ObjectMapper());

    @Test
    void shouldReturnTrueForAuthorizedVeterinarian() {
        assertTrue(
                lookupAdapter.isAuthorizedVeterinarian("VET001")
        );
    }

    @Test
    void shouldReturnFalseForUnauthorizedVeterinarian() {
        assertFalse(
                lookupAdapter.isAuthorizedVeterinarian("VET999")
        );
    }

    @Test
    void shouldReturnFalseForNullPersonId() {
        assertFalse(
                lookupAdapter.isAuthorizedVeterinarian(null)
        );
    }

    @Test
    void shouldReturnFalseForBlankPersonId() {
        assertFalse(
                lookupAdapter.isAuthorizedVeterinarian("")
        );
    }
}