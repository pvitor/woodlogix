package com.woodlogix.server.api.mapper;

import com.woodlogix.application.standalone.CreateStandaloneEstimateInput;
import com.woodlogix.application.standalone.StandaloneEstimateHardwareInput;
import com.woodlogix.application.standalone.StandaloneEstimateHardwareRow;
import com.woodlogix.application.standalone.StandaloneEstimateLineInput;
import com.woodlogix.application.standalone.StandaloneEstimateLineRow;
import com.woodlogix.application.standalone.StandaloneEstimateRecord;
import com.woodlogix.application.standalone.StandaloneEstimateRow;
import com.woodlogix.application.standalone.UpdateStandaloneEstimateInput;
import com.woodlogix.core.model.StandaloneEstimate;
import com.woodlogix.server.api.dto.StandaloneEstimateRequest;
import com.woodlogix.server.api.dto.StandaloneEstimateResponse;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

import java.util.ArrayList;
import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface StandaloneEstimateMapper {
    default CreateStandaloneEstimateInput toCreateInput(
            StandaloneEstimateRequest request) {
        if (request == null) {
            return null;
        }
        return new CreateStandaloneEstimateInput(
                request.customerName(),
                request.wasteFactor(),
                request.estimatedHours(),
                request.hourlyRate(),
                request.machineRate(),
                request.profitMargin(),
                request.expiresOn(),
                toLineInputs(request.lines()),
                toHardwareInputs(request.hardwares()));
    }

    default UpdateStandaloneEstimateInput toUpdateInput(
            StandaloneEstimateRequest request) {
        if (request == null) {
            return null;
        }
        return new UpdateStandaloneEstimateInput(
                request.customerName(),
                request.wasteFactor(),
                request.estimatedHours(),
                request.hourlyRate(),
                request.machineRate(),
                request.profitMargin(),
                request.expiresOn(),
                toLineInputs(request.lines()),
                toHardwareInputs(request.hardwares()));
    }

    default StandaloneEstimateResponse toResponse(
            StandaloneEstimateRecord record) {
        if (record == null) {
            return null;
        }
        StandaloneEstimate estimate = record.estimate();
        List<StandaloneEstimateResponse.LineResponse> lines =
                estimate.getLines().stream()
                        .map(line -> new StandaloneEstimateResponse.LineResponse(
                                line.getLineId().getValue(),
                                line.getName(),
                                line.getLength(),
                                line.getWidth(),
                                line.getQuantity(),
                                line.getMaterialId(),
                                line.getEdgeBandingId(),
                                line.isEdgeTop(),
                                line.isEdgeBottom(),
                                line.isEdgeLeft(),
                                line.isEdgeRight()))
                        .toList();
        List<StandaloneEstimateResponse.HardwareResponse> hardwares =
                estimate.getHardwares().stream()
                        .map(hardware -> new StandaloneEstimateResponse.HardwareResponse(
                                hardware.getHardwareId(),
                                hardware.getQuantity()))
                        .toList();
        return new StandaloneEstimateResponse(
                estimate.getId().getValue(),
                estimate.getCustomerName(),
                estimate.getWasteFactor(),
                estimate.getEstimatedHours(),
                estimate.getHourlyRate(),
                estimate.getMachineRate(),
                estimate.getProfitMargin(),
                estimate.getExpiresOn(),
                lines,
                hardwares);
    }

    default StandaloneEstimateResponse toResponse(StandaloneEstimateRow row) {
        if (row == null) {
            return null;
        }
        return new StandaloneEstimateResponse(
                row.id().getValue(),
                row.customerName(),
                row.wasteFactor(),
                row.estimatedHours(),
                row.hourlyRate(),
                row.machineRate(),
                row.profitMargin(),
                row.expiresOn(),
                toLineResponses(row.lines()),
                toHardwareResponses(row.hardwares()));
    }

    default List<StandaloneEstimateResponse> toResponses(
            List<StandaloneEstimateRow> rows) {
        if (rows == null) {
            return null;
        }
        List<StandaloneEstimateResponse> responses = new ArrayList<>(rows.size());
        for (StandaloneEstimateRow row : rows) {
            responses.add(toResponse(row));
        }
        return responses;
    }

    private static List<StandaloneEstimateLineInput> toLineInputs(
            List<StandaloneEstimateRequest.LineRequest> requests) {
        return requests.stream()
                .map(request -> new StandaloneEstimateLineInput(
                        request.id(),
                        request.name(),
                        request.lengthMm(),
                        request.widthMm(),
                        request.quantity(),
                        request.materialId(),
                        request.edgeBandingId(),
                        request.edgeTop(),
                        request.edgeBottom(),
                        request.edgeLeft(),
                        request.edgeRight()))
                .toList();
    }

    private static List<StandaloneEstimateHardwareInput> toHardwareInputs(
            List<StandaloneEstimateRequest.HardwareRequest> requests) {
        return requests.stream()
                .map(request -> new StandaloneEstimateHardwareInput(
                        request.hardwareId(),
                        request.quantity()))
                .toList();
    }

    private static List<StandaloneEstimateResponse.LineResponse> toLineResponses(
            List<StandaloneEstimateLineRow> rows) {
        return rows.stream()
                .map(row -> new StandaloneEstimateResponse.LineResponse(
                        row.id().getValue(),
                        row.name(),
                        row.lengthMm(),
                        row.widthMm(),
                        row.quantity(),
                        row.materialId(),
                        row.edgeBandingId(),
                        row.edgeTop(),
                        row.edgeBottom(),
                        row.edgeLeft(),
                        row.edgeRight()))
                .toList();
    }

    private static List<StandaloneEstimateResponse.HardwareResponse> toHardwareResponses(
            List<StandaloneEstimateHardwareRow> rows) {
        return rows.stream()
                .map(row -> new StandaloneEstimateResponse.HardwareResponse(
                        row.hardwareId(),
                        row.quantity()))
                .toList();
    }
}
