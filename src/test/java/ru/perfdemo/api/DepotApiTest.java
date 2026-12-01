package ru.perfdemo.api;

import io.jmix.core.DataManager;
import io.jmix.core.security.SystemAuthenticator;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import ru.perfdemo.entity.Repair;
import ru.perfdemo.entity.RepairStatus;
import ru.perfdemo.registry.OwnerRegistryClient;
import ru.perfdemo.service.WagonSummaryService;
import ru.perfdemo.test_support.DepotTestData;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * REST API проходит через настоящие цепочки фильтров безопасности: HTTP Basic, пользователи из базы.
 */
@SpringBootTest
@ActiveProfiles("test")
class DepotApiTest {

    @Autowired
    WebApplicationContext context;
    @Autowired
    @Qualifier("springSecurityFilterChain")
    Filter springSecurityFilterChain;
    @Autowired
    DataManager dataManager;
    @Autowired
    SystemAuthenticator systemAuthenticator;
    @Autowired
    WagonSummaryService wagonSummaryService;
    @MockitoBean
    OwnerRegistryClient ownerRegistryClient;

    MockMvc mockMvc;
    DepotTestData data;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(springSecurityFilterChain).build();
        data = systemAuthenticator.withSystem(() -> new DepotTestData(dataManager).create());
    }

    @AfterEach
    void tearDown() {
        wagonSummaryService.evict(data.wagon.getNumber());
        systemAuthenticator.runWithSystem(data::cleanup);
    }

    @Test
    void masterGetsWagonSummary() throws Exception {
        mockMvc.perform(get("/api/wagons/{number}/summary", data.wagon.getNumber())
                        .header(HttpHeaders.AUTHORIZATION, basic("master", "master")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.wagonNumber").value(data.wagon.getNumber()))
                .andExpect(jsonPath("$.repairCount").value(1))
                .andExpect(jsonPath("$.byKind[0].kind").value("DEPOT"));
    }

    @Test
    void unknownWagonIsNotFound() throws Exception {
        mockMvc.perform(get("/api/wagons/00000000/summary")
                        .header(HttpHeaders.AUTHORIZATION, basic("master", "master")))
                .andExpect(status().isNotFound());
    }

    @Test
    void requestWithoutCredentialsIsRejected() throws Exception {
        mockMvc.perform(get("/api/wagons/{number}/summary", data.wagon.getNumber()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/wagons/{number}/summary", data.wagon.getNumber())
                        .header(HttpHeaders.AUTHORIZATION, basic("master", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void masterClosesRepairOnceAndGetsConflictSecondTime() throws Exception {
        mockMvc.perform(post("/api/repairs/{act}/close", data.repair.getActNumber())
                        .header(HttpHeaders.AUTHORIZATION, basic("master", "master")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actNumber").value(data.repair.getActNumber()))
                .andExpect(jsonPath("$.registryNotified").value(true));

        Repair repair = systemAuthenticator.withSystem(
                () -> dataManager.load(Repair.class).id(data.repair.getId()).one());
        assertThat(repair.getStatus()).isEqualTo(RepairStatus.CLOSED);

        mockMvc.perform(post("/api/repairs/{act}/close", data.repair.getActNumber())
                        .header(HttpHeaders.AUTHORIZATION, basic("master", "master")))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/repairs/NO-SUCH-ACT/close")
                        .header(HttpHeaders.AUTHORIZATION, basic("master", "master")))
                .andExpect(status().isNotFound());
    }

    private static String basic(String username, String password) {
        return "Basic " + Base64.getEncoder()
                .encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
    }
}
