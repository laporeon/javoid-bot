package com.laporeon.javoid.helpers.enums;

import java.awt.*;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public enum ColorRole {
    ROXO("Void", 0xB32DFB),
    AZUL("Cobalto", 0x2554E8),
    AZUL_DODGER("Dodger", 0x1E90FF),
    LARANJA("SucoDeLarangela", 0xFFA500),
    ROSA("Rosa", 0xFF69B4),
    VERDE("Verde", 0x98FB98);

    public static final Set<String> ROLE_NAMES =
            Arrays.stream(values()).map(ColorRole::roleName).collect(Collectors.toSet());

    private final String roleName;
    private final int rgb;

    ColorRole(String roleName, int rgb) {
        this.roleName = roleName;
        this.rgb = rgb;
    }

    public String roleName() {
        return roleName;
    }

    public Color color() {
        return new Color(rgb);
    }

    public static Optional<ColorRole> fromValue(String value) {
        return Arrays.stream(values()).filter(c -> c.name().equals(value)).findFirst();
    }
}
