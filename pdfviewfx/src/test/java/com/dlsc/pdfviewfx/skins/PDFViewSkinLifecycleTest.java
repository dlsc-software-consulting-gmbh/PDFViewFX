package com.dlsc.pdfviewfx.skins;

import com.dlsc.pdfviewfx.PDFView;
import javafx.application.Platform;
import javafx.concurrent.Service;
import javafx.concurrent.Worker;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PDFViewSkinLifecycleTest {

    private static boolean javafxStarted;

    @BeforeClass
    public static void startJavaFX() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        assertTrue("JavaFX toolkit did not start", started.await(10, TimeUnit.SECONDS));
        javafxStarted = true;
    }

    @AfterClass
    public static void stopJavaFX() {
        if (javafxStarted) {
            Platform.exit();
        }
    }

    @Test
    public void disposePreventsRenderServicesFromRestarting() throws Exception {
        AtomicReference<List<Service<?>>> renderServices = new AtomicReference<>();
        AtomicReference<Throwable> uncaughtException = new AtomicReference<>();
        AtomicReference<Thread.UncaughtExceptionHandler> previousHandler = new AtomicReference<>();
        AtomicReference<Thread> fxThread = new AtomicReference<>();

        FutureTask<Void> disposeAndTriggerRestart = new FutureTask<>(() -> {
            PDFView view = new PDFView();
            PDFViewSkin skin = new PDFViewSkin(view);

            Field renderServicesField = PDFViewSkin.class.getDeclaredField("renderServices");
            renderServicesField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Collection<Service<?>> services = (Collection<Service<?>>) renderServicesField.get(skin);
            assertFalse(services.isEmpty());
            renderServices.set(new ArrayList<>(services));

            Field executorField = PDFViewSkin.class.getDeclaredField("executorService");
            executorField.setAccessible(true);
            ExecutorService executor = (ExecutorService) executorField.get(skin);
            skin.dispose();
            assertTrue(executor.isShutdown());

            fxThread.set(Thread.currentThread());
            previousHandler.set(fxThread.get().getUncaughtExceptionHandler());
            fxThread.get().setUncaughtExceptionHandler((thread, exception) -> uncaughtException.set(exception));
            view.setPage(view.getPage() + 1);
            return null;
        });

        Platform.runLater(disposeAndTriggerRestart);
        disposeAndTriggerRestart.get(10, TimeUnit.SECONDS);

        FutureTask<Void> verifyNoRestart = new FutureTask<>(() -> {
            try {
                assertNull(uncaughtException.get());
                assertFalse(renderServices.get().stream().anyMatch(service -> service.getState() == Worker.State.FAILED));
            } finally {
                fxThread.get().setUncaughtExceptionHandler(previousHandler.get());
            }
            return null;
        });
        Platform.runLater(verifyNoRestart);
        verifyNoRestart.get(10, TimeUnit.SECONDS);
    }
}
