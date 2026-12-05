package kr.ac.deu.lostfound;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Map<String, String>> business(ApiException error) { return result(error.status(), error.getMessage()); }

    @ExceptionHandler({MethodArgumentNotValidException.class, HandlerMethodValidationException.class,
            MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class, IllegalArgumentException.class})
    ResponseEntity<Map<String, String>> invalid(Exception error) {
        return result(HttpStatus.BAD_REQUEST, "입력 형식과 필수 항목, 날짜 범위를 확인해 주세요.");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Map<String, String>> database(DataAccessException error) {
        Throwable cause = error;
        while (cause != null) {
            if (cause instanceof SQLException sql) {
                int code = sql.getErrorCode();
                if (code >= 20000 && code <= 20999) {
                    String message = sql.getMessage();
                    int start = message.indexOf(':');
                    int end = message.indexOf('\n');
                    String safe = message.substring(start < 0 ? 0 : start + 1, end < 0 ? message.length() : end).trim();
                    return result(HttpStatus.CONFLICT, safe.isBlank() ? "현재 상태에서는 작업을 수행할 수 없습니다." : safe);
                }
                if (code == 1 || code == 2291 || code == 2292 || code == 2290 || code == 1400 || code == 12899) {
                    return result(HttpStatus.CONFLICT, "중복된 자료, 연결된 이력 또는 잘못된 참조·상태 값이 있습니다.");
                }
                if (code == 54 || code == 60 || code == 30006) {
                    return result(HttpStatus.CONFLICT, "다른 작업이 이 자료를 처리하고 있습니다. 잠시 후 다시 시도해 주세요.");
                }
                log.error("Oracle operation failed with code {}", code);
            }
            cause = cause.getCause();
        }
        return result(HttpStatus.INTERNAL_SERVER_ERROR, "데이터베이스 작업 중 오류가 발생했습니다. 관리자에게 문의해 주세요.");
    }

    private ResponseEntity<Map<String, String>> result(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
