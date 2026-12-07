package com.woodlogix.desktop;

import com.woodlogix.desktop.server.LocalServerLifecycle;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AppLauncherTest {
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
