package com.unnatxlabs.ytd4j.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * Automated ArchUnit guardrails enforcing YTD4j's Hexagonal Architecture boundaries.
 */
@AnalyzeClasses(
        packages = "com.unnatxlabs.ytd4j",
        importOptions = ImportOption.DoNotIncludeTests.class
)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domain_must_be_pure_java_without_framework_dependencies =
            classes()
                    .that().resideInAPackage("..domain..")
                    .should().onlyDependOnClassesThat()
                    .resideInAnyPackage(
                            "java..",
                            "com.unnatxlabs.ytd4j.domain.."
                    )
                    .because("Domain layer must stay completely independent of Spring, Swing, Jackson, and infrastructure");

    @ArchTest
    static final ArchRule application_must_only_depend_on_domain_and_logging =
            classes()
                    .that().resideInAPackage("..application..")
                    .should().onlyDependOnClassesThat()
                    .resideInAnyPackage(
                            "java..",
                            "org.slf4j..",
                            "com.unnatxlabs.ytd4j.domain..",
                            "com.unnatxlabs.ytd4j.application.."
                    )
                    .because("Application use cases and services must remain decoupled from UI and infrastructure adapters");

    @ArchTest
    static final ArchRule ui_must_not_depend_on_infrastructure_or_outbound_ports =
            noClasses()
                    .that().resideInAPackage("..ui..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage(
                            "..infrastructure..",
                            "..application.port.out..",
                            "..application.service.."
                    )
                    .because("UI layer must communicate with core logic exclusively through inbound use cases and domain models");

    @ArchTest
    static final ArchRule infrastructure_must_not_depend_on_ui =
            noClasses()
                    .that().resideInAPackage("..infrastructure..")
                    .should().dependOnClassesThat()
                    .resideInAPackage("..ui..")
                    .because("Infrastructure adapters must never depend on Swing UI components");

    @ArchTest
    static final ArchRule top_level_layers_must_be_free_of_cycles =
            slices()
                    .matching("com.unnatxlabs.ytd4j.(*)..")
                    .should().beFreeOfCycles();
}
