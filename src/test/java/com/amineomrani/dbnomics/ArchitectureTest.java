package com.amineomrani.dbnomics;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.base.DescribedPredicate;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.Architectures.onionArchitecture;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;

/**
 * Enforces the hexagonal architecture described in ADR 0001.
 */
@AnalyzeClasses(packages = "com.amineomrani.dbnomics", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domain_depends_only_on_the_jdk =
            classes().that().resideInAPackage("..domain..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage("..domain..", "java..")
                    .because("the domain must stay free of any framework (ADR 0001)");

    @ArchTest
    static final ArchRule application_depends_only_on_the_domain_and_the_jdk =
            classes().that().resideInAPackage("..application..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage("..domain..", "..application..", "java..")
                    .because("use cases and ports must not depend on technical details (ADR 0001)");

    @ArchTest
    static final ArchRule dependencies_point_inwards =
            onionArchitecture()
                    .domainModels("..domain.model..", "..domain.exception..")
                    .domainServices("..domain.service..")
                    .applicationServices("..application..")
                    .adapter("rest", "..infrastructure.adapter.in.rest..")
                    .adapter("dbnomics", "..infrastructure.adapter.out.dbnomics..")
                    .adapter("persistence", "..infrastructure.adapter.out.persistence..")
                    .adapter("batch", "..infrastructure.batch..")
                    .withOptionalLayers(true)
                    .ignoreDependency(resideInAPackage("..infrastructure.config.."), DescribedPredicate.alwaysTrue());
}
