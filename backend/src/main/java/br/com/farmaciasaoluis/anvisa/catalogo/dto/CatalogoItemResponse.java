package br.com.farmaciasaoluis.anvisa.catalogo.dto;

import java.math.BigDecimal;

import org.jspecify.annotations.Nullable;

/**
 * Uma apresentação da lista da CMED, com a situação do registro na ANVISA e o produto da farmácia
 * que tem o mesmo código de barras (productId/productNameInStore, quando existe).
 */
public record CatalogoItemResponse(
    String ggrem,
    @Nullable String ean1,
    @Nullable String ean2,
    @Nullable String ean3,
    @Nullable String registration,
    String productName,
    @Nullable String presentation,
    @Nullable String substance,
    @Nullable String laboratory,
    @Nullable String therapeuticClass,
    @Nullable String productType,
    @Nullable String priceRegime,
    @Nullable BigDecimal pf,
    @Nullable BigDecimal pmc,
    @Nullable BigDecimal icmsRate,
    Boolean icmsExempt,
    Boolean hospitalOnly,
    @Nullable String tarja,
    @Nullable Boolean marketedLastYear,
    @Nullable String registrationStatus,
    @Nullable String registrationExpiresOn,
    @Nullable String controlList,
    @Nullable String productId,
    @Nullable String productNameInStore) {
}
