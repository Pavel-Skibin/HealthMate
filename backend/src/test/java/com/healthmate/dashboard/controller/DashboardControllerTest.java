package com.healthmate.dashboard.controller;

import com.healthmate.dashboard.service.DashboardService;
import com.healthmate.dashboard.service.DashboardSummaryResponse;
import com.healthmate.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DashboardController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DashboardService dashboardService;

    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(userId.toString(), null)
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldReturnDashboardSummary() throws Exception {
        LocalDate from = LocalDate.of(2024, 3, 1);
        LocalDate to = LocalDate.of(2024, 3, 7);

        DashboardSummaryResponse response = DashboardSummaryResponse.builder()
            .period(new DashboardSummaryResponse.PeriodDTO(from, to))
            .adherence(List.of(new DashboardSummaryResponse.AdherenceDTO(
                UUID.randomUUID().toString(),
                "Ibuprofen",
                7,
                6,
                85.71,
                List.of("2024-03-03")
            )))
            .insights(List.of("Overall adherence: 85.71%"))
            .build();

        when(dashboardService.getSummary(eq(userId), eq(from), eq(to))).thenReturn(response);

        mockMvc.perform(get("/api/dashboard/summary")
                .param("from", "2024-03-01")
                .param("to", "2024-03-07"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.period.from").value("2024-03-01"))
            .andExpect(jsonPath("$.period.to").value("2024-03-07"))
            .andExpect(jsonPath("$.adherence[0].tradeName").value("Ibuprofen"))
            .andExpect(jsonPath("$.adherence[0].totalScheduled").value(7))
            .andExpect(jsonPath("$.adherence[0].totalTaken").value(6))
            .andExpect(jsonPath("$.insights[0]").value("Overall adherence: 85.71%"));

        verify(dashboardService).getSummary(eq(userId), eq(from), eq(to));
    }

    @Test
    void shouldReturnBadRequestWhenServiceRejectsPeriod() throws Exception {
        LocalDate from = LocalDate.of(2024, 3, 8);
        LocalDate to = LocalDate.of(2024, 3, 1);

        when(dashboardService.getSummary(eq(userId), eq(from), eq(to)))
            .thenThrow(new IllegalArgumentException("'to' date must be greater than or equal to 'from' date"));

        mockMvc.perform(get("/api/dashboard/summary")
                .param("from", "2024-03-08")
                .param("to", "2024-03-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.message").value("'to' date must be greater than or equal to 'from' date"));
    }

    @Test
    void shouldReturnBadRequestWhenQueryParamMissing() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")
                .param("from", "2024-03-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.message").value("Missing required parameter: to"));

        verifyNoInteractions(dashboardService);
    }

    @Test
    void shouldReturnBadRequestWhenFromDateHasInvalidFormat() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")
                .param("from", "invalid-date")
                .param("to", "2024-03-07"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.message").value("Invalid value for parameter: from"));

        verifyNoInteractions(dashboardService);
    }

    @Test
    void shouldReturnBadRequestWhenToDateHasInvalidFormat() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")
                .param("from", "2024-03-01")
                .param("to", "2024/03/07"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.message").value("Invalid value for parameter: to"));

        verifyNoInteractions(dashboardService);
    }
}