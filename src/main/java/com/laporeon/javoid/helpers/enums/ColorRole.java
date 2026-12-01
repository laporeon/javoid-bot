package com.laporeon.javoid.helpers.enums;

import java.awt.*;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public enum ColorRole {
    ROXO("Roxo Void", 0xB32DFB),
    AZUL("Azul Cobalto", 0x2554E8),
    AZUL_CELESTE("Azul Celeste", 0x87CEFA),
    LARANJA("SucoDeLarangela", 0xFFA500),
    ROSA("Rosa Choque", 0xFF69B4),
    VERDE("Verde Menta", 0x98FB98);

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
