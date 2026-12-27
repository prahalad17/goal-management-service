package com.lifetrack.gms;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import com.lifetrack.gms.enums.PlanStatus;
import com.lifetrack.gms.repository.PlanRepository;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.flyway.enabled=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "alice")
class GoalManagementApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlanRepository plans;

    @BeforeEach
    void clearDomainRows() {
        jdbc.execute("delete from plan_goal_memberships");
        jdbc.execute("delete from actions");
        jdbc.execute("delete from phases");
        jdbc.execute("delete from plans");
        jdbc.execute("delete from goals");
    }

    @Test
    void goalsCanExistWithoutPlansAndPlanReplacementDoesNotChangeGoalOrActionLifecycle() throws Exception {
        String goalId = createGoal("Become a strong swimmer");
        mvc.perform(get("/api/v1/goals/{goalId}/plans", goalId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));

        String firstPlanId = createPlan(goalId, "Initial training");
        String secondPlanId = createPlan(goalId, "Revised training");
        mvc.perform(post("/api/v1/goals/{goalId}/plans/{planId}/activate", goalId, firstPlanId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        String actionId = createAction(firstPlanId, "Complete a relaxed lap");
        mvc.perform(patch("/api/v1/actions/{actionId}/status", actionId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        mvc.perform(get("/api/v1/plans/{planId}", firstPlanId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));

        mvc.perform(post("/api/v1/goals/{goalId}/plans/{planId}/activate", goalId, secondPlanId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));

        mvc.perform(get("/api/v1/goals/{goalId}", goalId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));
        mvc.perform(patch("/api/v1/goals/{goalId}/status", goalId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACHIEVED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACHIEVED"));
        mvc.perform(get("/api/v1/plans/{planId}", firstPlanId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUPERSEDED"));
        mvc.perform(get("/api/v1/goals/{goalId}/plans", goalId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void concurrentActivationsLeaveExactlyOneActivePlan() throws Exception {
        String goalId = createGoal("Concurrent activation goal");
        String firstPlanId = createPlan(goalId, "First approach");
        String secondPlanId = createPlan(goalId, "Second approach");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> activateWhenReleased(goalId, firstPlanId, ready, start));
            var second = pool.submit(() -> activateWhenReleased(goalId, secondPlanId, ready, start));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(first.get(15, TimeUnit.SECONDS)).isEqualTo(200);
            assertThat(second.get(15, TimeUnit.SECONDS)).isEqualTo(200);
        } finally {
            pool.shutdownNow();
        }

        var statuses = plans.findAllByGoalIdAndUserId(UUID.fromString(goalId), "alice")
                .stream().map(plan -> plan.getStatus()).toList();
        assertThat(statuses).containsExactlyInAnyOrder(PlanStatus.ACTIVE, PlanStatus.SUPERSEDED);
    }

    @Test
    void membershipsReuseGoalsRejectDuplicatesAndCyclesAndDoNotCascadeIntoGoals() throws Exception {
        String parent = createGoal("Parent outcome");
        String child = createGoal("Reusable child outcome");
        String anotherParent = createGoal("Another outcome");
        String parentPlan = createPlan(parent, "First approach");
        String secondParentPlan = createPlan(anotherParent, "Second approach");
        String childPlan = createPlan(child, "Child approach");

        String membershipId = createMembership(parentPlan, child);
        mvc.perform(post("/api/v1/plans/{planId}/memberships", parentPlan)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"childGoalId\":\"" + child + "\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/plans/{planId}/memberships", secondParentPlan)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"childGoalId\":\"" + child + "\"}"))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/plans/{planId}/memberships", childPlan)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"childGoalId\":\"" + parent + "\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/v1/plans/{planId}", parentPlan)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/goals/{goalId}", child)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/memberships/{membershipId}", membershipId)).andExpect(status().isNotFound());
    }

    @Test
    void phaseAssignmentIsPlanSpecificAndPhaseDeletionClearsMembershipAssignment() throws Exception {
        String parent = createGoal("Parent");
        String child = createGoal("Child");
        String plan = createPlan(parent, "Approach");
        String otherPlan = createPlan(parent, "Other approach");
        String phase = createPhase(plan, "Prepare", 1);
        String otherPhase = createPhase(otherPlan, "Execute", 2);
        String membership = createMembership(plan, child);

        mvc.perform(put("/api/v1/memberships/{membershipId}", membership)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayOrder\":3,\"phaseId\":\"" + phase + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.phaseId").value(phase));
        mvc.perform(put("/api/v1/memberships/{membershipId}", membership)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayOrder\":3,\"phaseId\":\"" + otherPhase + "\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/phases/{phaseId}", phase)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/memberships/{membershipId}", membership))
                .andExpect(status().isOk()).andExpect(jsonPath("$.phaseId").doesNotExist());
    }

    @Test
    void nestedAndDirectReadsAreScopedToTheAuthenticatedOwner() throws Exception {
        String goal = createGoal("Private goal");
        String plan = createPlan(goal, "Private plan");
        String bobGoal = createGoal("Bob's goal", asUser("bob"));
        mvc.perform(get("/api/v1/goals/{goalId}", goal).with(asUser("bob")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/goals/{goalId}/plans", goal).with(asUser("bob"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Foreign plan\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/plans/{planId}", plan).with(asUser("bob")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/plans/{planId}/memberships", plan)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"childGoalId\":\"" + bobGoal + "\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void allResourcesAllowExplicitUpdatesWithoutInferringParentState() throws Exception {
        String goal = createGoal("Original goal");
        String plan = createPlan(goal, "Original plan");
        String phase = createPhase(plan, "Original phase", 1);
        String action = createAction(plan, "Original action");

        mvc.perform(put("/api/v1/goals/{goalId}", goal).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated goal\",\"description\":\"Details\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Updated goal"));
        mvc.perform(put("/api/v1/plans/{planId}", plan).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated plan\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Updated plan"));
        mvc.perform(patch("/api/v1/plans/{planId}/status", plan).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/phases/{phaseId}", phase).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated phase\",\"displayOrder\":4}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.displayOrder").value(4));
        mvc.perform(put("/api/v1/actions/{actionId}", action).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Updated action\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Updated action"));
        mvc.perform(patch("/api/v1/actions/{actionId}/status", action).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ON_HOLD\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ON_HOLD"));
        mvc.perform(get("/api/v1/goals/{goalId}", goal))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void referencedGoalsCannotBeDeletedUntilMembershipIsRemoved() throws Exception {
        String parent = createGoal("Parent");
        String child = createGoal("Child");
        String plan = createPlan(parent, "Plan");
        String membership = createMembership(plan, child);

        mvc.perform(delete("/api/v1/goals/{goalId}", child)).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/v1/memberships/{membershipId}", membership)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/goals/{goalId}", child)).andExpect(status().isNoContent());
    }

    private String createGoal(String name) throws Exception {
        return createGoal(name, null);
    }

    private String createGoal(String name, RequestPostProcessor principal) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/goals").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}").with(principal == null ? asUser("alice") : principal))
                .andExpect(status().isCreated()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    private String createPlan(String goalId, String name) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/goals/{goalId}/plans", goalId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    private String createMembership(String planId, String childGoalId) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/plans/{planId}/memberships", planId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"childGoalId\":\"" + childGoalId + "\"}"))
                .andExpect(status().isCreated()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    private String createPhase(String planId, String name, int order) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/plans/{planId}/phases", planId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"displayOrder\":" + order + "}"))
                .andExpect(status().isCreated()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    private String createAction(String planId, String name) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/plans/{planId}/actions", planId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated()).andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    private RequestPostProcessor asUser(String username) {
        return SecurityMockMvcRequestPostProcessors.user(username);
    }

    private int activateWhenReleased(String goalId, String planId, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Activation start was not released");
        return mvc.perform(post("/api/v1/goals/{goalId}/plans/{planId}/activate", goalId, planId)
                        .with(asUser("alice")))
                .andReturn().getResponse().getStatus();
    }
}
