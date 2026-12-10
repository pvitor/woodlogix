package com.woodlogix.server.api.controller;

import com.woodlogix.application.proposal.ProposalManagement;
import com.woodlogix.application.proposal.ProposalNotFoundException;
import com.woodlogix.application.proposal.ProposalProjectPort;
import com.woodlogix.application.proposal.SalesProjectNotFoundException;
import com.woodlogix.core.model.ProposalId;
import com.woodlogix.core.model.SalesProjectId;
import com.woodlogix.server.api.dto.ApiErrorResponse;
import com.woodlogix.server.api.dto.ProposalCreateRequest;
import com.woodlogix.server.api.dto.ProposalResponse;
import com.woodlogix.server.api.dto.ProposalSummaryResponse;
import com.woodlogix.server.api.mapper.ProposalMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(path = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class ProposalController {
    private final ProposalManagement proposalManagement;
    private final ProposalProjectPort proposalProjectPort;
    private final ProposalMapper proposalMapper;

    public ProposalController(
            ProposalManagement proposalManagement,
            ProposalProjectPort proposalProjectPort,
            ProposalMapper proposalMapper) {
        this.proposalManagement = proposalManagement;
        this.proposalProjectPort = proposalProjectPort;
        this.proposalMapper = proposalMapper;
    }

    @PostMapping(
            path = "/proposals",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> create(
            @RequestBody(required = false) ProposalCreateRequest request) {
        if (request == null) {
            return invalidResponse();
        }
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(proposalMapper.toResponse(
                            proposalManagement.create(proposalMapper.toInput(request))));
        } catch (SalesProjectNotFoundException exception) {
            return notFoundResponse("error.project-not-found");
        } catch (IllegalArgumentException | NullPointerException exception) {
            return invalidResponse();
        }
    }

    @GetMapping("/proposals/{id}")
    public ResponseEntity<?> findById(@PathVariable("id") String id) {
        try {
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(proposalMapper.toResponse(
                            proposalManagement.findById(new ProposalId(id))));
        } catch (ProposalNotFoundException exception) {
            return notFoundResponse("error.proposal-not-found");
        } catch (IllegalArgumentException exception) {
            return invalidResponse();
        }
    }

    @GetMapping("/sales-projects/{projectId}/proposals")
    public ResponseEntity<?> findByProject(
            @PathVariable("projectId") String projectId) {
        SalesProjectId salesProjectId;
        try {
            salesProjectId = new SalesProjectId(projectId);
        } catch (IllegalArgumentException exception) {
            return invalidResponse();
        }
        if (proposalProjectPort.findById(salesProjectId).isEmpty()) {
            return notFoundResponse("error.project-not-found");
        }
        List<ProposalSummaryResponse> responses = proposalMapper.toSummaryResponses(
                proposalManagement.findAllBySalesProjectId(salesProjectId));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(responses);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> invalidJson(
            HttpMessageNotReadableException exception) {
        return invalidResponse();
    }

    private ResponseEntity<ApiErrorResponse> invalidResponse() {
        return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ApiErrorResponse(
                        "VALIDATION_ERROR",
                        "validation.proposal-invalid",
                        List.of(),
                        null));
    }

    private ResponseEntity<ApiErrorResponse> notFoundResponse(String messageKey) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ApiErrorResponse(
                        "NOT_FOUND",
                        messageKey,
                        List.of(),
                        null));
    }
}
