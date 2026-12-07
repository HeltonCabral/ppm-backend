package cvt.cv.ppmbackend.config;

import cvt.cv.ppmbackend.entity.Demand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Demandas com complexidade calculada antes de existir {@code complexity_duration_months}
 * guardavam em {@code estimated_duration_months} a duração do nível de complexidade. Copia-a
 * para a coluna nova e, quando há data de início indicada, põe em {@code estimated_duration_months}
 * a duração real (meses dessa data até à data objetivo). Corre uma só vez por demanda (só as que
 * ainda não têm a coluna nova) e não mexe em {@code updated_at}. Uma falha não impede o arranque.
 */
@Component
public class DemandDurationBackfill implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemandDurationBackfill.class);

    private final DataSource dataSource;

    public DemandDurationBackfill(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            List<Map<String, Object>> rows = jdbc.queryForList(
                    "SELECT id, requested_start_date, desired_date, estimated_duration_months FROM demands "
                            + "WHERE complexity IS NOT NULL AND complexity_duration_months IS NULL "
                            + "AND estimated_duration_months IS NOT NULL");
            int updated = 0;
            for (Map<String, Object> row : rows) {
                Integer levelMonths = ((Number) row.get("estimated_duration_months")).intValue();
                Integer window = Demand.monthsUntil(toDate(row.get("requested_start_date")), toDate(row.get("desired_date")));
                Integer months = window != null ? window : levelMonths;
                updated += jdbc.update(
                        "UPDATE demands SET complexity_duration_months = ?, estimated_duration_months = ? WHERE id = ?",
                        levelMonths, months, row.get("id"));
                if (!Objects.equals(months, levelMonths)) {
                    log.debug("Demanda {}: duração {} → {} meses", row.get("id"), levelMonths, months);
                }
            }
            if (updated > 0) {
                log.info("Duração estimada atualizada em {} demandas", updated);
            }
        } catch (Exception e) {
            log.warn("Não foi possível atualizar a duração estimada das demandas: {}", e.getMessage());
        }
    }

    private static LocalDate toDate(Object value) {
        if (value instanceof LocalDate date) return date;
        if (value instanceof Date date) return date.toLocalDate();
        if (value instanceof java.util.Date date) return new Date(date.getTime()).toLocalDate();
        return value == null ? null : LocalDate.parse(value.toString().substring(0, 10));
    }
}
