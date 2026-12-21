package br.com.farmaciasaoluis.anvisa.catalogo.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Resultado da consulta à tabela: a apresentação, os avisos (registro vencido, uso hospitalar...) e o rascunho do produto. */
public record CatalogoResponse(@JsonUnwrapped CatalogoItemResponse item, List<String> warnings, RascunhoResponse draft) {
}
