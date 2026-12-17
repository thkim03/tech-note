package kr.thkim.technote.controller;

import kr.thkim.technote.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public String handleNotFound(ResourceNotFoundException e, HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        return renderError(model, 404, "요청한 페이지를 찾을 수 없습니다", e.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public String handleAccessDenied(AccessDeniedException e, HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return renderError(model, 403, "접근 권한이 없습니다", e.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleMaxUploadSize(MaxUploadSizeExceededException e, HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
        return renderError(model, 413, "업로드 파일 용량을 초과했습니다",
                "이미지 파일은 파일당 최대 10MB, 전체 요청은 최대 15MB까지 업로드할 수 있습니다.");
    }

    @ExceptionHandler(MultipartException.class)
    public String handleMultipart(MultipartException e, HttpServletResponse response, Model model) {
        log.warn("멀티파트 업로드 요청 오류: {}", e.getMessage());
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return renderError(model, 400, "파일 업로드 요청이 올바르지 않습니다",
                "첨부 파일을 다시 확인한 뒤 시도해주세요.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String handleDataIntegrity(DataIntegrityViolationException e, HttpServletResponse response, Model model) {
        log.warn("데이터 무결성 제약 위반: {}", e.getMostSpecificCause().getMessage());
        response.setStatus(HttpServletResponse.SC_CONFLICT);
        return renderError(model, 409, "요청이 기존 데이터와 충돌했습니다",
                "이미 등록된 값이거나 다른 데이터에서 참조 중인 항목입니다. 입력 내용을 확인해주세요.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleTypeMismatch(MethodArgumentTypeMismatchException e, HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return renderError(model, 400, "잘못된 요청 형식입니다",
                "URL 경로 또는 파라미터 값을 다시 확인해주세요.");
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public String handleBadRequest(RuntimeException e, HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        return renderError(model, 400, "요청을 처리할 수 없습니다", e.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public String handleNoResourceFound(NoResourceFoundException e,
                                        HttpServletRequest request,
                                        HttpServletResponse response,
                                        Model model) {
        String uri = request.getRequestURI();
        if (uri != null && (uri.contains("/.well-known/") || uri.endsWith("/favicon.ico"))) {
            log.debug("브라우저 자동 요청 리소스 없음: {}", uri);
        } else {
            log.warn("존재하지 않는 리소스 요청: {}", uri);
        }
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        return renderError(model, 404, "페이지를 찾을 수 없습니다",
                "요청하신 주소가 잘못되었거나 존재하지 않는 리소스입니다.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public String handleMethodNotAllowed(HttpRequestMethodNotSupportedException e,
                                         HttpServletResponse response,
                                         Model model) {
        response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        return renderError(model, 405, "허용되지 않은 요청 방식입니다",
                "올바른 경로와 버튼으로 다시 요청해주세요.");
    }

    @ExceptionHandler(Exception.class)
    public String handleUnexpected(Exception e, HttpServletResponse response, Model model) {
        log.error("처리되지 않은 서버 예외", e);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        return renderError(model, 500, "서버 오류가 발생했습니다",
                "일시적인 오류로 요청을 처리하지 못했습니다. 잠시 후 다시 시도해주세요.");
    }

    private String renderError(Model model, int statusCode, String title, String message) {
        model.addAttribute("statusCode", statusCode);
        model.addAttribute("errorTitle", title);
        model.addAttribute("errorMessage", message);
        return "error/error";
    }
}
