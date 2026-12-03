package com.ifbiblioteca.demo.usuario;

public enum Perfil {
    ALUNO, PROFESSOR, SERVIDOR, ADMINISTRADOR;

    public static Perfil deClaim(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Perfil.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean isBalcao() {
        return this == SERVIDOR || this == ADMINISTRADOR;
    }
}
