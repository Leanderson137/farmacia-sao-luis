-- 007_produtos_da_tabela: cadastro em massa a partir da lista da CMED.
--
-- catalog_ggrem liga o produto à apresentação da lista (código GGREM).
-- catalog_sale_price guarda o preço de venda que veio da tabela: ao importar uma lista nova, o preço
-- só é atualizado se continuar igual a ele (ou seja, se ninguém o alterou à mão).

ALTER TABLE products ADD COLUMN catalog_ggrem TEXT;
ALTER TABLE products ADD COLUMN catalog_sale_price NUMERIC(12, 2);
CREATE UNIQUE INDEX products_catalog_ggrem_unique ON products (catalog_ggrem) WHERE catalog_ggrem IS NOT NULL;
