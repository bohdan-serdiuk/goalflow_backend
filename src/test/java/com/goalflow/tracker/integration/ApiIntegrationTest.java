package com.goalflow.tracker.integration;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "JWT_SECRET=test-access-secret-that-is-at-least-32-characters-long",
        "JWT_REFRESH_SECRET=test-refresh-secret-that-is-at-least-32-chars-long",
        "DB_PASSWORD=unused-testcontainers-provides-the-connection"
})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    private static final AtomicInteger COUNTER = new AtomicInteger();
    private static final String PASSWORD = "Secret123";

    @Autowired
    private MockMvc mockMvc;

    //helpers

    private record Account(String token, String email) {
    }

    private Account register() throws Exception {
        int n = COUNTER.incrementAndGet();
        String email = "user" + n + "@example.com";
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"username\":\"user_" + n
                                + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return new Account(JsonPath.read(result.getResponse().getContentAsString(), "$.data.accessToken"), email);
    }

    private MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, Account account) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + account.token());
    }

    private MvcResult send(MockHttpServletRequestBuilder request, Account account, String json) throws Exception {
        MockHttpServletRequestBuilder builder = withToken(request, account);
        if (json != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(builder).andReturn();
    }

    private long idOf(MvcResult result) throws Exception {
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
        return id.longValue();
    }

    private long createGoal(Account account, String extraJson) throws Exception {
        MvcResult result = send(post("/api/v1/goals"), account, "{\"title\":\"Learn Java\"" + extraJson + "}");
        org.junit.jupiter.api.Assertions.assertEquals(201, result.getResponse().getStatus());
        return idOf(result);
    }

    private long createTask(Account account, long goalId, String type, String extraJson) throws Exception {
        MvcResult result = send(post("/api/v1/tasks"), account,
                "{\"goalId\":" + goalId + ",\"title\":\"Task\",\"taskType\":\"" + type + "\"" + extraJson + "}");
        org.junit.jupiter.api.Assertions.assertEquals(201, result.getResponse().getStatus());
        return idOf(result);
    }

    //authentication

    @Test
    void protectedEndpointsRejectRequestsWithoutAToken() throws Exception {
        mockMvc.perform(get("/api/v1/goals"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void invalidTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/goals").header(HttpHeaders.AUTHORIZATION, "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Недійсний або прострочений токен"));
    }

    @Test
    void validBearerTokenIsAcceptedEvenWhenTheCookieIsBroken() throws Exception {
        Account account = register();

        mockMvc.perform(withToken(get("/api/v1/goals"), account).cookie(new Cookie("access_token", "stale.or.broken")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/goals").cookie(new Cookie("access_token", "stale.or.broken")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerReturnsAccessTokenSetsHttpOnlyCookiesAndNeverExposesSecrets() throws Exception {
        int n = COUNTER.incrementAndGet();
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"cookie" + n + "@example.com\",\"username\":\"cookie_" + n
                                + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.email").value("cookie" + n + "@example.com"))
                .andExpect(jsonPath("$.data.user.password").doesNotExist())
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(containsString("access_token="))))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(containsString("refresh_token="))))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        not(hasItem(not(containsString("HttpOnly"))))));
    }

    @Test
    void duplicateEmailAndWeakPasswordAreRejected() throws Exception {
        Account existing = register();

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + existing.email().toUpperCase()
                                + "\",\"username\":\"someone_else\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Ця електронна пошта вже зайнята"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"weak@example.com\",\"username\":\"weak_user\",\"password\":\"password\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors", hasItem("Пароль має містити щонайменше одну велику латинську літеру")))
                .andExpect(jsonPath("$.errors", hasItem("Пароль має містити щонайменше одну цифру")));
    }

    @Test
    void loginWithWrongPasswordIsUnauthorizedAndMeReturnsTheProfile() throws Exception {
        Account account = register();

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + account.email() + "\",\"password\":\"Wrong1234\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Невірна електронна пошта або пароль"));

        mockMvc.perform(withToken(get("/api/v1/auth/me"), account))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(account.email()))
                .andExpect(jsonPath("$.data.password").doesNotExist());
    }

    @Test
    void refreshEndpointIssuesNewTokensOnlyForAValidRefreshCookie() throws Exception {
        Account account = register();
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + account.email() + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        String refreshToken = null;
        for (String header : login.getResponse().getHeaders(HttpHeaders.SET_COOKIE)) {
            Matcher matcher = Pattern.compile("refresh_token=([^;]+)").matcher(header);
            if (matcher.find()) {
                refreshToken = matcher.group(1);
            }
        }

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", refreshToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

        mockMvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", account.token())))
                .andExpect(status().isUnauthorized());
    }

    //ownership

    @Test
    void userCannotReadChangeOrDeleteAnotherUsersResources() throws Exception {
        Account owner = register();
        Account intruder = register();

        long goalId = createGoal(owner, "");
        long taskId = createTask(owner, goalId, "numeric", ",\"targetValue\":10");
        MvcResult note = send(post("/api/v1/notes"), owner, "{\"goalId\":" + goalId + ",\"title\":\"Secret\"}");
        long noteId = idOf(note);

        mockMvc.perform(withToken(get("/api/v1/goals/" + goalId), intruder)).andExpect(status().isNotFound());
        mockMvc.perform(withToken(patch("/api/v1/goals/" + goalId), intruder)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Hacked\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(withToken(delete("/api/v1/goals/" + goalId), intruder)).andExpect(status().isNotFound());

        mockMvc.perform(withToken(get("/api/v1/tasks/" + taskId), intruder)).andExpect(status().isNotFound());
        mockMvc.perform(withToken(get("/api/v1/tasks/" + taskId + "/progress"), intruder))
                .andExpect(status().isNotFound());
        mockMvc.perform(withToken(delete("/api/v1/tasks/" + taskId), intruder)).andExpect(status().isNotFound());

        mockMvc.perform(withToken(post("/api/v1/tasks"), intruder).contentType(MediaType.APPLICATION_JSON)
                .content("{\"goalId\":" + goalId + ",\"title\":\"x\",\"taskType\":\"boolean\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(withToken(post("/api/v1/notes"), intruder).contentType(MediaType.APPLICATION_JSON)
                .content("{\"goalId\":" + goalId + ",\"title\":\"x\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(withToken(post("/api/v1/progress"), intruder).contentType(MediaType.APPLICATION_JSON)
                .content("{\"taskId\":" + taskId + ",\"value\":1}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(withToken(patch("/api/v1/notes/" + noteId), intruder)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Hacked\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(withToken(delete("/api/v1/notes/" + noteId), intruder)).andExpect(status().isNotFound());

        mockMvc.perform(withToken(get("/api/v1/goals"), intruder)).andExpect(jsonPath("$.data", hasSize(0)));
        mockMvc.perform(withToken(get("/api/v1/tasks"), intruder)).andExpect(jsonPath("$.data", hasSize(0)));
        mockMvc.perform(withToken(get("/api/v1/notes"), intruder)).andExpect(jsonPath("$.data", hasSize(0)));
        mockMvc.perform(withToken(get("/api/v1/notes?goalId=" + goalId), intruder))
                .andExpect(jsonPath("$.data", hasSize(0)));

        mockMvc.perform(withToken(get("/api/v1/goals/" + goalId), owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Learn Java"));
    }

    //CRUD

    @Test
    void goalDetailContainsTasksNotesAndTaskCount() throws Exception {
        Account account = register();
        long goalId = createGoal(account, ",\"description\":\"  Plan  \",\"targetDate\":\"2030-01-31\"");
        createTask(account, goalId, "boolean", "");
        createTask(account, goalId, "timer", ",\"weight\":3,\"targetValue\":60");
        send(post("/api/v1/notes"), account, "{\"goalId\":" + goalId + ",\"title\":\"Idea\",\"content\":\"text\"}");

        mockMvc.perform(withToken(get("/api/v1/goals/" + goalId), account))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.description").value("Plan"))
                .andExpect(jsonPath("$.data.targetDate").value("2030-01-31"))
                .andExpect(jsonPath("$.data.isCompleted").value(false))
                .andExpect(jsonPath("$.data._count.tasks").value(2))
                .andExpect(jsonPath("$.data.tasks", hasSize(2)))
                .andExpect(jsonPath("$.data.tasks[0].taskType").value("boolean"))
                .andExpect(jsonPath("$.data.tasks[0].weight").value(1))
                .andExpect(jsonPath("$.data.tasks[1].taskType").value("timer"))
                .andExpect(jsonPath("$.data.tasks[1].weight").value(3))
                .andExpect(jsonPath("$.data.notes", hasSize(1)));

        mockMvc.perform(withToken(get("/api/v1/goals"), account))
                .andExpect(jsonPath("$.data[0].notes").doesNotExist())
                .andExpect(jsonPath("$.data[0]._count.tasks").value(2));
    }

    @Test
    void patchChangesOnlySentFieldsAndNullClearsOptionalOnes() throws Exception {
        Account account = register();
        long goalId = createGoal(account, ",\"targetDate\":\"2030-01-31\",\"description\":\"keep me\"");

        mockMvc.perform(withToken(patch("/api/v1/goals/" + goalId), account)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"isCompleted\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isCompleted").value(true))
                .andExpect(jsonPath("$.data.title").value("Learn Java"))
                .andExpect(jsonPath("$.data.targetDate").value("2030-01-31"))
                .andExpect(jsonPath("$.data.description").value("keep me"));

        mockMvc.perform(withToken(patch("/api/v1/goals/" + goalId), account)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"targetDate\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.targetDate").isEmpty())
                .andExpect(jsonPath("$.data.description").value("keep me"));
    }

    @Test
    void invalidTaskInputIsRejectedWith400() throws Exception {
        Account account = register();
        long goalId = createGoal(account, "");

        mockMvc.perform(withToken(post("/api/v1/tasks"), account).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalId\":" + goalId + ",\"title\":\"x\",\"taskType\":\"weekly\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(withToken(post("/api/v1/tasks"), account).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalId\":" + goalId + ",\"title\":\"x\",\"taskType\":\"boolean\",\"weight\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Вага має бути додатним цілим числом"));
        mockMvc.perform(withToken(post("/api/v1/tasks"), account).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goalId\":" + goalId + ",\"title\":\"  \",\"taskType\":\"boolean\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Назва обов’язкова"));
    }

    @Test
    void deletingAGoalRemovesItsTasksProgressAndNotes() throws Exception {
        Account account = register();
        long goalId = createGoal(account, "");
        long taskId = createTask(account, goalId, "boolean", "");
        send(post("/api/v1/progress"), account, "{\"taskId\":" + taskId + ",\"isCompleted\":true}");
        send(post("/api/v1/notes"), account, "{\"goalId\":" + goalId + ",\"title\":\"n\"}");

        mockMvc.perform(withToken(delete("/api/v1/goals/" + goalId), account)).andExpect(status().isOk());

        mockMvc.perform(withToken(get("/api/v1/tasks/" + taskId), account)).andExpect(status().isNotFound());
        mockMvc.perform(withToken(get("/api/v1/notes"), account)).andExpect(jsonPath("$.data", hasSize(0)));
        mockMvc.perform(withToken(get("/api/v1/analytics/heatmap"), account))
                .andExpect(jsonPath("$.data[?(@.count > 0)]", hasSize(0)));
    }

    @Test
    void tasksAndNotesCanBeFilteredByGoal() throws Exception {
        Account account = register();
        long goalA = createGoal(account, "");
        long goalB = createGoal(account, "");
        createTask(account, goalA, "boolean", "");
        createTask(account, goalB, "boolean", "");
        createTask(account, goalB, "numeric", ",\"targetValue\":5");
        send(post("/api/v1/notes"), account, "{\"goalId\":" + goalB + ",\"title\":\"n\"}");

        mockMvc.perform(withToken(get("/api/v1/tasks"), account)).andExpect(jsonPath("$.data", hasSize(3)));
        mockMvc.perform(withToken(get("/api/v1/tasks?goalId=" + goalB), account))
                .andExpect(jsonPath("$.data", hasSize(2)));
        mockMvc.perform(withToken(get("/api/v1/notes?goalId=" + goalA), account))
                .andExpect(jsonPath("$.data", hasSize(0)));
        mockMvc.perform(withToken(get("/api/v1/notes?goalId=" + goalB), account))
                .andExpect(jsonPath("$.data", hasSize(1)));
    }

    //daily progress

    @Test
    void secondProgressUpdateOnTheSameDayUpdatesTheExistingEntry() throws Exception {
        Account account = register();
        long goalId = createGoal(account, "");
        long taskId = createTask(account, goalId, "numeric", ",\"targetValue\":10");

        MvcResult first = send(post("/api/v1/progress"), account, "{\"taskId\":" + taskId + ",\"value\":3}");
        MvcResult second = send(post("/api/v1/progress"), account, "{\"taskId\":" + taskId + ",\"value\":7}");
        MvcResult third = send(post("/api/v1/progress"), account, "{\"taskId\":" + taskId + ",\"isCompleted\":true}");

        org.junit.jupiter.api.Assertions.assertEquals(200, first.getResponse().getStatus());
        long entryId = idOf(first);
        org.junit.jupiter.api.Assertions.assertEquals(entryId, idOf(second));
        org.junit.jupiter.api.Assertions.assertEquals(entryId, idOf(third));

        mockMvc.perform(withToken(get("/api/v1/tasks/" + taskId + "/progress"), account))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].value").value(7.0))
                .andExpect(jsonPath("$.data[0].isCompleted").value(true));

        mockMvc.perform(withToken(get("/api/v1/goals/" + goalId), account))
                .andExpect(jsonPath("$.data.tasks[0].progressEntries", hasSize(1)))
                .andExpect(jsonPath("$.data.tasks[0].progressEntries[0].value").value(7.0));
    }

    @Test
    void concurrentProgressUpdatesNeverCreateDuplicateEntries() throws Exception {
        Account account = register();
        long goalId = createGoal(account, "");
        long taskId = createTask(account, goalId, "numeric", ",\"targetValue\":100");

        List<Thread> threads = new java.util.ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            final int value = i;
            Thread thread = new Thread(() -> {
                try {
                    send(post("/api/v1/progress"), account, "{\"taskId\":" + taskId + ",\"value\":" + value + "}");
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });
            threads.add(thread);
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join();
        }

        mockMvc.perform(withToken(get("/api/v1/tasks/" + taskId + "/progress"), account))
                .andExpect(jsonPath("$.data", hasSize(1)));
    }

    //analytics

    @Test
    void analyticsReflectGoalsTasksAndProgress() throws Exception {
        Account account = register();
        long goalA = createGoal(account, "");
        long goalB = createGoal(account, ",\"targetDate\":\"2020-01-01\"");
        long boolTask = createTask(account, goalA, "boolean", "");
        createTask(account, goalA, "numeric", ",\"targetValue\":10");
        createTask(account, goalB, "timer", ",\"targetValue\":60");
        send(post("/api/v1/progress"), account, "{\"taskId\":" + boolTask + ",\"isCompleted\":true}");

        mockMvc.perform(withToken(get("/api/v1/analytics/summary"), account))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalGoals").value(2))
                .andExpect(jsonPath("$.data.activeGoals").value(2))
                .andExpect(jsonPath("$.data.completedGoals").value(0))
                .andExpect(jsonPath("$.data.overdueGoals").value(1))
                .andExpect(jsonPath("$.data.totalTasks").value(3))
                .andExpect(jsonPath("$.data.completedTasks").value(1))
                .andExpect(jsonPath("$.data.completionRate").value(0));

        mockMvc.perform(withToken(patch("/api/v1/goals/" + goalA), account)
                .contentType(MediaType.APPLICATION_JSON).content("{\"isCompleted\":true}"));
        mockMvc.perform(withToken(get("/api/v1/analytics/summary"), account))
                .andExpect(jsonPath("$.data.completedGoals").value(1))
                .andExpect(jsonPath("$.data.completionRate").value(50));

        mockMvc.perform(withToken(get("/api/v1/analytics/task-distribution"), account))
                .andExpect(jsonPath("$.data.boolean").value(1))
                .andExpect(jsonPath("$.data.numeric").value(1))
                .andExpect(jsonPath("$.data.timer").value(1));

        mockMvc.perform(withToken(get("/api/v1/analytics/goal-progress"), account))
                .andExpect(jsonPath("$.data", hasSize(5)))
                .andExpect(jsonPath("$.data[0].count").value(1))
                .andExpect(jsonPath("$.data[4].count").value(1));

        mockMvc.perform(withToken(get("/api/v1/analytics/weekly-activity"), account))
                .andExpect(jsonPath("$.data", hasSize(7)))
                .andExpect(jsonPath("$.data[0].day").value("Mon"))
                .andExpect(jsonPath("$.data[6].day").value("Sun"));

        mockMvc.perform(withToken(get("/api/v1/analytics/heatmap"), account))
                .andExpect(jsonPath("$.data", hasSize(365)))
                .andExpect(jsonPath("$.data[364].count").value(1));

        mockMvc.perform(withToken(get("/api/v1/analytics/history"), account))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].type").value("task_completed"))
                .andExpect(jsonPath("$.data[0].taskType").value("boolean"));
    }
}
