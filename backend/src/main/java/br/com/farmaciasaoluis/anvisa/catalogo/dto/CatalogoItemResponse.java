package br.com.farmaciasaoluis.anvisa.catalogo.dto;

/**
 * Uma apresentação da lista da CMED, com a situação do registro na ANVISA e o produto da farmácia
 * que tem o mesmo código de barras (productId/productNameInStore, quando existe).
 */
public record CatalogoItemResponse(
    String ggrem,
    String ean1,
    String ean2,
    String ean3,
    String registration,
    String productName,
    String presentation,
    String substance,
    String laboratory,
    String therapeuticClass,
    String productType,
    String priceRegime,
    Double pf,
    Double pmc,
    Double icmsRate,
    Boolean icmsExempt,
    Boolean hospitalOnly,
    String tarja,
    Boolean marketedLastYear,
    String registrationStatus,
    String registrationExpiresOn,
    String controlList,
    String productId,
    String productNameInStore) {
}
