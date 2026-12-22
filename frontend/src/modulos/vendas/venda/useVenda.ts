import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useAcao } from '@/comum/hooks/useAcao'
import { formatarCpf, normalizarCpf } from '@/comum/utils/cpf'
import { mensagemDoErro } from '@/comum/utils/erros'
import type { ClienteResponse } from '@/modulos/clientes'
import { faltaNaReceita, receitaVazia, type DadosDaReceita } from '@/modulos/controlados'
import { produtosApi, type ProdutoResponse } from '@/modulos/produtos'
import { campanhasApi, vendasApi } from '../api'
import type { CampanhaResponse, VendaRegistradaResponse } from '../tipos'
import { calcularItem, calcularTotais } from './calculos'
import type { Etapa } from './etapas/etapas'
import type { FormaDePagamento } from './formas'
import { montarVenda } from './pedido'
import { useBuscaDeProdutos } from './useBuscaDeProdutos'
import { useCarrinho } from './useCarrinho'
import { useClienteDaVenda } from './useClienteDaVenda'
import { usePagamento } from './usePagamento'

/**
 * A venda inteira e a passagem de uma etapa para a outra. Cada assunto tem o seu hook: a busca (useBuscaDeProdutos),
 * os itens (useCarrinho), o cliente (useClienteDaVenda) e o pagamento (usePagamento); aqui eles se juntam.
 */
