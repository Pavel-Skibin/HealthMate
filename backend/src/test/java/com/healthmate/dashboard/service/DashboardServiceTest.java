package com.healthmate.dashboard.service;

import com.healthmate.medications.entity.Drug;
import com.healthmate.medications.entity.IntakeLog;
import com.healthmate.medications.entity.UserMedication;
import com.healthmate.medications.repository.DrugRepository;
import com.healthmate.medications.repository.IntakeLogRepository;
import com.healthmate.medications.repository.UserMedicationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private IntakeLogRepository intakeLogRepository;

    @Mock
    private UserMedicationRepository userMedicationRepository;

    @Mock
    private DrugRepository drugRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void shouldBuildAdherenceSummaryForActiveMedications() {
        UUID userId = UUID.randomUUID();
        UUID medicationAId = UUID.randomUUID();
        UUID medicationBId = UUID.randomUUID();
        UUID drugId = UUID.randomUUID();

        UserMedication medicationA = UserMedication.builder()
            .id(medicationAId)
            .userId(userId)
            .customName("Morning pill")
            .doseAmount(new BigDecimal("1.0"))
            .doseUnit("tab")
            .isActive(true)
            .build();

        UserMedication medicationB = UserMedication.builder()
            .id(medicationBId)
            .userId(userId)
            .drugId(drugId)
            .doseAmount(new BigDecimal("200"))
            .doseUnit("mg")
            .isActive(true)
            .build();

        Drug drug = Drug.builder()
            .id(drugId)
            .tradeName("Ibuprofen")
            .build();

        LocalDate from = LocalDate.of(2024, 3, 1);
        LocalDate to = LocalDate.of(2024, 3, 2);
        ZoneId zone = ZoneId.systemDefault();

        IntakeLog logA1 = IntakeLog.builder()
            .userMedicationId(medicationAId)
            .scheduledAt(LocalDateTime.of(2024, 3, 1, 9, 0).atZone(zone).toInstant())
            .status("taken")
            .takenAt(LocalDateTime.of(2024, 3, 1, 9, 5).atZone(zone).toInstant())
            .build();

        IntakeLog logA2 = IntakeLog.builder()
            .userMedicationId(medicationAId)
            .scheduledAt(LocalDateTime.of(2024, 3, 2, 9, 0).atZone(zone).toInstant())
            .status("pending")
            .build();

        IntakeLog logB1 = IntakeLog.builder()
            .userMedicationId(medicationBId)
            .scheduledAt(LocalDateTime.of(2024, 3, 1, 21, 0).atZone(zone).toInstant())
            .status("taken")
            .takenAt(LocalDateTime.of(2024, 3, 1, 21, 1).atZone(zone).toInstant())
            .build();

        IntakeLog logB2 = IntakeLog.builder()
            .userMedicationId(medicationBId)
            .scheduledAt(LocalDateTime.of(2024, 3, 2, 21, 0).atZone(zone).toInstant())
            .status("taken")
            .takenAt(LocalDateTime.of(2024, 3, 2, 21, 2).atZone(zone).toInstant())
            .build();

        when(userMedicationRepository.findByUserIdAndIsActive(userId, true))
            .thenReturn(List.of(medicationA, medicationB));
        when(intakeLogRepository.findByUserMedicationIdInAndScheduledAtGreaterThanEqualAndScheduledAtLessThan(anyList(), any(Instant.class), any(Instant.class)))
            .thenReturn(List.of(logA1, logA2, logB1, logB2));
        when(drugRepository.findAllById(List.of(drugId))).thenReturn(List.of(drug));

        DashboardSummaryResponse summary = dashboardService.getSummary(userId, from, to);

        ArgumentCaptor<Instant> fromCaptor = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Instant> toCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(intakeLogRepository).findByUserMedicationIdInAndScheduledAtGreaterThanEqualAndScheduledAtLessThan(
            argThat(ids -> ids.containsAll(List.of(medicationAId, medicationBId)) && ids.size() == 2),
            fromCaptor.capture(),
            toCaptor.capture()
        );

        assertThat(fromCaptor.getValue()).isEqualTo(from.atStartOfDay(zone).toInstant());
        assertThat(toCaptor.getValue()).isEqualTo(to.plusDays(1).atStartOfDay(zone).toInstant());

        assertThat(summary.getPeriod().getFrom()).isEqualTo(from);
        assertThat(summary.getPeriod().getTo()).isEqualTo(to);
        assertThat(summary.getAdherence()).hasSize(2);

        DashboardSummaryResponse.AdherenceDTO morningPill = summary.getAdherence().stream()
            .filter(item -> item.getMedicationId().equals(medicationAId.toString()))
            .findFirst()
            .orElseThrow();

        assertThat(morningPill.getTradeName()).isEqualTo("Morning pill");
        assertThat(morningPill.getTotalScheduled()).isEqualTo(2);
        assertThat(morningPill.getTotalTaken()).isEqualTo(1);
        assertThat(morningPill.getAdherencePercent()).isEqualTo(50.0);
        assertThat(morningPill.getMissedDates()).containsExactly("2024-03-02");

        DashboardSummaryResponse.AdherenceDTO ibuprofen = summary.getAdherence().stream()
            .filter(item -> item.getMedicationId().equals(medicationBId.toString()))
            .findFirst()
            .orElseThrow();

        assertThat(ibuprofen.getTradeName()).isEqualTo("Ibuprofen");
        assertThat(ibuprofen.getTotalScheduled()).isEqualTo(2);
        assertThat(ibuprofen.getTotalTaken()).isEqualTo(2);
        assertThat(ibuprofen.getAdherencePercent()).isEqualTo(100.0);
        assertThat(ibuprofen.getMissedDates()).isEmpty();

        assertThat(summary.getInsights()).isNotEmpty();
        assertThat(summary.getInsights().get(0)).contains("Overall adherence");
    }

    @Test
    void shouldReturnEmptySummaryWhenNoActiveMedications() {
        UUID userId = UUID.randomUUID();
        LocalDate from = LocalDate.of(2024, 3, 1);
        LocalDate to = LocalDate.of(2024, 3, 7);

        when(userMedicationRepository.findByUserIdAndIsActive(userId, true)).thenReturn(List.of());

        DashboardSummaryResponse summary = dashboardService.getSummary(userId, from, to);

        assertThat(summary.getAdherence()).isEmpty();
        assertThat(summary.getInsights()).containsExactly("No active medications for selected period.");
    }

    @Test
    void shouldFailWhenPeriodIsInvalid() {
        UUID userId = UUID.randomUUID();

        assertThatThrownBy(() -> dashboardService.getSummary(userId, LocalDate.of(2024, 3, 8), LocalDate.of(2024, 3, 1)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("'to' date");
    }
}
