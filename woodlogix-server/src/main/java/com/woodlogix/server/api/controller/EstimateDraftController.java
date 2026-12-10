package com.woodlogix.server.api.controller;

import com.woodlogix.application.draft.EstimateDraft;
import com.woodlogix.application.draft.EstimateDraftReferenceNotFoundException;
import com.woodlogix.application.draft.EstimateDraftRow;
import com.woodlogix.server.api.dto.ActiveDraftResponse;
import com.woodlogix.server.api.dto.ApiErrorResponse;
import com.woodlogix.server.api.dto.EstimateDraftDto;
import com.woodlogix.server.api.mapper.EstimateDraftMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping(path = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class EstimateDraftController {
    private final EstimateDraft estimateDraft;
    private final EstimateDraftMapper estimateDraftMapper;

    public EstimateDraftController(
            EstimateDraft estimateDraft,
            EstimateDraftMapper estimateDraftMapper
    ) {
        this.estimateDraft = Objects.requireNonNull(estimateDraft);
        this.estimateDraftMapper = Objects.requireNonNull(estimateDraftMapper);
    }

    @GetMapping("/active-draft")
    public ActiveDraftResponse findActiveDraft() {
        return estimateDraftMapper.toActiveDraftResponse(
                estimateDraft.findActiveDraft());
    }

    @PutMapping(
            path = "/active-draft",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<?> saveActiveDraft(
            @RequestBody(required = false) EstimateDraftDto request
    ) {
        if (request == null) {
            return invalidDraftResponse();
        }
        try {
            estimateDraft.saveActiveDraft(
                    estimateDraftMapper.toInput(request));
            EstimateDraftRow saved = estimateDraft.findActiveDraft()
                    .orElseThrow(() -> new IllegalStateException(
                            "Active estimate draft was not persisted"));
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ActiveDraftResponse(
                            estimateDraftMapper.toDto(saved)));
        } catch (EstimateDraftReferenceNotFoundException exception) {
            return referenceNotFoundResponse(exception.getMessage());
        } catch (IllegalArgumentException | NullPointerException exception) {
            return invalidDraftResponse();
        }
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> invalidJson(
            HttpMessageNotReadableException exception
    ) {
        return invalidDraftResponse();
    }

    private ResponseEntity<ApiErrorResponse> invalidDraftResponse() {
        return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ApiErrorResponse(
                        "VALIDATION_ERROR",
                        "validation.estimate-draft-invalid",
                        List.of(),
                        null));
    }

    private ResponseEntity<ApiErrorResponse> referenceNotFoundResponse(
            String messageKey
    ) {
        String key = switch (messageKey) {
            case "error.sales-project-not-found",
                    "error.material-not-found",
                    "error.edge-banding-not-found",
                    "error.hardware-not-found" -> messageKey;
            default -> "error.estimate-draft-reference-not-found";
        };
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ApiErrorResponse("NOT_FOUND", key, List.of(), null));
    }
}
