package com.aruw.oficina.domain.shared;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class AggregateRoot {

    private final List<DomainEvent> eventos = new ArrayList<>();

    protected void registrarEvento(DomainEvent evento) {
        eventos.add(evento);
    }

    public List<DomainEvent> puxarEventos() {
        List<DomainEvent> pendentes = List.copyOf(eventos);
        eventos.clear();
        return pendentes;
    }

    public List<DomainEvent> eventosPendentes() {
        return Collections.unmodifiableList(eventos);
    }
}
