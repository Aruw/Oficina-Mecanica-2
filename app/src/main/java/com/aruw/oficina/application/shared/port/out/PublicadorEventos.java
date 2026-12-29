package com.aruw.oficina.application.shared.port.out;

import com.aruw.oficina.domain.shared.AggregateRoot;

public interface PublicadorEventos {

    void publicar(AggregateRoot agregado);
}
