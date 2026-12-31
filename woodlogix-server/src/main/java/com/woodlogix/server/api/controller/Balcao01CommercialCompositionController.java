package com.woodlogix.server.api.controller;

import com.woodlogix.application.furniture.Balcao01FurnitureCompositionUseCase;
import com.woodlogix.application.furniture.Balcao01FurnitureCompositionResult;
import com.woodlogix.application.material.MaterialNotFoundException;
import com.woodlogix.server.api.dto.ApiErrorResponse;
import com.woodlogix.server.api.dto.Balcao01CommercialCompositionRequest;
import com.woodlogix.server.api.mapper.Balcao01CommercialCompositionMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping(
        path = "/api/v1/furniture/balcao-01/commercial-composition",
        produces = MediaType.APPLICATION_JSON_VALUE)
public class Balcao01CommercialCompositionController {
    private static final Set<String> INCOMPATIBLE_MATERIAL_MESSAGES = Set.of(
            "mdf18Material must have 18 mm thickness",
            "mdf18Material must use the white finish",
            "mdf6Material must have 6 mm thickness",
            "mdf6Material must use the white finish");

    private final Balcao01FurnitureCompositionUseCase useCase;
    private final Balcao01CommercialCompositionMapper mapper;

    public Balcao01CommercialCompositionController(
            Balcao01FurnitureCompositionUseCase useCase,
            Balcao01CommercialCompositionMapper mapper) {
        this.useCase = useCase;
        this.mapper = mapper;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> calculate(
            @RequestBody(required = false) Balcao01CommercialCompositionRequest request) {
        if (request == null || request.mdf18MaterialId() == null
                || request.mdf18MaterialId().isBlank()
                || request.mdf6MaterialId() != null
                && request.mdf6MaterialId().isBlank()) {
            return invalidResponse();
        }
        Balcao01FurnitureCompositionResult result;
        try {
            result = useCase.calculate(
                    request.mdf18MaterialId(), request.mdf6MaterialId());
        } catch (MaterialNotFoundException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiErrorResponse("NOT_FOUND",
                            "error.material-not-found", List.of(), null));
        } catch (IllegalArgumentException exception) {
            // The resolver currently exposes material incompatibility as untyped exceptions.
            if (exception.getMessage() != null
                    && INCOMPATIBLE_MATERIAL_MESSAGES.contains(exception.getMessage())) {
                return invalidResponse();
            }
            throw exception;
        }
        return ResponseEntity.ok(mapper.toResponse(result));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> invalidJson(
            HttpMessageNotReadableException exception) {
        return invalidResponse();
    }

    private ResponseEntity<ApiErrorResponse> invalidResponse() {
        return ResponseEntity.badRequest()
                .body(new ApiErrorResponse("VALIDATION_ERROR",
                        "validation.material-invalid", List.of(), null));
    }
}
