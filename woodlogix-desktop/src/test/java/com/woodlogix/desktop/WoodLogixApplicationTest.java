package com.woodlogix.desktop;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import static org.junit.jupiter.api.Assertions.assertFalse;

class WoodLogixApplicationTest {
    @Test
    void desktopContextDoesNotCreatePersistenceBeans() {
        try (ConfigurableApplicationContext context =
                     new SpringApplicationBuilder(WoodLogixApplication.class)
                             .web(WebApplicationType.NONE)
                             .run("--spring.main.banner-mode=off",
                                     "--logging.level.root=OFF",
                                     "--logging.file.name=")) {
            assertFalse(context.containsBean("dataSource"));
            assertFalse(context.containsBean("entityManagerFactory"));
            assertFalse(context.containsBean("flyway"));
        }
    }
}
