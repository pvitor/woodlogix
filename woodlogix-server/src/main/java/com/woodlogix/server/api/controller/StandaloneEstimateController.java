package com.woodlogix.server.api.controller;

import com.woodlogix.application.standalone.StandaloneEstimateExpiredException;
import com.woodlogix.application.standalone.StandaloneEstimateManagement;
import com.woodlogix.application.standalone.StandaloneEstimateNotFoundException;
import com.woodlogix.application.standalone.StandaloneEstimateReferenceNotFoundException;
import com.woodlogix.core.model.StandaloneEstimateId;
import com.woodlogix.server.api.dto.ApiErrorResponse;
import com.woodlogix.server.api.dto.StandaloneEstimateRequest;
import com.woodlogix.server.api.dto.StandaloneEstimateResponse;
import com.woodlogix.server.api.mapper.StandaloneEstimateMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@ConditionalOnBean(StandaloneEstimateManagement.class)
@RequestMapping(
        path = "/api/v1/standalone-estimates",
        produces = MediaType.APPLICATION_JSON_VALUE)
public class StandaloneEstimateController {
    private final StandaloneEstimateManagement management;
    private final StandaloneEstimateMapper mapper;

    public StandaloneEstimateController(
            StandaloneEstimateManagement management,
            StandaloneEstimateMapper mapper) {
        this.management = management;
        this.mapper = mapper;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> create(
            @RequestBody(required = false) StandaloneEstimateRequest request) {
        if (request == null) {
            return invalidResponse();
        }
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(mapper.toResponse(
                            management.create(mapper.toCreateInput(request))));
        } catch (RuntimeException exception) {
            return mapWriteError(exception);
        }
    }

    @GetMapping
    public List<StandaloneEstimateResponse> findAllValid() {
        return mapper.toResponses(management.findAllValid());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> findById(@PathVariable("id") String id) {
        try {
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(mapper.toResponse(
                            management.findById(new StandaloneEstimateId(id))));
        } catch (RuntimeException exception) {
            return mapReadError(exception);
        }
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> update(
            @PathVariable("id") String id,
            @RequestBody(required = false) StandaloneEstimateRequest request) {
        if (request == null) {
            return invalidResponse();
        }
        try {
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(mapper.toResponse(
                            management.update(
                                    new StandaloneEstimateId(id),
                                    mapper.toUpdateInput(request))));
        } catch (RuntimeException exception) {
            return mapWriteError(exception);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable("id") String id) {
        try {
            management.delete(new StandaloneEstimateId(id));
            return ResponseEntity.noContent().build();
        } catch (StandaloneEstimateNotFoundException exception) {
            return notFoundResponse();
        } catch (IllegalArgumentException | NullPointerException exception) {
            return invalidResponse();
        }
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> invalidJson(
            HttpMessageNotReadableException exception) {
        return invalidResponse();
    }

    private ResponseEntity<?> mapReadError(RuntimeException exception) {
        if (exception instanceof StandaloneEstimateNotFoundException) {
            return notFoundResponse();
        }
        if (exception instanceof StandaloneEstimateExpiredException) {
            return expiredResponse();
        }
        if (exception instanceof IllegalArgumentException
                || exception instanceof NullPointerException) {
            return invalidResponse();
        }
        throw exception;
    }

    private ResponseEntity<?> mapWriteError(RuntimeException exception) {
        if (exception instanceof StandaloneEstimateNotFoundException) {
            return notFoundResponse();
        }
        if (exception instanceof StandaloneEstimateExpiredException) {
            return expiredResponse();
        }
        if (exception instanceof StandaloneEstimateReferenceNotFoundException) {
            return referenceNotFoundResponse();
        }
        if (exception instanceof IllegalArgumentException
                || exception instanceof NullPointerException) {
            return invalidResponse();
        }
        throw exception;
    }

    private ResponseEntity<ApiErrorResponse> invalidResponse() {
        return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body(error(
                        "VALIDATION_ERROR",
                        "validation.standalone-estimate-invalid"));
    }

    private ResponseEntity<ApiErrorResponse> notFoundResponse() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON)
                .body(error("NOT_FOUND", "error.standalone-estimate-not-found"));
    }

    private ResponseEntity<ApiErrorResponse> expiredResponse() {
        return ResponseEntity.status(HttpStatus.GONE)
                .contentType(MediaType.APPLICATION_JSON)
                .body(error("GONE", "error.standalone-estimate-expired"));
    }

    private ResponseEntity<ApiErrorResponse> referenceNotFoundResponse() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON)
                .body(error(
                        "NOT_FOUND",
                        "error.standalone-estimate-reference-not-found"));
    }

    private static ApiErrorResponse error(String code, String messageKey) {
        return new ApiErrorResponse(code, messageKey, List.of(), null);
    }
}
