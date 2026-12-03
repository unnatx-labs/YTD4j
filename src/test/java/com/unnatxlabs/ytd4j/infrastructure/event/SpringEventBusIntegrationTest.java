package com.unnatxlabs.ytd4j.infrastructure.event;

import com.unnatxlabs.ytd4j.application.port.in.GetAppMetadataUseCase;
import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.model.AppMetadata;
import com.unnatxlabs.ytd4j.infrastructure.config.AppConfig;
import com.unnatxlabs.ytd4j.ui.edt.SwingEdtEventBridge;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import javax.swing.SwingUtilities;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class SpringEventBusIntegrationTest {

    @Test
    void wiresSpringContextAndDeliversDomainEventsOnSwingEdt() throws Exception {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            GetAppMetadataUseCase metadataUseCase = context.getBean(GetAppMetadataUseCase.class);
            AppMetadata metadata = metadataUseCase.getAppMetadata();

            assertThat(metadata.name()).isEqualTo("YTD4j");
            assertThat(metadata.organization()).isEqualTo("unnatx-labs");
            assertThat(metadata.version()).isNotBlank().doesNotContain("${");

            EventBusPort eventBus = context.getBean(EventBusPort.class);
            SwingEdtEventBridge bridge = context.getBean(SwingEdtEventBridge.class);

            CompletableFuture<StatusMessageEvent> received = new CompletableFuture<>();
            AtomicBoolean deliveredOnEdt = new AtomicBoolean(false);

            try (AutoCloseable ignored = bridge.subscribe(StatusMessageEvent.class, event -> {
                deliveredOnEdt.set(SwingUtilities.isEventDispatchThread());
                received.complete(event);
            })) {
                eventBus.publish(StatusMessageEvent.success("Bootstrap OK"));

                StatusMessageEvent result = received.get(5, TimeUnit.SECONDS);
                assertThat(result.message()).isEqualTo("Bootstrap OK");
                assertThat(result.level()).isEqualTo(StatusMessageEvent.Level.SUCCESS);
                assertThat(deliveredOnEdt.get()).isTrue();
            }
        }
    }
}
