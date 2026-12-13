package com.architecture.capstone.infrastructure.config;

import com.architecture.capstone.application.QuoteApplicationService;
import com.architecture.capstone.application.ShipmentApplicationService;
import com.architecture.capstone.domain.port.CarrierGatewayPort;
import com.architecture.capstone.domain.port.DomainEventPublisherPort;
import com.architecture.capstone.domain.port.ShipmentRepositoryPort;
import com.architecture.capstone.domain.pricing.PricingPolicy;
import com.architecture.capstone.domain.pricing.PricingStrategyFactory;
import com.architecture.capstone.domain.shared.Money;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Currency;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition root: the only place where framework-free domain/application classes are wired together
 * with their infrastructure adapters (Dependency Inversion - adapters plug into ports).
 */
@Configuration
@EnableConfigurationProperties(LogisticsProperties.class)
public class BeanConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    PricingStrategyFactory pricingStrategyFactory(LogisticsProperties properties) {
        LogisticsProperties.Pricing pricing = properties.pricing();
        Currency currency = Currency.getInstance(pricing.currency());
        return new PricingStrategyFactory(new PricingPolicy(currency, pricing.fuelSurchargePercent(),
                new Money(pricing.crossBorderFee(), currency)));
    }

    @Bean
    ShipmentApplicationService shipmentApplicationService(ShipmentRepositoryPort repository,
                                                          CarrierGatewayPort carrierGateway,
                                                          DomainEventPublisherPort eventPublisher,
                                                          PricingStrategyFactory pricingStrategyFactory,
                                                          Clock clock) {
        return new ShipmentApplicationService(repository, carrierGateway, eventPublisher, pricingStrategyFactory,
                clock, new SecureRandom());
    }

    @Bean
    QuoteApplicationService quoteApplicationService(PricingStrategyFactory pricingStrategyFactory) {
        return new QuoteApplicationService(pricingStrategyFactory);
    }
}
