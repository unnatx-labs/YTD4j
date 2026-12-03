package com.unnatxlabs.ytd4j.application.service;

import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.application.port.out.SettingsRepositoryPort;
import com.unnatxlabs.ytd4j.domain.event.DomainEvent;
import com.unnatxlabs.ytd4j.domain.event.SettingsUpdatedEvent;
import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.event.ThemeChangedEvent;
import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.AppTheme;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SettingsServiceTest {

    @Mock
    private SettingsRepositoryPort repository;

    @Mock
    private EventBusPort eventBus;

    @Test
    void persistsUpdatedSettingsAndPublishesDomainEvents() {
        AppSettings initial = AppSettings.defaults("/downloads");
        when(repository.load()).thenReturn(initial);

        SettingsService service = new SettingsService(repository, eventBus);
        AppSettings updated = initial.withTheme(AppTheme.LIGHT);

        service.updateSettings(updated);

        verify(repository).save(updated);
        assertThat(service.getSettings()).isEqualTo(updated);

        ArgumentCaptor<DomainEvent> eventCaptor = ArgumentCaptor.forClass(DomainEvent.class);
        verify(eventBus, atLeastOnce()).publish(eventCaptor.capture());

        List<DomainEvent> published = eventCaptor.getAllValues();
        assertThat(published).anySatisfy(e -> assertThat(e).isInstanceOf(SettingsUpdatedEvent.class));
        assertThat(published).anySatisfy(e -> {
            assertThat(e).isInstanceOf(ThemeChangedEvent.class);
            assertThat(((ThemeChangedEvent) e).theme()).isEqualTo(AppTheme.LIGHT);
        });
        assertThat(published).anySatisfy(e -> assertThat(e).isInstanceOf(StatusMessageEvent.class));
    }
}
