package com.woodlogix.desktop.config;

import com.woodlogix.desktop.api.client.ApiHttpClient;
import com.woodlogix.desktop.api.client.Balcao01CommercialCompositionApiClient;
import com.woodlogix.desktop.api.client.CustomerApiClient;
import com.woodlogix.desktop.api.client.EdgeBandingApiClient;
import com.woodlogix.desktop.api.client.EnvironmentApiClient;
import com.woodlogix.desktop.api.client.EstimateDraftApiClient;
import com.woodlogix.desktop.api.client.HardwareApiClient;
import com.woodlogix.desktop.api.client.MaterialApiClient;
import com.woodlogix.desktop.api.client.ProposalApiClient;
import com.woodlogix.desktop.api.client.ProjectWorkpieceApiClient;
import com.woodlogix.desktop.api.client.SalesPipelineApiClient;
import com.woodlogix.desktop.api.client.StandaloneEstimateApiClient;
import com.woodlogix.desktop.api.mapper.EnvironmentMapper;
import com.woodlogix.desktop.api.mapper.EstimateDraftMapper;
import com.woodlogix.desktop.api.mapper.EstimateDraftMapperImpl;
import com.woodlogix.desktop.api.mapper.EdgeBandingMapper;
import com.woodlogix.desktop.api.mapper.EdgeBandingMapperImpl;
import com.woodlogix.desktop.api.mapper.HardwareMapper;
import com.woodlogix.desktop.api.mapper.HardwareMapperImpl;
import com.woodlogix.desktop.api.mapper.MaterialMapper;
import com.woodlogix.desktop.api.mapper.MaterialMapperImpl;
import com.woodlogix.desktop.api.mapper.ProposalMapper;
import com.woodlogix.desktop.api.mapper.ProjectWorkpieceMapper;
import com.woodlogix.desktop.api.mapper.ProjectWorkpieceMapperImpl;
import com.woodlogix.desktop.api.mapper.SalesPipelineMapper;
import com.woodlogix.desktop.api.mapper.StandaloneEstimateMapper;
import com.woodlogix.desktop.api.mapper.StandaloneEstimateMapperImpl;
import com.woodlogix.desktop.service.RemoteEnvironmentService;
import com.woodlogix.desktop.service.RemoteEdgeBandingService;
import com.woodlogix.desktop.service.RemoteHardwareService;
import com.woodlogix.desktop.service.RemoteMaterialService;
import com.woodlogix.desktop.service.RemoteProposalService;
import com.woodlogix.desktop.service.RemoteEstimateDraftService;
import com.woodlogix.desktop.service.RemoteProjectWorkpieceService;
import com.woodlogix.desktop.service.RemoteSalesPipelineService;
import com.woodlogix.desktop.service.RemoteStandaloneEstimateService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.ApplicationEventPublisher;

import java.net.URI;
import java.time.Duration;
import java.util.Properties;

