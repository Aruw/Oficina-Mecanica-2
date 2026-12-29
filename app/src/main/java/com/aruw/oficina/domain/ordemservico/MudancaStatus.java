package com.aruw.oficina.domain.ordemservico;

import java.time.Instant;

public record MudancaStatus(StatusOrdemServico status, Instant dataHora) {
}
