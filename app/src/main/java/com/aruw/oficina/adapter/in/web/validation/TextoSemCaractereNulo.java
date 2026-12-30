package com.aruw.oficina.adapter.in.web.validation;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;
import org.springframework.boot.jackson.JsonComponent;

import java.io.IOException;

/** Recusa textos com o caractere nulo (U+0000), que o PostgreSQL não armazena: a resposta é 400 em vez de 500. */
@JsonComponent
public class TextoSemCaractereNulo extends StringDeserializer {

    private static final char NULO = 0;

    @Override
    public String deserialize(JsonParser parser, DeserializationContext contexto) throws IOException {
        String texto = super.deserialize(parser, contexto);
        if (texto != null && texto.indexOf(NULO) >= 0) {
            throw contexto.weirdStringException(texto, String.class, "caractere nulo não é permitido");
        }
        return texto;
    }
}