export const useVenda = () => {
  const { busy, error, setError, run } = useAcao()
  const cartRef = useRef<HTMLDivElement>(null)
  const bodyRef = useRef<HTMLDivElement>(null)
  const busca = useBuscaDeProdutos(setError)
  const carrinho = useCarrinho(setError)
  const cliente = useClienteDaVenda({ run, setError })
  const { customer } = cliente
  const { lines } = carrinho

  const [campaigns, setCampaigns] = useState<CampanhaResponse[]>([])
  const [step, setStep] = useState<Etapa>('itens')
  const [discountMode, setDiscountMode] = useState<'ask' | 'edit'>('ask')
  const [itemDiscounts, setItemDiscounts] = useState(false)
  const [saleDiscount, setSaleDiscount] = useState(0)
  const [prescription, setPrescription] = useState<DadosDaReceita>(receitaVazia)
  const [prescriptionPresented, setPrescriptionPresented] = useState(false)
  const [done, setDone] = useState<VendaRegistradaResponse | null>(null)

  const carregarCampanhas = useCallback(() =>
    campanhasApi.ativas().then(setCampaigns).catch((erro: unknown) => setError(mensagemDoErro(erro))), [setError])
  useEffect(() => { void carregarCampanhas() }, [carregarCampanhas])
  const { inputRef: searchRef } = busca
  useEffect(() => { searchRef.current?.focus() }, [searchRef])

  // ---- Totais (espelham o cálculo do servidor) ----
  const items = useMemo(() => lines.map((line) => calcularItem(line, campaigns)), [lines, campaigns])
  const totais = useMemo(() => calcularTotais(items, saleDiscount), [items, saleDiscount])
  const pagamento = usePagamento(totais.total, bodyRef)

  // ---- Etapas ----
  /** Receita que fica na farmácia (controlados e antimicrobianos) e receita que só precisa ser apresentada. */
  const retained = lines.filter((l) => l.product.retainsPrescription || l.product.controlList)
  const presented = lines.filter((l) => l.product.requiresPrescription && !l.product.retainsPrescription && !l.product.controlList)
  const needsPrescription = retained.length > 0 || presented.length > 0
  const steps: Etapa[] = ['itens', 'cliente', ...(needsPrescription ? ['receita' as const] : []), 'desconto', 'pagamento']
  // Se o carrinho esvaziar, ou a receita deixar de ser necessária, volta para um passo que existe.
  const currentStep: Etapa = !lines.length ? 'itens' : step === 'receita' && !needsPrescription ? 'desconto' : step
  if (currentStep !== step) setStep(currentStep)
  const stepIndex = steps.indexOf(currentStep)
  const finishing = Boolean(done) && lines.length === 0

  const goTo = (next: Etapa, buyer = customer) => {
    setError('')
    if (next === 'receita' && buyer && !prescription.buyerName && !prescription.buyerDocument) {
      // Quem compra costuma ser o próprio cliente: já deixa nome e CPF preenchidos.
      setPrescription({ ...prescription, buyerName: buyer.name, buyerDocumentType: 'CPF', buyerDocument: formatarCpf(buyer.cpf) })
    }
    setStep(next)
    if (next === 'itens') setTimeout(busca.focus, 0)
  }
  const goToNextStep = (buyer = customer) => {
    const following = steps[stepIndex + 1]
    if (following) goTo(following, buyer)
  }

  /** O que falta na receita, seja ela retida ou só apresentada; null quando está tudo certo (ou nem precisa de receita). */
  const pendenciaDaReceita = (): string | null => {
    if (retained.length) return faltaNaReceita(prescription)
    return presented.length && !prescriptionPresented ? 'Confirme se a receita foi apresentada.' : null
  }

  /** Enter ou F2: confere a etapa atual e segue. */
  const next = () => {
    if (step === 'itens' && !lines.length) return
    if (step === 'receita') {
      const pendencia = pendenciaDaReceita()
      if (pendencia) { setError(pendencia); return }
    }
    if (step === 'cliente' && !customer) {
      // F2 no meio do cadastro faz a ação da tela (buscar ou cadastrar) em vez de pular o cliente.
      if (cliente.mode === 'cpf' && normalizarCpf(cliente.cpf).length === 11) void lookupCustomer()
      else if (cliente.mode === 'register') void registerCustomer()
      else withoutCustomer()
      return
    }
    goToNextStep()
  }

  /** Voltar desfaz uma pergunta por vez: primeiro dentro da etapa, depois a etapa anterior. */
  const back = () => {
    setError('')
    if (step === 'cliente' && cliente.voltar()) return
    if (step === 'desconto' && discountMode === 'edit') { setDiscountMode('ask'); return }
    if (stepIndex > 0) goTo(steps[stepIndex - 1])
  }

  // ---- Itens ----
  const add = (product: ProdutoResponse, quantity = 1) => {
    setDone(null)
    setError('')
    carrinho.add(product, quantity)
    busca.setSearch('') // libera a busca para a próxima bipada
    busca.focus()
  }

  /** Enter na busca: lança o produto; com a busca vazia, segue a venda. */
  const confirmSearch = async () => {
    const { term, quantity, highlighted } = busca
    if (!term) {
      if (highlighted) add(highlighted, quantity)
      else if (lines.length) next()
      else if (done) newSale()
      return
    }
    try {
      const { product, codigoDesconhecido } = await busca.escolher()
      if (product) add(product, quantity)
      else if (codigoDesconhecido) { setError(`Código ${term} não cadastrado. Cadastre em Estoque → Tabela ANVISA.`); busca.setSearch('') }
      else setError(`Nenhum produto encontrado para “${term}”.`)
    } catch (erro) {
      // Falha na busca não é produto que não existe: o que foi digitado fica, para tentar de novo.
      setError(mensagemDoErro(erro))
    }
  }

  // ---- Cliente ----
  /** Segue com o cliente (ou sem, se null); undefined quer dizer que a pergunta continua aberta. */
  const seguirCom = (buyer: ClienteResponse | null | undefined) => { if (buyer !== undefined) goToNextStep(buyer) }
  const lookupCustomer = async () => { seguirCom(await cliente.procurar()) }
  const registerCustomer = async () => { seguirCom(await cliente.cadastrar()) }
  const withoutCustomer = () => { seguirCom(cliente.semCliente()) }
  const startRegister = () => { setError(''); cliente.setMode('register') }

  // ---- Receita ----
  const confirmPrescription = () => { setPrescriptionPresented(true); goToNextStep() }
  const removePrescriptionItems = () => carrinho.removeProducts(presented.map((l) => l.product.id))

  // ---- Desconto ----
  const noDiscount = () => { setSaleDiscount(0); setItemDiscounts(false); carrinho.clearDiscounts(); setDiscountMode('ask'); goToNextStep() }
  const pickDiscount = (value: number) => { setSaleDiscount(value); goToNextStep() }

  // ---- Pagamento ----
  const chooseMethod = (method: FormaDePagamento) => { setError(''); pagamento.chooseMethod(method) }

  const finish = async () => {
    if (busy || !lines.length) return
    setError('')
    const problema = pagamento.conferir()
    if (problema) {
      setError(problema)
      if (pagamento.method === 'dinheiro') pagamento.receivedRef.current?.focus()
      return
    }
    if (pendenciaDaReceita()) { goTo('receita'); return }
    const { method } = pagamento
    if (!method) return
    const sale = await run(() => vendasApi.registrar(montarVenda({
      customerId: customer?.id, items, saleDiscount, total: totais.total, payment: { ...pagamento, method },
      prescription: retained.length ? prescription : undefined,
      prescriptionPresented: presented.length && !retained.length ? prescriptionPresented : undefined
    })))
    if (sale) {
      setDone(sale)
      reset()
      busca.recarregar()
      // A próxima bipada já começa outra venda.
      setTimeout(busca.focus, 0)
    } else {
      // Preço, campanha ou estoque podem ter mudado: recarrega para a próxima tentativa.
      void refreshCart()
    }
  }

  /** Recarrega preço, estoque e campanhas dos itens. A tela já mostra por que a venda falhou: um erro aqui não o encobre. */
  const refreshCart = async () => {
    const [products, active] = await Promise.all([
      Promise.all(lines.map((line) => produtosApi.buscar(line.product.id).catch(() => null))),
      campanhasApi.ativas().catch(() => null)
    ])
    carrinho.updateProducts(products.filter((product) => product !== null))
    if (active) setCampaigns(active)
  }

  const reset = () => {
    carrinho.clear(); setStep('itens')
    setSaleDiscount(0); setItemDiscounts(false); setDiscountMode('ask')
    pagamento.limpar()
    cliente.semCliente()
    setPrescription(receitaVazia); setPrescriptionPresented(false)
  }
  const newSale = () => { setDone(null); setError(''); busca.focus() }

  /** Ao entrar no carrinho (F3), volta para a etapa dos itens. */
  const focusCart = () => {
    if (!lines.length) return
    if (step !== 'itens') goTo('itens')
    setTimeout(() => cartRef.current?.focus(), 0)
  }

  // Ao trocar de pergunta, o cursor vai para o primeiro campo ou opção, para tudo seguir pelo teclado.
  const hasCustomer = Boolean(customer)
  const cash = pagamento.method === 'dinheiro'
  const { receivedRef } = pagamento
  useEffect(() => {
    if (step === 'itens') return
    const timer = setTimeout(() => {
      const body = bodyRef.current
      if (!body || body.contains(document.activeElement)) return
      if (step === 'pagamento' && cash) { receivedRef.current?.focus(); return }
      body.querySelector<HTMLElement>('.pdv-method.active, .pdv-chip.active, .pdv-choice, .pdv-chip, input:not([type=checkbox]), select, .pdv-method')?.focus()
    }, 0)
    return () => clearTimeout(timer)
    // A forma de pagamento fica de fora: quem escolhe a forma já leva o cursor para o lugar certo (chooseMethod).
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [step, cliente.mode, discountMode, hasCustomer])

  return {
    busy, error, setError, run, busca, carrinho, campaigns, items, totais,
    step: currentStep, steps, stepIndex, finishing, done, goTo, next, back, add, confirmSearch, newSale, finish, focusCart,
    cliente: {
      customer, mode: cliente.mode, cpf: cliente.cpf, setCpf: cliente.setCpf, newCustomer: cliente.newCustomer, setNewCustomer: cliente.setNewCustomer,
      lookupCustomer, registerCustomer, startRegister, withoutCustomer, changeCustomer: cliente.trocar
    },
    receita: { retained, presented, prescription, setPrescription, prescriptionPresented, confirmPrescription, removePrescriptionItems },
    desconto: { mode: discountMode, setMode: setDiscountMode, itemDiscounts, setItemDiscounts, saleDiscount, setSaleDiscount, noDiscount, pickDiscount },
    pagamento: { ...pagamento, chooseMethod },
    refs: { received: receivedRef, cart: cartRef, body: bodyRef }
  }
}

/** Tudo o que as etapas da venda recebem. */
export type Venda = ReturnType<typeof useVenda>
