package com.maplerecap.web;

import com.maplerecap.source.CharacterNotFoundException;
import dev.spiralmoon.maplestory.api.common.MapleStoryApiErrorCode;
import dev.spiralmoon.maplestory.api.common.MapleStoryApiException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(CharacterNotFoundException.class)
    public ProblemDetail notFound(CharacterNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class, ConstraintViolationException.class})
    public ProblemDetail badRequest(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ProblemDetail missingHeader(MissingRequestHeaderException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getHeaderName() + " 헤더가 필요합니다.");
    }

    @ExceptionHandler(MapleStoryApiException.class)
    public ProblemDetail nexonError(MapleStoryApiException e) {
        MapleStoryApiErrorCode code = e.getErrorCode();
        log.warn("Nexon API error {}: {}", code, e.getMessage());
        HttpStatus status;
        String detail;
        if (code == MapleStoryApiErrorCode.OPENAPI00007) {
            status = HttpStatus.TOO_MANY_REQUESTS;
            detail = "넥슨 API 호출 한도를 넘었습니다. 잠시 후 다시 시도해 주세요.";
        } else if (code == MapleStoryApiErrorCode.OPENAPI00010 || code == MapleStoryApiErrorCode.OPENAPI00011) {
            status = HttpStatus.SERVICE_UNAVAILABLE;
            detail = "메이플스토리 또는 넥슨 API 점검 중입니다.";
        } else if (code == MapleStoryApiErrorCode.OPENAPI00005) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
            detail = "서버의 넥슨 API 키 설정이 올바르지 않습니다.";
        } else {
            status = HttpStatus.BAD_GATEWAY;
            detail = "넥슨 API 호출에 실패했습니다.";
        }
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("nexonErrorCode", code == null ? null : code.getCode());
        return problem;
    }
}
