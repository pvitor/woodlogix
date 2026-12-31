package com.woodlogix.server.config;

import com.woodlogix.application.customer.CustomerCatalog;
import com.woodlogix.application.customer.CustomerCatalogPort;
import com.woodlogix.application.customer.CustomerChangeNotifier;
import com.woodlogix.application.draft.EstimateDraft;
import com.woodlogix.application.draft.EstimateDraftPort;
import com.woodlogix.application.edgebanding.EdgeBandingCatalog;
import com.woodlogix.application.edgebanding.EdgeBandingCatalogPort;
import com.woodlogix.application.environment.EnvironmentCatalog;
import com.woodlogix.application.environment.EnvironmentCatalogPort;
import com.woodlogix.application.environment.EnvironmentChangeNotifier;
import com.woodlogix.application.furniture.Balcao01FurnitureCompositionUseCase;
import com.woodlogix.application.furniture.FurnitureCommercialCompositionService;
import com.woodlogix.application.hardware.DeleteHardware;
import com.woodlogix.application.hardware.HardwareCatalog;
import com.woodlogix.application.hardware.HardwareCatalogPort;
import com.woodlogix.application.hardware.HardwareDeletionPort;
import com.woodlogix.application.material.MaterialCatalog;
import com.woodlogix.application.material.MaterialCatalogPort;
import com.woodlogix.application.proposal.ProposalManagement;
import com.woodlogix.application.proposal.ProposalPersistencePort;
import com.woodlogix.application.proposal.ProposalProjectPort;
import com.woodlogix.application.sales.SalesPipeline;
import com.woodlogix.application.sales.SalesPipelinePort;
import com.woodlogix.application.standalone.StandaloneEstimateManagement;
import com.woodlogix.application.standalone.StandaloneEstimatePersistencePort;
import com.woodlogix.application.transaction.TransactionPort;
import com.woodlogix.application.workpiece.ProjectWorkpiece;
import com.woodlogix.application.workpiece.ProjectWorkpiecePort;
import com.woodlogix.core.service.FurnitureCommercialCalculator;
import com.woodlogix.core.service.PricingEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ApplicationConfiguration {
    @Bean
    public CustomerCatalog customerCatalog(
            CustomerCatalogPort customers,
            CustomerChangeNotifier notifier,
            TransactionPort transactions
    ) {
        return new CustomerCatalog(customers, notifier, transactions);
    }

    @Bean
    public EnvironmentCatalog environmentCatalog(
            EnvironmentCatalogPort environments,
            EnvironmentChangeNotifier notifier,
            TransactionPort transactions
    ) {
        return new EnvironmentCatalog(environments, notifier, transactions);
    }

    @Bean
    public EdgeBandingCatalog edgeBandingCatalog(
            EdgeBandingCatalogPort edgeBandings,
            TransactionPort transactions
    ) {
        return new EdgeBandingCatalog(edgeBandings, transactions);
    }

    @Bean
    public MaterialCatalog materialCatalog(
            MaterialCatalogPort materials,
            TransactionPort transactions
    ) {
        return new MaterialCatalog(materials, transactions);
    }

    @Bean
    public FurnitureCommercialCompositionService furnitureCommercialCompositionService() {
        return new FurnitureCommercialCompositionService(
                new FurnitureCommercialCalculator(new PricingEngine()));
    }

    @Bean
    public Balcao01FurnitureCompositionUseCase balcao01FurnitureCompositionUseCase(
            MaterialCatalogPort materials,
            TransactionPort transactions,
            FurnitureCommercialCompositionService compositionService
    ) {
        return new Balcao01FurnitureCompositionUseCase(
                materials, transactions, compositionService);
    }

    @Bean
    public HardwareCatalog hardwareCatalog(
            HardwareCatalogPort hardware,
            TransactionPort transactions
    ) {
        return new HardwareCatalog(hardware, transactions);
    }

    @Bean
    public DeleteHardware deleteHardware(
            HardwareDeletionPort hardware,
            TransactionPort transactions
    ) {
        return new DeleteHardware(hardware, transactions);
    }

    @Bean
    public SalesPipeline salesPipeline(
            SalesPipelinePort projects,
            TransactionPort transactions
    ) {
        return new SalesPipeline(projects, transactions);
    }

    @Bean
    public ProjectWorkpiece projectWorkpiece(
            ProjectWorkpiecePort workpieces,
            TransactionPort transactions
    ) {
        return new ProjectWorkpiece(workpieces, transactions);
    }

    @Bean
    public EstimateDraft estimateDraft(
            EstimateDraftPort drafts,
            TransactionPort transactions
    ) {
        return new EstimateDraft(drafts, transactions);
    }

    @Bean
    public StandaloneEstimateManagement standaloneEstimateManagement(
            StandaloneEstimatePersistencePort estimates,
            MaterialCatalogPort materials,
            EdgeBandingCatalogPort edgeBandings,
            HardwareCatalogPort hardwares,
            TransactionPort transactions,
            Clock clock
    ) {
        return new StandaloneEstimateManagement(
                estimates, materials, edgeBandings, hardwares, transactions, clock);
    }

    @Bean
    public Clock proposalClock() {
        return Clock.systemUTC();
    }

    @Bean
    public ProposalManagement proposalManagement(
            ProposalPersistencePort proposals,
            ProposalProjectPort projects,
            TransactionPort transactions,
            Clock proposalClock
    ) {
        return new ProposalManagement(proposals, projects, transactions, proposalClock);
    }
}
