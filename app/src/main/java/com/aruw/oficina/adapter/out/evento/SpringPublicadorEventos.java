package com.aruw.oficina.adapter.out.evento;

import com.aruw.oficina.application.shared.port.out.PublicadorEventos;
import com.aruw.oficina.domain.shared.AggregateRoot;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
public class SpringPublicadorEventos implements PublicadorEventos {

    private final ApplicationEventPublisher publisher;

    public SpringPublicadorEventos(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publicar(AggregateRoot agregado) {
        agregado.puxarEventos().forEach(publisher::publishEvent);
    }
}
