package br.com.farmaciasaoluis.comum.validacao;

/** Expressões usadas nas validações dos Requests (@Pattern). */
public final class Formatos {

    /** Identificador (UUID), como 3f2b...-...: o formato dos ids de todas as tabelas. */
    public static final String UUID = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$";

    private Formatos() {
    }
}
