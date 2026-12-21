package br.com.farmaciasaoluis.comum.web;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.InitBinder;

/** Filtros da URL (?search=...&start=...): sem espaços nas pontas, e vazio vira null (= filtro não informado). */
@ControllerAdvice
public class ParametrosDaUrl {

    @InitBinder
    public void limparTextos(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }
}
