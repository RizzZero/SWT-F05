package com.example.screenlog.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

class ArchitectureTest {

    private JavaClasses applicationClasses() {
        return new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.example.screenlog");
    }

    @Test
    void layeredArchitectureIsRespected() {
        layeredArchitecture()
                .consideringOnlyDependenciesInLayers()
                .layer("Controller").definedBy("..web.controller..")
                .layer("Service").definedBy("..service..")
                .layer("Repository").definedBy("..repository..")
                .layer("Domain").definedBy("..domain..")

                .whereLayer("Controller")
                .mayNotBeAccessedByAnyLayer()

                .whereLayer("Service")
                .mayOnlyBeAccessedByLayers("Controller")

                .whereLayer("Repository")
                .mayOnlyBeAccessedByLayers("Service")

                .whereLayer("Domain")
                .mayOnlyBeAccessedByLayers(
                        "Controller", "Service", "Repository"
                )

                .check(applicationClasses());
    }

    @Test
    void repositoryClassesHaveConsistentNames() {
        classes()
                .that().resideInAPackage("..repository..")
                .should().haveSimpleNameEndingWith("Repository")
                .check(applicationClasses());
    }

    @Test
    void mvcControllersLiveInTheControllerPackage() {
        classes()
                .that().areAnnotatedWith(Controller.class)
                .or().areAnnotatedWith(RestController.class)
                .should().resideInAPackage("..web.controller..")
                .check(applicationClasses());
    }

    @Test
    void servicesDoNotUseFieldInjection() {
        noFields()
                .that().areDeclaredInClassesThat()
                .resideInAPackage("..service..")
                .should().beAnnotatedWith(Autowired.class)
                .check(applicationClasses());
    }
}