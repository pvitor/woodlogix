package com.woodlogix.desktop.api.mapper;

import com.woodlogix.desktop.api.dto.StandaloneEstimateRequest;
import com.woodlogix.desktop.api.dto.StandaloneEstimateResponse;
import com.woodlogix.desktop.service.StandaloneEstimateData;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface StandaloneEstimateMapper {
    StandaloneEstimateRequest toRequest(StandaloneEstimateData data);

    StandaloneEstimateData toData(StandaloneEstimateResponse response);

    List<StandaloneEstimateData> toData(List<StandaloneEstimateResponse> responses);
}
