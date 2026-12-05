package kr.ac.deu.lostfound;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DatabaseInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);
    private final JdbcTemplate jdbc;

    public DatabaseInitializer(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Integer sentinel = jdbc.queryForObject("SELECT COUNT(*) FROM USER_TABLES WHERE TABLE_NAME='APP_SCHEMA_VERSION'", Integer.class);
        if (sentinel != null && sentinel > 0) {
            Integer version = jdbc.queryForObject("SELECT COUNT(*) FROM APP_SCHEMA_VERSION WHERE version_no=1", Integer.class);
            if (version == null || version != 1) {
                throw new IllegalStateException("DB 초기화 완료 표시가 없습니다. 자동 변경을 중지했습니다. 설치 로그를 확인해 주세요.");
            }
            validateDatabase();
            log.info("Oracle schema version 1 verified; existing data preserved.");
            return;
        }
        Integer tableCount = jdbc.queryForObject("SELECT COUNT(*) FROM USER_TABLES", Integer.class);
        if (tableCount != null && tableCount != 0) {
            throw new IllegalStateException("기존 테이블이 있는 스키마입니다. 전용 빈 Oracle 사용자 계정을 지정해 주세요.");
        }
        for (String name : new String[]{"schema.sql", "procedures.sql", "triggers.sql", "seed.sql"}) {
            String script = new ClassPathResource("db/" + name).getContentAsString(StandardCharsets.UTF_8);
            for (String chunk : script.split("(?m)^\\s*/\\s*$")) {
                String statement = chunk.trim();
                if (statement.isBlank() || statement.replaceAll("(?m)--[^\\r\\n]*", "").isBlank()) continue;
                String withoutComments = statement.replaceAll("(?m)--[^\\r\\n]*", "").trim();
                boolean plsql = withoutComments.matches("(?is)^(CREATE\\s+(OR\\s+REPLACE\\s+)?(PROCEDURE|FUNCTION|TRIGGER|PACKAGE|TYPE)|DECLARE\\b|BEGIN\\b).*");
                if (!plsql && statement.endsWith(";")) statement = statement.substring(0, statement.length() - 1);
                jdbc.execute(statement);
            }
            log.info("Installed Oracle resource db/{}", name);
        }
        validateDatabase();
        jdbc.update("INSERT INTO APP_SCHEMA_VERSION(version_no,installed_at) VALUES(1,SYSTIMESTAMP)");
        log.info("Oracle schema version 1 initialized successfully.");
    }

    private void validateDatabase() {
        Integer errors = jdbc.queryForObject("SELECT COUNT(*) FROM USER_ERRORS WHERE attribute='ERROR'", Integer.class);
        Integer invalid = jdbc.queryForObject("SELECT COUNT(*) FROM USER_OBJECTS WHERE status='INVALID'", Integer.class);
        if ((errors != null && errors > 0) || (invalid != null && invalid > 0)) {
            throw new IllegalStateException("Oracle 저장 프로시저 또는 트리거의 컴파일 오류가 있습니다. USER_ERRORS를 확인해 주세요.");
        }
    }
}
