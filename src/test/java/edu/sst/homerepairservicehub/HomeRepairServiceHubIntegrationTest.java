package edu.sst.homerepairservicehub;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HomeRepairServiceHubIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RepairRequestRepository repairRequestRepository;

    @Autowired
    private CustomerProfileRepository customerProfileRepository;

    @BeforeEach
    void cleanDb() {
        repairRequestRepository.deleteAll();
        customerProfileRepository.deleteAll();
    }

    @Test
    void customerProfileCrudAndPatchRules() throws Exception {
        long profileId = createProfile(
                "  Aarav Sharma  ",
                "aarav@example.com",
                "  South Bengaluru residential homes  ",
                List.of("plumbing", "  electrical  ")
        );

        // Trimmed values are persisted
        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.name").value("Aarav Sharma"))
                .andExpect(jsonPath("$.email").value("aarav@example.com"))
                .andExpect(jsonPath("$.serviceArea").value("South Bengaluru residential homes"))
                .andExpect(jsonPath("$.tags[0]").value("plumbing"))
                .andExpect(jsonPath("$.tags[1]").value("electrical"));

        // Empty PATCH is a valid no-op
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Aarav Sharma"))
                .andExpect(jsonPath("$.tags.length()").value(2));

        // PATCH with [] clears tags while preserving other fields
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Aarav Sharma"))
                .andExpect(jsonPath("$.email").value("aarav@example.com"))
                .andExpect(jsonPath("$.tags.length()").value(0));

        // PATCH with explicit null for required field is rejected (400) and leaves data unchanged
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": null, \"tags\": null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/profiles/" + profileId))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.tags").exists());

        mockMvc.perform(get("/api/profiles/{id}", profileId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Aarav Sharma"));

        // PUT full replacement (keeping own email in different case is allowed)
        String replacePayload = objectMapper.writeValueAsString(Map.of(
                "name", "Aarav S.",
                "email", "Aarav@Example.com",
                "serviceArea", "Indiranagar and Koramangala",
                "tags", List.of("plumbing")
        ));
        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replacePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Aarav S."))
                .andExpect(jsonPath("$.email").value("Aarav@Example.com"))
                .andExpect(jsonPath("$.tags[0]").value("plumbing"));
    }

    @Test
    void duplicateEmailReturns409AndLeavesStoredDataUnchanged() throws Exception {
        long p1 = createProfile("Meera Nair", "meera@example.com", "Whitefield area", List.of("plumbing"));
        long p2 = createProfile("Rohan Verma", "rohan@example.com", "HSR Layout area", List.of("hvac"));

        // Duplicate on POST (case-insensitive)
        String dupCreate = objectMapper.writeValueAsString(Map.of(
                "name", "Duplicate User",
                "email", "MEERA@example.com",
                "serviceArea", "Central city apartments",
                "tags", List.of("plumbing")
        ));
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dupCreate))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errors").isEmpty());

        // Duplicate on PATCH leaves p2 unchanged
        mockMvc.perform(patch("/api/profiles/{id}", p2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"meera@example.com\", \"name\": \"Should Not Save\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/profiles/{id}", p2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rohan Verma"))
                .andExpect(jsonPath("$.email").value("rohan@example.com"));

        assertThat(p1).isPositive();
    }

    @Test
    void validationErrorsOnPostPutPatchAndQueryParams() throws Exception {
        // Invalid POST profile: trimmed name too short, bad email, short serviceArea, blank tag
        String invalidProfile = objectMapper.writeValueAsString(Map.of(
                "name", "  A  ",
                "email", "not-an-email",
                "serviceArea", "  abc ",
                "tags", List.of("   ")
        ));
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidProfile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.serviceArea").exists());

        // Invalid POST listing: non-positive ownerId and >10 tags
        String invalidListing = objectMapper.writeValueAsString(Map.of(
                "title", "x",
                "description", "tiny",
                "tags", List.of("t1", "t2", "t3", "t4", "t5", "t6", "t7", "t8", "t9", "t10", "t11"),
                "ownerId", 0
        ));
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidListing))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.tags").exists())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        // Invalid path ID and paging parameters
        mockMvc.perform(get("/api/profiles/0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/listings/-5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());

        mockMvc.perform(get("/api/profiles").param("page", "-1").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").exists())
                .andExpect(jsonPath("$.errors.size").exists());

        // Missing or blank search tag
        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        mockMvc.perform(get("/api/listings/search").param("tag", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tag").exists());

        // Malformed JSON and wrong parameter type
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Broken JSON\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/profiles/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").exists());
    }

    @Test
    void allFivePaginatedRoutesDistinctTagSearchEmptyAndOutOfRange() throws Exception {
        // Empty collection -> first and last are both true, totalPages = 0
        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        long p1 = createProfile("Owner One", "one@example.com", "North zone houses", List.of("plumbing", "Plumbing"));
        long p2 = createProfile("Owner Two", "two@example.com", "South zone houses", List.of("electrical"));
        long p3 = createProfile("Owner Three", "three@example.com", "East zone houses", List.of("plumbing", "carpentry"));

        long l1 = createListing("Fix sink pipe", "Water leaks from kitchen U-bend pipe", List.of("plumbing", "Plumbing"), p1);
        long l2 = createListing("Replace bathroom tap", "Tap handle is loose and dripping", List.of("plumbing"), p1);
        long l3 = createListing("Repair wall socket", "Bedroom socket sparks when plugged in", List.of("electrical"), p2);
        long l4 = createListing("Unclog balcony drain", "Rainwater pools near balcony outlet", List.of("plumbing"), p3);

        // 1. GET /api/profiles paginated ascending by ID
        mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(p1))
                .andExpect(jsonPath("$.content[1].id").value(p2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // Out-of-range page -> 200 with empty content and accurate totals
        mockMvc.perform(get("/api/profiles").param("page", "5").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // 2. GET /api/profiles/search?tag=plumbing (distinct count = 2 even though p1 has plumbing twice)
        mockMvc.perform(get("/api/profiles/search").param("tag", "plumbing").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(p1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // 3. GET /api/listings paginated ascending by ID
        mockMvc.perform(get("/api/listings").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(l3))
                .andExpect(jsonPath("$.content[1].id").value(l4))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // 4. GET /api/listings/search?tag=plumbing (distinct count = 3: l1, l2, l4)
        mockMvc.perform(get("/api/listings/search").param("tag", "plumbing").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(l1))
                .andExpect(jsonPath("$.content[1].id").value(l2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // 5. GET /api/listings/by-owner/{ownerId}
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", p1).param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(l1))
                .andExpect(jsonPath("$.content[1].id").value(l2))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        // Listing PATCH and PUT
        mockMvc.perform(patch("/api/listings/{id}", l1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\": [], \"title\": \"Fix kitchen U-bend\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Fix kitchen U-bend"))
                .andExpect(jsonPath("$.tags.length()").value(0))
                .andExpect(jsonPath("$.ownerId").value(p1));

        String replaceListing = objectMapper.writeValueAsString(Map.of(
                "title", "Replace entire sink pipe",
                "description", "Need full PVC pipe replacement under kitchen sink",
                "tags", List.of("plumbing", "urgent"),
                "ownerId", p2
        ));
        mockMvc.perform(put("/api/listings/{id}", l1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(replaceListing))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Replace entire sink pipe"))
                .andExpect(jsonPath("$.ownerId").value(p2));
    }

    @Test
    void missingResourcesReturn404AndHttpErrorsPreserveStatus() throws Exception {
        mockMvc.perform(get("/api/profiles/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(get("/api/listings/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // Valid owner ID that does not exist must return 404, not 200 empty
        mockMvc.perform(get("/api/listings/by-owner/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // Creating a listing for a missing owner returns 404
        String missingOwnerListing = objectMapper.writeValueAsString(Map.of(
                "title", "Fix front door lock",
                "description", "Deadbolt is jammed and needs alignment",
                "tags", List.of("locksmith"),
                "ownerId", 99999
        ));
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(missingOwnerListing))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // 405 Method Not Allowed preserved
        mockMvc.perform(delete("/api/profiles/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        // 415 Unsupported Media Type preserved
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    private long createProfile(String name, String email, String serviceArea, List<String> tags) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "name", name,
                "email", email,
                "serviceArea", serviceArea,
                "tags", tags
        ));
        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private long createListing(String title, String description, List<String> tags, long ownerId) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "title", title,
                "description", description,
                "tags", tags,
                "ownerId", ownerId
        ));
        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}
