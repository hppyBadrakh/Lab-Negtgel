package com.architecture.capstone;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.architecture.capstone", importOptions = ImportOption.DoNotIncludeTests.class)
public class ArchitectureFitnessTest {

    @ArchTest
    public static final ArchRule domain_must_not_depend_on_frameworks =
        noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta.persistence..");

    @ArchTest
    public static final ArchRule controllers_must_reside_in_presentation =
        classes().that().haveSimpleNameEndingWith("Controller")
            .should().resideInAPackage("..infrastructure.presentation..");
}
