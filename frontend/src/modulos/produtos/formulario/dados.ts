import { escreverDecimal } from '@/comum/utils/formato'
import type { RascunhoResponse } from '@/modulos/anvisa'
import type { ProdutoRequest, ProdutoResponse } from '../tipos'

export const produtoVazio = {
  name: '', activeIngredient: '', concentration: '', presentation: '', manufacturer: '', barcode: '', sku: '',
  categoryId: '', unitOfMeasure: 'UN', salePrice: '', pmc: '', minimumStock: '0', alertDaysBeforeExpiry: '30',
  anvisaRegistration: '', drugType: '', tarja: '', controlList: '', requiresPrescription: false, retainsPrescription: false,
  ncm: '', cest: '', taxOrigin: '', active: true
}

export type DadosDoFormulario = typeof produtoVazio

export const doProduto = (product: ProdutoResponse): DadosDoFormulario => ({
  name: product.name, activeIngredient: product.activeIngredient ?? '', concentration: product.concentration ?? '',
  presentation: product.presentation ?? '', manufacturer: product.manufacturer ?? '', barcode: product.barcode ?? '', sku: product.sku,
  categoryId: product.categoryId, unitOfMeasure: product.unitOfMeasure, salePrice: escreverDecimal(product.salePrice), pmc: escreverDecimal(product.pmc),
  minimumStock: String(product.minimumStock), alertDaysBeforeExpiry: String(product.alertDaysBeforeExpiry),
  anvisaRegistration: product.anvisaRegistration ?? '', drugType: product.drugType ?? '', tarja: product.tarja ?? '',
  controlList: product.controlList ?? '', requiresPrescription: product.requiresPrescription, retainsPrescription: product.retainsPrescription,
  ncm: product.ncm ?? '', cest: product.cest ?? '', taxOrigin: product.taxOrigin === null ? '' : String(product.taxOrigin), active: product.active
})

/** Do formulário para a API: nestes campos, vazio quer dizer "não informado". */
export const paraRequest = (form: DadosDoFormulario): ProdutoRequest => ({
  ...form, pmc: form.pmc || null, drugType: form.drugType || null, tarja: form.tarja || null, controlList: form.controlList || null,
  ncm: form.ncm || null, cest: form.cest || null, taxOrigin: form.taxOrigin || null, sku: form.sku || null
})

/** Campos que a tabela da ANVISA/CMED preenche (preço de venda, categoria e estoque ficam com a farmácia). */
export const doRascunho = (draft: RascunhoResponse): Partial<DadosDoFormulario> => ({
  name: draft.name ?? '', activeIngredient: draft.activeIngredient ?? '', concentration: draft.concentration ?? '',
  presentation: draft.presentation ?? '', manufacturer: draft.manufacturer ?? '', barcode: draft.barcode ?? '',
  pmc: escreverDecimal(draft.pmc),
  anvisaRegistration: draft.anvisaRegistration ?? '', drugType: draft.drugType ?? '', tarja: draft.tarja ?? '',
  controlList: draft.controlList ?? '', requiresPrescription: Boolean(draft.requiresPrescription),
  retainsPrescription: Boolean(draft.retainsPrescription)
})

/** O que cada aba do formulário recebe: os dados e como alterar um campo. */
export interface CampoDoFormulario {
  form: DadosDoFormulario
  set: <K extends keyof DadosDoFormulario>(key: K, value: DadosDoFormulario[K]) => void
}
