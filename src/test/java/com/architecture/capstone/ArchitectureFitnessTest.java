package com.architecture.capstone;

import static com.tngtech.archunit.base.DescribedPredicate.alwaysTrue;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.onionArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.architecture.capstone.domain.shared.DomainEvent;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.web.bind.annotation.RestController;

/**
 * Architecture fitness functions: the hexagonal rules from ADR-0001 enforced on every build.
 * A violation fails {@code mvn verify} and therefore the GitLab pipeline.
 */
@AnalyzeClasses(packages = "com.architecture.capstone", importOptions = ImportOption.DoNotIncludeTests.class)
public class ArchitectureFitnessTest {

    @ArchTest
    public static final ArchRule domain_must_not_depend_on_frameworks =
            noClasses().that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework..", "jakarta..", "org.hibernate..", "io.github.resilience4j..",
                            "com.fasterxml..", "io.swagger..", "org.slf4j..")
                    .because("the domain model must stay pure Java 21 (hexagonal core)");

    @ArchTest
    public static final ArchRule application_must_not_depend_on_frameworks =
            noClasses().that().resideInAPackage("..application..")
                    .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..", "org.hibernate..")
                    .because("use cases are wired in infrastructure.config, not annotated");

    /**
     * Ports-and-adapters layering. {@code infrastructure.config} is the composition root: it is the one place
     * allowed to see every layer (it constructs the framework-free use cases), so it is explicitly exempted.
     */
    @ArchTest
    public static final ArchRule hexagonal_onion_layers_are_respected =
            onionArchitecture()
                    .withOptionalLayers(true)
                    .domainModels("..domain..")
                    .applicationServices("..application..")
                    .adapter("rest", "..infrastructure.presentation..")
                    .adapter("persistence", "..infrastructure.persistence..")
                    .adapter("carrier", "..infrastructure.carrier..")
                    .adapter("messaging", "..infrastructure.messaging..")
                    .ignoreDependency(resideInAPackage("..infrastructure.config.."), alwaysTrue());

    @ArchTest
    public static final ArchRule controllers_must_reside_in_presentation =
            classes().that().haveSimpleNameEndingWith("Controller")
                    .should().resideInAPackage("..infrastructure.presentation..");

    @ArchTest
    public static final ArchRule rest_controllers_only_talk_to_inbound_ports =
            classes().that().areAnnotatedWith(RestController.class)
                    .should().onlyDependOnClassesThat().resideOutsideOfPackages(
                            "..application", "..domain.port..", "..infrastructure.persistence..", "..infrastructure.carrier..")
                    .because("controllers use inbound port interfaces, never services or repositories directly");

    @ArchTest
    public static final ArchRule jpa_entities_live_only_in_the_persistence_adapter =
            classes().that().areAnnotatedWith(Entity.class)
                    .should().resideInAPackage("..infrastructure.persistence..");

    @ArchTest
    public static final ArchRule domain_events_are_immutable_records =
            classes().that().implement(DomainEvent.class).and().areNotInterfaces()
                    .should().beAssignableTo(Record.class);

    @ArchTest
    public static final ArchRule top_level_layers_are_free_of_cycles =
            slices().matching("com.architecture.capstone.(*)..").should().beFreeOfCycles();
}
