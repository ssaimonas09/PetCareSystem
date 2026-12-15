package coursework.petcareapi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PetCareApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthEndpointIsPublicAndReturnsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UP")));
    }

    @Test
    void protectedEndpointRejectsMissingOrInvalidBearerToken() throws Exception {
        mockMvc.perform(get("/api/services"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/services").header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginFiltersAndSortingWorkEndToEndAndLogoutRevokesToken() throws Exception {
        String token = login("lab2_darbuotojas_01", "klientas");
        try {
            // /api/auth/me
            mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username", is("lab2_darbuotojas_01")))
                    .andExpect(jsonPath("$.role", is("EMPLOYEE")));

            // /api/companies list, city filter, radius filter, and validation
            mockMvc.perform(get("/api/companies").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", is(not(empty()))))
                    .andExpect(jsonPath("$[0].name", not(blankOrNullString())));

            mockMvc.perform(get("/api/companies")
                            .param("city", "Vilnius")
                            .param("latitude", "54.6872")
                            .param("longitude", "25.2797")
                            .param("radiusKm", "25")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].city", everyItem(containsStringIgnoringCase("Vilnius"))));

            mockMvc.perform(get("/api/companies")
                            .param("radiusKm", "10")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest());

            // /api/services filters, rating/popularity/distance sorting, and validation
            mockMvc.perform(get("/api/services")
                            .param("sort", "rating")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", is(not(empty()))));

            mockMvc.perform(get("/api/services")
                            .param("sort", "popularity")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", is(not(empty()))));

            mockMvc.perform(get("/api/services")
                            .param("latitude", "54.6872")
                            .param("longitude", "25.2797")
                            .param("radiusKm", "15")
                            .param("sort", "distance")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].distanceKm", everyItem(lessThanOrEqualTo(15.0))));

            mockMvc.perform(get("/api/services")
                            .param("minPrice", "50")
                            .param("maxPrice", "10")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest());

            mockMvc.perform(get("/api/services")
                            .param("sort", "distance")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest());

            // /api/reservations returns employee's reservations cleanly
            mockMvc.perform(get("/api/reservations").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());
        } finally {
            mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                    .andExpect(status().is2xxSuccessful());
        }

        // Token must be rejected immediately after logout
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clientCanUploadViewAndDeleteOwnPetPhoto() throws Exception {
        String token = login("klientas", "klientas");
        try {
            MvcResult petsRes = mockMvc.perform(get("/api/pets").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", is(not(empty()))))
                    .andReturn();
            int petId = objectMapper.readTree(petsRes.getResponse().getContentAsString()).get(0).get("id").asInt();

            byte[] tinyPng = new byte[]{
                    (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                    0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
                    0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01,
                    0x08, 0x02, 0x00, 0x00, 0x00, (byte) 0x90, 0x77, 0x53, (byte) 0xDE
            };
            org.springframework.mock.web.MockMultipartFile photo =
                    new org.springframework.mock.web.MockMultipartFile("file", "dog.png", "image/png", tinyPng);

            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .multipart("/api/pets/" + petId + "/photo")
                            .file(photo)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.photoUrl", startsWith("/api/pets/" + petId + "/photo")));

            mockMvc.perform(get("/api/pets/" + petId + "/photo").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.IMAGE_PNG));

            mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                            .delete("/api/pets/" + petId + "/photo")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.photoUrl").doesNotExist());
        } finally {
            mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
                    .andExpect(status().is2xxSuccessful());
        }
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("token").asText();
    }
}
