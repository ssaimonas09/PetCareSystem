package coursework.petcareapi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import coursework.petcareapi.availability.Availability;
import coursework.petcareapi.repositories.IdAllocator;
import coursework.petcaresystem.security.PasswordUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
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

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private IdAllocator ids;

    @MockitoSpyBean
    private Availability availability;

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

    @Test
    void onlyOneClientCanBookTheSameSingleCapacitySlotConcurrently() throws Exception {
        LocalDate day = LocalDate.now().plusDays(2);
        String time = "10:00";
        LocalDateTime start = day.atTime(10, 0);
        int companyId = ids.next("Company");
        int employeeId = ids.next("User");
        int serviceId = ids.next("Service");
        BookingClient first = new BookingClient(ids.next("User"), ids.next("Pet"), "booking-first-" + employeeId);
        BookingClient second = new BookingClient(ids.next("User"), ids.next("Pet"), "booking-second-" + employeeId);
        String password = "BookingFixture123!";

        try {
            insertBookingSlot(companyId, employeeId, serviceId, day);
            String passwordHash = PasswordUtil.hash(password);
            insertBookingClient(first, passwordHash);
            insertBookingClient(second, passwordHash);
            String firstToken = login(first.username(), password);
            String secondToken = login(second.username(), password);

            // Hold a successful capacity check open so an unlocked request can read the same free slot.
            CountDownLatch successfulChecks = new CountDownLatch(2);
            doAnswer(call -> {
                boolean available = (boolean) call.callRealMethod();
                if (available) {
                    successfulChecks.countDown();
                    successfulChecks.await(2, SECONDS);
                }
                return available;
            }).when(availability).isAvailable(any(), any(), eq(start), eq(0));

            CyclicBarrier startTogether = new CyclicBarrier(2);
            try (var requests = Executors.newFixedThreadPool(2)) {
                var firstBooking = requests.submit(() -> {
                    startTogether.await(10, SECONDS);
                    return book(firstToken, first.petId(), serviceId, employeeId, day, time);
                });
                var secondBooking = requests.submit(() -> {
                    startTogether.await(10, SECONDS);
                    return book(secondToken, second.petId(), serviceId, employeeId, day, time);
                });

                var firstResponse = firstBooking.get(15, SECONDS).getResponse();
                var secondResponse = secondBooking.get(15, SECONDS).getResponse();
                int created = HttpStatus.CREATED.value();
                assertThat(List.of(firstResponse.getStatus(), secondResponse.getStatus()),
                        containsInAnyOrder(created, HttpStatus.CONFLICT.value()));

                boolean firstWon = firstResponse.getStatus() == created;
                var accepted = firstWon ? firstResponse : secondResponse;
                var rejected = firstWon ? secondResponse : firstResponse;
                JsonNode reservation = objectMapper.readTree(accepted.getContentAsString());
                assertEquals((firstWon ? first : second).id(), reservation.get("clientId").asInt());
                assertThat(rejected.getContentAsString(), containsString("No available capacity at this time."));
                assertEquals(List.of(reservation.get("id").asInt()), jdbc.queryForList("""
                        SELECT id FROM Reservation WHERE employee_id = ? AND date = ? AND time = ?
                        """, Integer.class, employeeId, day.toString(), time));
            }
        } finally {
            jdbc.update("DELETE FROM Reservation WHERE employee_id = ?", employeeId);
            jdbc.update("DELETE FROM WorkSchedule WHERE employee_id = ?", employeeId);
            jdbc.update("DELETE FROM Service WHERE id = ?", serviceId);
            jdbc.update("DELETE FROM Pet WHERE id IN (?, ?)", first.petId(), second.petId());
            jdbc.update("DELETE FROM User WHERE id IN (?, ?, ?)", employeeId, first.id(), second.id());
            jdbc.update("DELETE FROM Company WHERE id = ?", companyId);
        }
    }

    private void insertBookingSlot(int companyId, int employeeId, int serviceId, LocalDate day) {
        jdbc.update("INSERT INTO Company (id, active, name) VALUES (?, 1, 'Booking test company')", companyId);
        jdbc.update("""
                INSERT INTO User (DTYPE, id, blocked, firstName, lastName, role, username, passwordHash, active, company_id)
                VALUES ('Employee', ?, 0, 'Booking', 'Employee', 'EMPLOYEE', ?, 'sign-in disabled', 1, ?)
                """, employeeId, "booking-employee-" + employeeId, companyId);
        jdbc.update("""
                INSERT INTO Service (id, active, name, durationMinutes, price, company_id)
                VALUES (?, 1, 'Booking test walk', 30, 12.50, ?)
                """, serviceId, companyId);
        jdbc.update("INSERT INTO Service_User (Service_id, employees_id) VALUES (?, ?)", serviceId, employeeId);
        jdbc.update("""
                INSERT INTO WorkSchedule (id, employee_id, dayOfWeek, workDate, startTime, endTime, capacity)
                VALUES (?, ?, ?, ?, '09:00:00', '11:00:00', 1)
                """, ids.next("WorkSchedule"), employeeId, day.getDayOfWeek().getValue(), day);
    }

    private void insertBookingClient(BookingClient client, String passwordHash) {
        jdbc.update("""
                INSERT INTO User (DTYPE, id, blocked, firstName, lastName, role, username, passwordHash)
                VALUES ('Client', ?, 0, 'Booking', 'Client', 'CLIENT', ?, ?)
                """, client.id(), client.username(), passwordHash);
        jdbc.update("INSERT INTO Pet (id, name, owner_id) VALUES (?, 'Booking test dog', ?)", client.petId(), client.id());
    }

    private MvcResult book(String token, int petId, int serviceId, int employeeId, LocalDate day, String time) throws Exception {
        return mockMvc.perform(post("/api/reservations")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "date", day.toString(), "time", time, "petId", petId,
                                "serviceId", serviceId, "employeeId", employeeId))))
                .andReturn();
    }

    private record BookingClient(int id, int petId, String username) {}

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
