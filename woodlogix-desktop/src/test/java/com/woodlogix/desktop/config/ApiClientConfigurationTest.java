package com.woodlogix.desktop.config;

import com.woodlogix.desktop.api.client.ApiHttpClient;
import com.woodlogix.desktop.api.client.Balcao01CommercialCompositionApiClient;
import com.woodlogix.desktop.api.client.CustomerApiClient;
import com.woodlogix.desktop.api.client.EnvironmentApiClient;
import com.woodlogix.desktop.api.client.EstimateDraftApiClient;
import com.woodlogix.desktop.api.client.EdgeBandingApiClient;
import com.woodlogix.desktop.api.client.HardwareApiClient;
import com.woodlogix.desktop.api.client.MaterialApiClient;
import com.woodlogix.desktop.api.client.SalesPipelineApiClient;
import com.woodlogix.desktop.api.client.StandaloneEstimateApiClient;
import com.woodlogix.desktop.api.client.ProposalApiClient;
import com.woodlogix.desktop.api.client.ProjectWorkpieceApiClient;
import com.woodlogix.desktop.api.mapper.EnvironmentMapperImpl;
import com.woodlogix.desktop.api.mapper.EnvironmentMapper;
import com.woodlogix.desktop.api.mapper.EstimateDraftMapper;
import com.woodlogix.desktop.api.mapper.SalesPipelineMapperImpl;
import com.woodlogix.desktop.api.mapper.SalesPipelineMapper;
import com.woodlogix.desktop.api.mapper.ProposalMapper;
import com.woodlogix.desktop.api.mapper.StandaloneEstimateMapper;
import com.woodlogix.desktop.service.RemoteEnvironmentService;
import com.woodlogix.desktop.service.RemoteEstimateDraftService;
import com.woodlogix.desktop.service.RemoteEdgeBandingService;
import com.woodlogix.desktop.service.RemoteHardwareService;
import com.woodlogix.desktop.service.RemoteMaterialService;
import com.woodlogix.desktop.service.RemoteProposalService;
import com.woodlogix.desktop.service.RemoteProjectWorkpieceService;
import com.woodlogix.desktop.service.RemoteSalesPipelineService;
import com.woodlogix.desktop.service.RemoteStandaloneEstimateService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class ApiClientConfigurationTest {
    private static final String CONFIG_FILE_PROPERTY = "woodlogix.config.file";
    private final String originalConfigFile = System.getProperty(CONFIG_FILE_PROPERTY);

    @AfterEach
    void restoreConfigFileProperty() {
        if (originalConfigFile == null) {
            System.clearProperty(CONFIG_FILE_PROPERTY);
        } else {
            System.setProperty(CONFIG_FILE_PROPERTY, originalConfigFile);
        }
    }

    @Test
    void createsOneSharedHttpClientAndTypedClients(@TempDir Path temporaryDirectory)
            throws IOException {
        Path config = temporaryDirectory.resolve("woodlogix.properties");
        Files.writeString(config, ApiClientConfiguration.BASE_URL_PROPERTY
                + "=http://127.0.0.1:8081/api/v1\n");
        System.setProperty(CONFIG_FILE_PROPERTY, config.toString());

        ApiClientConfiguration configuration = new ApiClientConfiguration();
        ApiHttpClient httpClient = configuration.apiHttpClient();

        assertInstanceOf(CustomerApiClient.class, configuration.customerApiClient(httpClient));
        assertInstanceOf(Balcao01CommercialCompositionApiClient.class,
                configuration.balcao01CommercialCompositionApiClient(httpClient));
        assertInstanceOf(EnvironmentApiClient.class, configuration.environmentApiClient(httpClient));
        assertInstanceOf(SalesPipelineApiClient.class,
                configuration.salesPipelineApiClient(httpClient));
        assertInstanceOf(ProposalApiClient.class,
                configuration.proposalApiClient(httpClient));
        assertInstanceOf(ProjectWorkpieceApiClient.class,
                configuration.projectWorkpieceApiClient(httpClient));
        assertInstanceOf(EstimateDraftApiClient.class,
                configuration.estimateDraftApiClient(httpClient));
        StandaloneEstimateApiClient standaloneClient =
                configuration.standaloneEstimateApiClient(httpClient);
        assertInstanceOf(StandaloneEstimateApiClient.class, standaloneClient);
        StandaloneEstimateMapper standaloneMapper =
                configuration.standaloneEstimateMapper();
        assertInstanceOf(RemoteStandaloneEstimateService.class,
                configuration.remoteStandaloneEstimateService(
                        standaloneClient, standaloneMapper));
        ProposalMapper proposalMapper = configuration.proposalMapper();
        assertInstanceOf(RemoteProposalService.class,
                configuration.remoteProposalService(
                        configuration.proposalApiClient(httpClient),
                        proposalMapper));
        assertInstanceOf(RemoteEnvironmentService.class,
                configuration.remoteEnvironmentService(
                        configuration.environmentApiClient(httpClient),
                        new EnvironmentMapperImpl(),
                        mock(ApplicationEventPublisher.class)));
        assertInstanceOf(RemoteSalesPipelineService.class,
                configuration.remoteSalesPipelineService(
                        configuration.salesPipelineApiClient(httpClient),
                        new SalesPipelineMapperImpl()));
    }

    @Test
    void registersProposalBeansWithoutDuplicateSpringDefinitions(@TempDir Path temporaryDirectory)
            throws IOException {
        Path config = temporaryDirectory.resolve("woodlogix-context.properties");
        Files.writeString(config, ApiClientConfiguration.BASE_URL_PROPERTY
                + "=http://127.0.0.1:8081/api/v1\n");
        System.setProperty(CONFIG_FILE_PROPERTY, config.toString());

        SpringApplication application =
                new SpringApplication(ProposalConfigurationTestConfiguration.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setLogStartupInfo(false);
        application.setBannerMode(org.springframework.boot.Banner.Mode.OFF);

        try (ConfigurableApplicationContext context =
                     application.run("--logging.level.root=ERROR")) {
            assertEquals(1,
                    context.getBeansOfType(Balcao01CommercialCompositionApiClient.class).size());
            assertInstanceOf(ProposalApiClient.class,
                    context.getBean(ProposalApiClient.class));
            assertInstanceOf(ProposalMapper.class,
                    context.getBean(ProposalMapper.class));
            assertInstanceOf(RemoteProposalService.class,
                    context.getBean(RemoteProposalService.class));
            assertInstanceOf(RemoteEstimateDraftService.class,
                    context.getBean(RemoteEstimateDraftService.class));
            assertInstanceOf(StandaloneEstimateApiClient.class,
                    context.getBean(StandaloneEstimateApiClient.class));
            assertInstanceOf(StandaloneEstimateMapper.class,
                    context.getBean(StandaloneEstimateMapper.class));
            assertInstanceOf(RemoteStandaloneEstimateService.class,
                    context.getBean(RemoteStandaloneEstimateService.class));
        }
    }

    @Test
    void registersExactlyOneCatalogRemoteServiceBean(@TempDir Path temporaryDirectory)
            throws IOException {
        Path config = temporaryDirectory.resolve("woodlogix-catalog-context.properties");
        Files.writeString(config, ApiClientConfiguration.BASE_URL_PROPERTY
                + "=http://127.0.0.1:8081/api/v1\n");
        System.setProperty(CONFIG_FILE_PROPERTY, config.toString());

        SpringApplication application =
                new SpringApplication(CatalogConfigurationTestConfiguration.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setLogStartupInfo(false);
        application.setBannerMode(org.springframework.boot.Banner.Mode.OFF);

        try (ConfigurableApplicationContext context =
                     application.run("--logging.level.root=ERROR")) {
            assertInstanceOf(RemoteMaterialService.class,
                    context.getBean(RemoteMaterialService.class));
            assertInstanceOf(RemoteEdgeBandingService.class,
                    context.getBean(RemoteEdgeBandingService.class));
            assertInstanceOf(RemoteHardwareService.class,
                    context.getBean(RemoteHardwareService.class));
            assertInstanceOf(RemoteProjectWorkpieceService.class,
                    context.getBean(RemoteProjectWorkpieceService.class));
            assertEquals(1, context.getBeansOfType(RemoteMaterialService.class).size());
            assertEquals(1, context.getBeansOfType(RemoteEdgeBandingService.class).size());
            assertEquals(1, context.getBeansOfType(RemoteHardwareService.class).size());
            assertEquals(1,
                    context.getBeansOfType(RemoteProjectWorkpieceService.class).size());
        }
    }

    @Test
    void rejectsInvalidConfiguredBaseUri(@TempDir Path temporaryDirectory) throws IOException {
        Path config = temporaryDirectory.resolve("woodlogix.properties");
        Files.writeString(config, ApiClientConfiguration.BASE_URL_PROPERTY + "=not-a-uri\n");
        System.setProperty(CONFIG_FILE_PROPERTY, config.toString());

        assertThrows(IllegalArgumentException.class,
                () -> new ApiClientConfiguration().apiHttpClient());
    }

    @org.springframework.context.annotation.Configuration(proxyBeanMethods = false)
    @Import(ApiClientConfiguration.class)
    static class ProposalConfigurationTestConfiguration {
        @org.springframework.context.annotation.Bean
        EnvironmentMapper environmentMapper() {
            return new EnvironmentMapperImpl();
        }

        @org.springframework.context.annotation.Bean
        SalesPipelineMapper salesPipelineMapper() {
            return new SalesPipelineMapperImpl();
        }

    }

    @org.springframework.context.annotation.Configuration(proxyBeanMethods = false)
    @Import(ApiClientConfiguration.class)
    @ComponentScan(
            basePackageClasses = RemoteMaterialService.class,
            useDefaultFilters = false,
            includeFilters = @ComponentScan.Filter(
                    type = FilterType.REGEX,
                    pattern = ".*Remote(Material|EdgeBanding|Hardware|ProjectWorkpiece)Service"))
    static class CatalogConfigurationTestConfiguration {
        @org.springframework.context.annotation.Bean
        EnvironmentMapper environmentMapper() {
            return new EnvironmentMapperImpl();
        }

        @org.springframework.context.annotation.Bean
        SalesPipelineMapper salesPipelineMapper() {
            return new SalesPipelineMapperImpl();
        }


    }
}
