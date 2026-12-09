package com.woodlogix.desktop;

import com.woodlogix.desktop.server.LocalServerLifecycle;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class AppLauncherTest {
    @Test
    void startWindowFailureClosesResourcesAndPreservesOriginalFailure() {
        AppLauncher launcher = new AppLauncher();
        ConfigurableApplicationContext desktopContext =
                mock(ConfigurableApplicationContext.class);
        LocalServerLifecycle serverLifecycle = mock(LocalServerLifecycle.class);
        doThrow(new IllegalStateException("server close failed"))
                .when(serverLifecycle).close();

        Properties properties = new Properties();
        properties.setProperty("woodlogix.ui.locale", "pt-BR");
        ReflectionTestUtils.setField(launcher, "applicationContext", desktopContext);
        ReflectionTestUtils.setField(launcher, "serverLifecycle", serverLifecycle);
        ReflectionTestUtils.setField(launcher, "applicationProperties", properties);

        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> launcher.start(null));

        verify(desktopContext).close();
        verify(serverLifecycle).close();
        assertTrue(failure.getSuppressed().length > 0);

        launcher.stop();
        verify(desktopContext, times(1)).close();
        verify(serverLifecycle, times(1)).close();
    }

    @Test
    void stopAlwaysClosesServerWhenDesktopContextCloseFails() {
        AppLauncher launcher = new AppLauncher();
        ConfigurableApplicationContext desktopContext =
                mock(ConfigurableApplicationContext.class);
        LocalServerLifecycle serverLifecycle = mock(LocalServerLifecycle.class);
        doThrow(new IllegalStateException("desktop close failed"))
                .when(desktopContext).close();
        ReflectionTestUtils.setField(launcher, "applicationContext", desktopContext);
        ReflectionTestUtils.setField(launcher, "serverLifecycle", serverLifecycle);

        assertThrows(IllegalStateException.class, launcher::stop);

        verify(desktopContext).close();
        verify(serverLifecycle).close();
    }
}
