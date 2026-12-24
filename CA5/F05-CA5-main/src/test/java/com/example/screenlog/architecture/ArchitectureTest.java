package com.example.screenlog.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Starter file for the Architecture Testing part of the assignment.
 * Remove @Disabled after implementing the architecture rules.
 */
@Disabled("TODO: implement the ArchUnit rules, then remove this annotation")
class ArchitectureTest {
    private JavaClasses applicationClasses() {
        return new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.example.screenlog");
    }

    @Test
    void layeredArchitectureIsRespected() {
        // TODO: define the Controllers, Services, Repositories, and Domain layers.
        // TODO: restrict dependencies to the intended direction and prevent access to Controllers.
        // TODO: run the rule against applicationClasses().
    }

    @Test
    void repositoryClassesHaveConsistentNames() {
        // TODO: classes in ..repository.. must have names ending with Repository.
    }

    @Test
    void mvcControllersLiveInTheControllerPackage() {
        // TODO: classes annotated with @Controller or @RestController must reside in ..web.controller..
    }

    @Test
    void servicesDoNotUseFieldInjection() {
        // TODO: no field declared in ..service.. may be annotated with @Autowired.
    }

    // Add more tests if needed
}
