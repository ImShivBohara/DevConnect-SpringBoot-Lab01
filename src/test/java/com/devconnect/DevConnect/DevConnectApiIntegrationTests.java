package com.devconnect.DevConnect;

import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class DevConnectApiIntegrationTests {

    private static final Pattern ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");
    private static final Pattern CREATED_AT_PATTERN = Pattern.compile("\"createdAt\"\\s*:\\s*\"([^\"]+)\"");

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private SkillRepository skillRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        projectRepository.deleteAll();
        developerRepository.deleteAll();
        skillRepository.deleteAll();
    }

    @Test
    void developerModuleEndToEndFlow() throws Exception {
        // 1. Create developer
        String createPayload = """
                {
                  "name": "Alice Johnson",
                  "email": "alice@example.com",
                  "phoneNumber": "+919876543210",
                  "bio": "Backend Java developer",
                  "city": "Bengaluru",
                  "yearsOfExperience": 3.5,
                  "gitHubUrl": "alice-dev",
                  "linkedInUrl": "https://linkedin.com/in/alice-dev",
                  "skills": ["Java", "Spring Boot"]
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Alice Johnson"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.phoneNumber").value("+919876543210"))
                .andExpect(jsonPath("$.city").value("Bengaluru"))
                .andExpect(jsonPath("$.skills", contains("Java", "Spring Boot")))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andExpect(jsonPath("$.ownedProjects").doesNotExist())
                .andExpect(jsonPath("$.enrolledProjects").doesNotExist())
                .andReturn();

        Long aliceId = extractLongField(createResult.getResponse().getContentAsString(), ID_PATTERN);
        String originalCreatedAt = extractStringField(createResult.getResponse().getContentAsString(), CREATED_AT_PATTERN);

        // 2. Retrieve by ID
        mockMvc.perform(get("/api/v1/developers/{id}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(aliceId))
                .andExpect(jsonPath("$.email").value("alice@example.com"));

        // 3. List all
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(aliceId));

        // 4. PUT full update (preserves id and createdAt, replaces skills)
        String putPayload = """
                {
                  "name": "Alice J. Updated",
                  "email": "alice.updated@example.com",
                  "phoneNumber": "+919876543211",
                  "bio": "Senior Spring Boot engineer",
                  "city": "Pune",
                  "yearsOfExperience": 5.0,
                  "gitHubUrl": "https://github.com/alice-updated",
                  "linkedInUrl": "https://linkedin.com/in/alice-updated",
                  "skills": ["Java", "PostgreSQL"]
                }
                """;

        mockMvc.perform(put("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(aliceId))
                .andExpect(jsonPath("$.name").value("Alice J. Updated"))
                .andExpect(jsonPath("$.city").value("Pune"))
                .andExpect(jsonPath("$.skills", contains("Java", "PostgreSQL")))
                .andExpect(jsonPath("$.createdAt").value(originalCreatedAt));

        // 5 & 6. PATCH partial update (explicit nulls and omitted fields stay unchanged)
        String patchPayload = """
                {
                  "bio": "Principal Spring Engineer",
                  "name": null,
                  "city": null
                }
                """;

        mockMvc.perform(patch("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(aliceId))
                .andExpect(jsonPath("$.bio").value("Principal Spring Engineer"))
                .andExpect(jsonPath("$.name").value("Alice J. Updated"))
                .andExpect(jsonPath("$.city").value("Pune"))
                .andExpect(jsonPath("$.email").value("alice.updated@example.com"))
                .andExpect(jsonPath("$.skills", contains("Java", "PostgreSQL")))
                .andExpect(jsonPath("$.createdAt").value(originalCreatedAt));

        // 7. Search with matching skill (case-insensitive)
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "postgresql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(aliceId));

        // 8. Search with nonmatching skill
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Cobol"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 9. Unknown ID
        mockMvc.perform(get("/api/v1/developers/{id}", 99999L))
                .andExpect(status().isNotFound());

        // 10. Duplicate/conflict cases
        String duplicateEmailPayload = """
                {
                  "name": "Bob Smith",
                  "email": "alice.updated@example.com",
                  "phoneNumber": "+919999999999",
                  "bio": "Another dev",
                  "yearsOfExperience": 2.0
                }
                """;

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateEmailPayload))
                .andExpect(status().isConflict());
    }

    @Test
    void projectModuleEndToEndFlow() throws Exception {
        Long ownerId = createDeveloper("Owner Dev", "owner@example.com", "+919111111111", "[\"Java\", \"Spring Boot\"]");
        Long memberId = createDeveloper("Member Dev", "member@example.com", "+919222222222", "[\"React\", \"TypeScript\"]");
        Long idleDevId = createDeveloper("Idle Dev", "idle@example.com", "+919333333333", "[\"Go\"]");

        // 1. Create project
        String createProjectPayload = """
                {
                  "title": "DevConnect Portal",
                  "description": "Developer collaboration platform",
                  "status": "OPEN",
                  "ownerId": %d,
                  "members": [
                    { "developerId": %d, "memberRole": "CONTRIBUTOR" }
                  ]
                }
                """.formatted(ownerId, memberId);

        MvcResult createResult = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("DevConnect Portal"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.ownerId").value(ownerId))
                .andExpect(jsonPath("$.ownerName").value("Owner Dev"))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].developerId").value(memberId))
                .andExpect(jsonPath("$.members[0].memberRole").value("CONTRIBUTOR"))
                .andExpect(jsonPath("$.owner").doesNotExist())
                .andReturn();

        Long projectId = extractLongField(createResult.getResponse().getContentAsString(), ID_PATTERN);
        String originalCreatedAt = extractStringField(createResult.getResponse().getContentAsString(), CREATED_AT_PATTERN);

        // 2. Retrieve by ID
        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId))
                .andExpect(jsonPath("$.title").value("DevConnect Portal"));

        // 3. List all
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 4. PUT full update
        String putProjectPayload = """
                {
                  "title": "DevConnect Portal v2",
                  "description": "Updated platform scope",
                  "status": "IN_PROGRESS",
                  "ownerId": %d,
                  "members": [
                    { "developerId": %d, "memberRole": "ADMIN" }
                  ]
                }
                """.formatted(ownerId, memberId);

        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putProjectPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId))
                .andExpect(jsonPath("$.title").value("DevConnect Portal v2"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.members[0].memberRole").value("ADMIN"))
                .andExpect(jsonPath("$.createdAt").value(originalCreatedAt));

        // 5 & 6. PATCH partial update (untouched and null fields remain unchanged)
        String patchProjectPayload = """
                {
                  "status": "COMPLETED",
                  "title": null,
                  "description": null
                }
                """;

        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchProjectPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.title").value("DevConnect Portal v2"))
                .andExpect(jsonPath("$.description").value("Updated platform scope"))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.createdAt").value(originalCreatedAt));

        // 7. Search with matching skill (owner skill & member skill)
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "spring boot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "react"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        // 8. Search with nonmatching skill
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Haskell"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 9. Unknown project ID
        mockMvc.perform(get("/api/v1/projects/{id}", 99999L))
                .andExpect(status().isNotFound());

        // 10. Duplicate/conflict cases (same owner + same title)
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "DevConnect Portal v2",
                                  "description": "Duplicate title for same owner",
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isConflict());

        // Duplicate member in project members
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Another Project",
                                  "description": "Has duplicate members",
                                  "ownerId": %d,
                                  "members": [
                                    { "developerId": %d, "memberRole": "CONTRIBUTOR" },
                                    { "developerId": %d, "memberRole": "MENTOR" }
                                  ]
                                }
                                """.formatted(ownerId, memberId, memberId)))
                .andExpect(status().isConflict());

        // 11. Retrieve projects by developer ID (owner, member, and developer with zero projects)
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", idleDevId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 12. Unknown developer ID
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", 99999L))
                .andExpect(status().isNotFound());
    }

    private Long createDeveloper(String name, String email, String phone, String skillsJson) throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Test bio",
                  "yearsOfExperience": 2.0,
                  "skills": %s
                }
                """.formatted(name, email, phone, skillsJson);

        MvcResult result = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        return extractLongField(result.getResponse().getContentAsString(), ID_PATTERN);
    }

    private Long extractLongField(String json, Pattern pattern) {
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            throw new IllegalStateException("Pattern " + pattern + " not found in JSON: " + json);
        }
        return Long.parseLong(matcher.group(1));
    }

    private String extractStringField(String json, Pattern pattern) {
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            throw new IllegalStateException("Pattern " + pattern + " not found in JSON: " + json);
        }
        return matcher.group(1);
    }
}
