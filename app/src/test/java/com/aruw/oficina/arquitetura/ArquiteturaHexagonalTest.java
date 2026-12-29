package com.aruw.oficina.arquitetura;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.base.DescribedPredicate.alwaysTrue;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.onionArchitecture;

class ArquiteturaHexagonalTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importar() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.aruw.oficina");
    }

    @Test
    void camadasRespeitamARegraDeDependencia() {
        onionArchitecture()
                .domainModels("com.aruw.oficina.domain..")
                .applicationServices("com.aruw.oficina.application..")
                .adapter("web", "com.aruw.oficina.adapter.in..")
                .adapter("persistencia", "com.aruw.oficina.adapter.out.persistence..")
                .adapter("notificacao", "com.aruw.oficina.adapter.out.notificacao..")
                .adapter("eventos", "com.aruw.oficina.adapter.out.evento..")
                .withOptionalLayers(true)
                .ignoreDependency(resideInAPackage("com.aruw.oficina.infrastructure.."), alwaysTrue())
                .ignoreDependency(alwaysTrue(), resideInAPackage("com.aruw.oficina.infrastructure.."))
                .check(classes);
    }

    @Test
    void dominioNaoDependeDeFrameworks() {
        noClasses().that().resideInAPackage("com.aruw.oficina.domain..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..", "javax.persistence..",
                        "org.hibernate..", "com.fasterxml..")
                .check(classes);
    }

    @Test
    void aplicacaoNaoDependeDeFrameworks() {
        noClasses().that().resideInAPackage("com.aruw.oficina.application..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..", "org.hibernate..")
                .check(classes);
    }

    @Test
    void controllersUsamApenasPortasDeEntrada() {
        noClasses().that().resideInAPackage("com.aruw.oficina.adapter.in..")
                .should().dependOnClassesThat().resideInAnyPackage("com.aruw.oficina.adapter.out..")
                .orShould().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                .check(classes);
    }
}
