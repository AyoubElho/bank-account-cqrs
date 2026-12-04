package ma.enset.bank;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class AccountApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private MvcResult getAsync(String url) throws Exception {
        MvcResult result = mvc.perform(get(url)).andReturn();
        return mvc.perform(asyncDispatch(result)).andReturn();
    }

    @Test void completeLifecycleProjectsEventsAndRejectsInvalidCommands() throws Exception {
        String body = mvc.perform(post("/commands/accounts").contentType("application/json")
                        .content("{\"initialBalance\":100.00,\"currency\":\"MAD\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = json.readTree(body).get("id").asText();
        String command = "/commands/accounts/" + id;
        String statement = "/queries/accounts/" + id + "/statement";
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            MvcResult result = getAsync(statement);
            status().isOk().match(result);
            jsonPath("$.account.status").value("ACTIVE").match(result);
        });
        mvc.perform(post(command + "/credit").contentType("application/json").content("{\"amount\":25.50}"))
                .andExpect(status().isNoContent());
        mvc.perform(post(command + "/debit").contentType("application/json").content("{\"amount\":20.25}"))
                .andExpect(status().isNoContent());
        mvc.perform(post(command + "/debit").contentType("application/json").content("{\"amount\":999}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail", containsString("Insufficient")));
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            MvcResult result = getAsync(statement);
            jsonPath("$.account.balance").value("105.25").match(result);
            jsonPath("$.operations", hasSize(2)).match(result);
            jsonPath("$.operations[0].balanceAfter").value("125.50").match(result);
            jsonPath("$.operations[1].type").value("DEBIT").match(result);
        });
        mvc.perform(patch(command + "/status").contentType("application/json").content("{\"status\":\"SUSPENDED\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post(command + "/credit").contentType("application/json").content("{\"amount\":1}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch(command + "/status").contentType("application/json").content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isNoContent());
        jsonPath("$", not(empty())).match(getAsync("/queries/accounts"));
    }

    @Test void validatesRestRequests() throws Exception {
        for (String content : new String[]{"{}", "{\"initialBalance\":-1,\"currency\":\"MAD\"}",
                "{\"initialBalance\":1,\"currency\":\"ABC\"}", "{\"initialBalance\":1.001,\"currency\":\"MAD\"}", "broken"}) {
            mvc.perform(post("/commands/accounts").contentType("application/json").content(content))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test void returnsNotFoundForUnknownAccounts() throws Exception {
        status().isNotFound().match(getAsync("/queries/accounts/missing/statement"));
        mvc.perform(post("/commands/accounts/missing/debit").contentType("application/json").content("{\"amount\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test void preservesCentsInLargeBalances() throws Exception {
        String body = mvc.perform(post("/commands/accounts").contentType("application/json")
                        .content("{\"initialBalance\":\"99999999999999999.98\",\"currency\":\"MAD\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = json.readTree(body).get("id").asText();
        mvc.perform(post("/commands/accounts/" + id + "/credit").contentType("application/json").content("{\"amount\":\"0.01\"}"))
                .andExpect(status().isNoContent());
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                jsonPath("$.account.balance").value("99999999999999999.99")
                        .match(getAsync("/queries/accounts/" + id + "/statement")));
    }
}
