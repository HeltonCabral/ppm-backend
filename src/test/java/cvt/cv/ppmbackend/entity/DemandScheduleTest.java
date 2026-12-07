package cvt.cv.ppmbackend.entity;

import cvt.cv.ppmbackend.enums.DemandComplexity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class DemandScheduleTest {

    @Test
    void monthsUntilRoundsUpAndInvertsTheBackendDerivation() {
        assertThat(Demand.monthsUntil(LocalDate.of(2027, 3, 1), LocalDate.of(2027, 12, 30))).isEqualTo(10);
        assertThat(Demand.monthsUntil(LocalDate.of(2027, 11, 30), LocalDate.of(2027, 12, 30))).isEqualTo(1);
        assertThat(Demand.monthsUntil(LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 31))).isEqualTo(1);
        assertThat(Demand.monthsUntil(LocalDate.of(2027, 1, 31), LocalDate.of(2027, 7, 31))).isEqualTo(6);
        assertThat(Demand.monthsUntil(LocalDate.of(2027, 12, 1), LocalDate.of(2027, 3, 1))).isNull();
        assertThat(Demand.monthsUntil(null, LocalDate.of(2027, 3, 1))).isNull();
    }

    @Test
    void requestedStartMakesTheDurationTheWindowAndClearingItRestoresTheLevel() {
        Demand demand = new Demand();
        demand.setComplexity(DemandComplexity.LOW);
        demand.setComplexityDurationMonths(1);
        demand.setEstimatedDurationMonths(1);
        demand.setDesiredDate(LocalDate.of(2027, 12, 30));
        demand.setRequestedStartDate(LocalDate.of(2027, 3, 1));

        demand.syncSchedule();
        assertThat(demand.getEstimatedDurationMonths()).isEqualTo(10);
        assertThat(demand.getPlannedStartDate()).isEqualTo(LocalDate.of(2027, 3, 1));

        demand.setRequestedStartDate(null);
        demand.setPlannedStartDate(demand.resolvePlannedStartDate(demand.levelDurationMonths()));
        demand.syncSchedule();
        assertThat(demand.getEstimatedDurationMonths()).isEqualTo(1);
        assertThat(demand.getPlannedStartDate()).isEqualTo(LocalDate.of(2027, 11, 30));
    }

    @Test
    void legacyRowKeepsItsLevelDurationBeforeTakingTheWindow() {
        Demand demand = new Demand();
        demand.setComplexity(DemandComplexity.LOW);
        demand.setEstimatedDurationMonths(1);
        demand.setDesiredDate(LocalDate.of(2027, 12, 30));
        demand.setRequestedStartDate(LocalDate.of(2027, 3, 1));

        demand.syncSchedule();
        assertThat(demand.getComplexityDurationMonths()).isEqualTo(1);
        assertThat(demand.getEstimatedDurationMonths()).isEqualTo(10);
    }
}
