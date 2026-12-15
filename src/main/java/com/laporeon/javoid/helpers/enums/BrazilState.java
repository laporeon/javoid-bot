package com.laporeon.javoid.helpers.enums;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public enum BrazilState {
    AC("Acre"),
    AL("Alagoas"),
    AP("Amapá"),
    AM("Amazonas"),
    BA("Bahia"),
    CE("Ceará"),
    DF("Distrito Federal"),
    ES("Espírito Santo"),
    GO("Goiás"),
    MA("Maranhão"),
    MT("Mato Grosso"),
    MS("Mato Grosso do Sul"),
    MG("Minas Gerais"),
    PA("Pará"),
    PB("Paraíba"),
    PR("Paraná"),
    PE("Pernambuco"),
    PI("Piauí"),
    RJ("Rio de Janeiro"),
    RN("Rio Grande do Norte"),
    RS("Rio Grande do Sul"),
    RO("Rondônia"),
    RR("Roraima"),
    SC("Santa Catarina"),
    SP("São Paulo"),
    SE("Sergipe"),
    TO("Tocantins");

    private static final Map<String, BrazilState> LOOKUP = Arrays.stream(values())
            .flatMap(state ->
                    Stream.of(Map.entry(normalize(state.name()), state), Map.entry(normalize(state.fullName), state)))
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

    private final String fullName;

    BrazilState(String fullName) {
        this.fullName = fullName;
    }

    public String fullName() {
        return fullName;
    }

    public String uf() {
        return name();
    }

    public static Optional<BrazilState> find(String input) {
        if (input == null || input.isBlank()) return Optional.empty();
        return Optional.ofNullable(LOOKUP.get(normalize(input.trim())));
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }
}