@Configuration
public class ApiClientConfiguration {
    static final String BASE_URL_PROPERTY = "woodlogix.api.base-url";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    @Bean
    public ApiHttpClient apiHttpClient() {
        Properties properties = ConfigLoader.load();
        String baseUrl = properties.getProperty(BASE_URL_PROPERTY);
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalStateException(BASE_URL_PROPERTY + " must be configured");
        }
        return new ApiHttpClient(URI.create(baseUrl), CONNECT_TIMEOUT, REQUEST_TIMEOUT);
    }

    @Bean
    public CustomerApiClient customerApiClient(ApiHttpClient apiHttpClient) {
        return new CustomerApiClient(apiHttpClient);
    }

    @Bean
    public MaterialApiClient materialApiClient(ApiHttpClient apiHttpClient) {
        return new MaterialApiClient(apiHttpClient);
    }

    @Bean
    public Balcao01CommercialCompositionApiClient balcao01CommercialCompositionApiClient(
            ApiHttpClient apiHttpClient
    ) {
        return new Balcao01CommercialCompositionApiClient(apiHttpClient);
    }

    @Bean
    public EdgeBandingApiClient edgeBandingApiClient(ApiHttpClient apiHttpClient) {
        return new EdgeBandingApiClient(apiHttpClient);
    }

    @Bean
    public HardwareApiClient hardwareApiClient(ApiHttpClient apiHttpClient) {
        return new HardwareApiClient(apiHttpClient);
    }

    @Bean
    public EnvironmentApiClient environmentApiClient(ApiHttpClient apiHttpClient) {
        return new EnvironmentApiClient(apiHttpClient);
    }

    @Bean
    public SalesPipelineApiClient salesPipelineApiClient(ApiHttpClient apiHttpClient) {
        return new SalesPipelineApiClient(apiHttpClient);
    }

    @Bean
    public ProposalApiClient proposalApiClient(ApiHttpClient apiHttpClient) {
        return new ProposalApiClient(apiHttpClient);
    }

    @Bean
    public EstimateDraftApiClient estimateDraftApiClient(ApiHttpClient apiHttpClient) {
        return new EstimateDraftApiClient(apiHttpClient);
    }

    @Bean
    public StandaloneEstimateApiClient standaloneEstimateApiClient(
            ApiHttpClient apiHttpClient
    ) {
        return new StandaloneEstimateApiClient(apiHttpClient);
    }

    @Bean
    public ProjectWorkpieceApiClient projectWorkpieceApiClient(ApiHttpClient apiHttpClient) {
        return new ProjectWorkpieceApiClient(apiHttpClient);
    }

    @Bean
    public ProposalMapper proposalMapper() {
        return new ProposalMapper();
    }

    @Bean
    @Primary
    public EstimateDraftMapper estimateDraftMapper() {
        return new EstimateDraftMapperImpl();
    }

    @Bean
    @Primary
    public MaterialMapper materialMapper() {
        return new MaterialMapperImpl();
    }

    @Bean
    @Primary
    public EdgeBandingMapper edgeBandingMapper() {
        return new EdgeBandingMapperImpl();
    }

    @Bean
    @Primary
    public HardwareMapper hardwareMapper() {
        return new HardwareMapperImpl();
    }

    @Bean
    @Primary
    public ProjectWorkpieceMapper projectWorkpieceMapper() {
        return new ProjectWorkpieceMapperImpl();
    }

    @Bean
    @Primary
    public StandaloneEstimateMapper standaloneEstimateMapper() {
        return new StandaloneEstimateMapperImpl();
    }

    @Bean
    public RemoteProposalService remoteProposalService(
            ProposalApiClient proposalApiClient,
            ProposalMapper proposalMapper
    ) {
        return new RemoteProposalService(proposalApiClient, proposalMapper);
    }

    @Bean
    public RemoteEnvironmentService remoteEnvironmentService(
            EnvironmentApiClient environmentApiClient,
            EnvironmentMapper environmentMapper,
            ApplicationEventPublisher eventPublisher
    ) {
        return new RemoteEnvironmentService(
                environmentApiClient, environmentMapper, eventPublisher);
    }

    @Bean
    public RemoteMaterialService remoteMaterialService(
            MaterialApiClient materialApiClient,
            MaterialMapper materialMapper
    ) {
        return new RemoteMaterialService(materialApiClient, materialMapper);
    }

    @Bean
    public RemoteEdgeBandingService remoteEdgeBandingService(
            EdgeBandingApiClient edgeBandingApiClient,
            EdgeBandingMapper edgeBandingMapper
    ) {
        return new RemoteEdgeBandingService(edgeBandingApiClient, edgeBandingMapper);
    }

    @Bean
    public RemoteHardwareService remoteHardwareService(
            HardwareApiClient hardwareApiClient,
            HardwareMapper hardwareMapper
    ) {
        return new RemoteHardwareService(hardwareApiClient, hardwareMapper);
    }

    @Bean
    public RemoteProjectWorkpieceService remoteProjectWorkpieceService(
            ProjectWorkpieceApiClient projectWorkpieceApiClient,
            ProjectWorkpieceMapper projectWorkpieceMapper
    ) {
        return new RemoteProjectWorkpieceService(
                projectWorkpieceApiClient,
                projectWorkpieceMapper);
    }

    @Bean
    public RemoteSalesPipelineService remoteSalesPipelineService(
            SalesPipelineApiClient salesPipelineApiClient,
            SalesPipelineMapper salesPipelineMapper
    ) {
        return new RemoteSalesPipelineService(salesPipelineApiClient, salesPipelineMapper);
    }

    @Bean
    public RemoteEstimateDraftService remoteEstimateDraftService(
            EstimateDraftApiClient estimateDraftApiClient,
            EstimateDraftMapper estimateDraftMapper
    ) {
        return new RemoteEstimateDraftService(
                estimateDraftApiClient,
                estimateDraftMapper);
    }

    @Bean
    public RemoteStandaloneEstimateService remoteStandaloneEstimateService(
            StandaloneEstimateApiClient standaloneEstimateApiClient,
            StandaloneEstimateMapper standaloneEstimateMapper
    ) {
        return new RemoteStandaloneEstimateService(
                standaloneEstimateApiClient,
                standaloneEstimateMapper);
    }
}
