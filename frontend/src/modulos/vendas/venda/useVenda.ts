import { useEffect, useMemo, useRef, useState } from 'react'
import { useAcao } from '@/comum/hooks/useAcao'
import { emCentavos } from '@/comum/utils/centavos'
import { cpfValido, formatarCpf, normalizarCpf } from '@/comum/utils/cpf'
import { formatarDinheiro } from '@/comum/utils/formato'
import { clientesApi, type ClienteResponse } from '@/modulos/clientes'
import { faltaNaReceita, receitaVazia, type DadosDaReceita } from '@/modulos/controlados'
import { produtosApi, type ProdutoResponse } from '@/modulos/produtos'
import { campanhasApi, vendasApi } from '../api'
import type { CampanhaResponse, VendaRegistradaResponse } from '../tipos'
import { calcularItem, calcularTotais } from './calculos'
import type { Etapa, ModoDoCliente } from './etapas/etapas'
import type { FormaDePagamento } from './formas'
import { useBuscaDeProdutos } from './useBuscaDeProdutos'
import { useCarrinho } from './useCarrinho'

/** Troco acima de R$ 1.000,00 quase sempre é erro de digitação no valor recebido. */
const TROCO_SUSPEITO = 100_000

const clienteNovo = { name: '', phone: '' }
const pagamentoVazio = { method: null as FormaDePagamento | null, received: '', installments: 1, authorizationCode: '', cardBrand: '' }

/** A venda inteira: carrinho, cliente, receita, desconto, pagamento e a passagem de uma etapa para a outra. */
export const useVenda = () => {
  const { busy, error, setError, run } = useAcao()
  const busca = useBuscaDeProdutos()
  const carrinho = useCarrinho(setError)
  const { lines } = carrinho

  const [campaigns, setCampaigns] = useState<CampanhaResponse[]>([])
  const [step, setStep] = useState<Etapa>('itens')
  const [clientMode, setClientMode] = useState<ModoDoCliente>('cpf')
  const [cpf, setCpf] = useState('')
  const [customer, setCustomer] = useState<ClienteResponse | null>(null)
  const [newCustomer, setNewCustomer] = useState(clienteNovo)
  const [discountMode, setDiscountMode] = useState<'ask' | 'edit'>('ask')
  const [itemDiscounts, setItemDiscounts] = useState(false)
  const [saleDiscount, setSaleDiscount] = useState(0)
  const [payment, setPayment] = useState(pagamentoVazio)
  const [prescription, setPrescription] = useState<DadosDaReceita>(receitaVazia)
  const [prescriptionPresented, setPrescriptionPresented] = useState(false)
  const [done, setDone] = useState<VendaRegistradaResponse | null>(null)
  const receivedRef = useRef<HTMLInputElement>(null)
  const cartRef = useRef<HTMLDivElement>(null)
  const bodyRef = useRef<HTMLDivElement>(null)

  useEffect(() => { void run(async () => setCampaigns(await campanhasApi.ativas())) }, [run])
  const { inputRef: searchRef } = busca
  useEffect(() => { searchRef.current?.focus() }, [searchRef])

  // ---- Totais (espelham o cálculo do servidor) ----
  const items = useMemo(() => lines.map((line) => calcularItem(line, campaigns)), [lines, campaigns])
  const totais = useMemo(() => calcularTotais(items, saleDiscount), [items, saleDiscount])
  const receivedCents = emCentavos(Number(payment.received.replace(/\./g, '').replace(',', '.')) || 0)
  const change = receivedCents - totais.total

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

  /** Enter ou F2: confere a etapa atual e segue. */
  const next = () => {
    if (step === 'itens' && !lines.length) return
    if (step === 'receita') {
      if (retained.length) {
        const missing = faltaNaReceita(prescription)
        if (missing) { setError(missing); return }
      } else if (!prescriptionPresented) { setError('Confirme se a receita foi apresentada.'); return }
    }
    if (step === 'cliente' && !customer) {
      // F2 no meio do cadastro faz a ação da tela (buscar ou cadastrar) em vez de pular o cliente.
      if (clientMode === 'cpf' && normalizarCpf(cpf).length === 11) { void lookupCustomer(); return }
      if (clientMode === 'register') { void registerCustomer(); return }
      withoutCustomer(); return
    }
    goToNextStep()
  }

  /** Voltar desfaz uma pergunta por vez: primeiro dentro da etapa, depois a etapa anterior. */
  const back = () => {
    setError('')
    if (step === 'cliente' && !customer && clientMode === 'register') { setClientMode('askRegister'); return }
    if (step === 'cliente' && !customer && clientMode === 'askRegister') { setClientMode('cpf'); return }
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
    const { product, codigoDesconhecido } = await busca.escolher()
    if (product) add(product, quantity)
    else if (codigoDesconhecido) { setError(`Código ${term} não cadastrado. Cadastre em Estoque → Tabela ANVISA.`); busca.setSearch('') }
    else setError(`Nenhum produto encontrado para “${term}”.`)
  }

  // ---- Cliente ----
  const lookupCustomer = async () => {
    if (!normalizarCpf(cpf)) { withoutCustomer(); return } // Enter com o CPF vazio = continuar sem CPF
    if (!cpfValido(cpf)) { setError('CPF inválido. Confira os números.'); return }
    setError('')
    const found = await run(() => clientesApi.buscarPorCpf(cpf))
    if (found === undefined) return
    if (found) { setCustomer(found); goToNextStep(found) } else setClientMode('askRegister')
  }
  const registerCustomer = async () => {
    if (!cpfValido(cpf)) { setError('CPF inválido. Confira os números.'); return }
    if (!newCustomer.name.trim()) { setError('Informe o nome do cliente.'); return }
    const created = await run(() => clientesApi.cadastrar({ name: newCustomer.name.trim(), cpf: normalizarCpf(cpf), phone: newCustomer.phone.trim() || undefined }))
    if (created) { setCustomer(created); goToNextStep(created) }
  }
  const changeCustomer = () => { setCustomer(null); setCpf(''); setClientMode('cpf') }
  const withoutCustomer = () => { changeCustomer(); setNewCustomer(clienteNovo); goToNextStep(null) }
  const startRegister = () => { setError(''); setClientMode('register') }

  // ---- Receita ----
  const confirmPrescription = () => { setPrescriptionPresented(true); goToNextStep() }
  const removePrescriptionItems = () => carrinho.removeProducts(presented.map((l) => l.product.id))

  // ---- Desconto ----
  const noDiscount = () => { setSaleDiscount(0); setItemDiscounts(false); carrinho.clearDiscounts(); setDiscountMode('ask'); goToNextStep() }
  const pickDiscount = (value: number) => { setSaleDiscount(value); goToNextStep() }

  // ---- Pagamento ----
  const changePayment = (patch: Partial<typeof pagamentoVazio>) => setPayment((current) => ({ ...current, ...patch }))
  const chooseMethod = (method: FormaDePagamento) => {
    changePayment({ method }); setError('')
    // Dinheiro: cursor no valor recebido. Pix e cartão: cursor na forma escolhida, e Enter finaliza.
    setTimeout(() => {
      if (method === 'dinheiro') receivedRef.current?.focus()
      else bodyRef.current?.querySelector<HTMLElement>('.pdv-method[aria-checked="true"]')?.focus()
    }, 0)
  }

  const finish = async () => {
    const { method, received, installments, cardBrand, authorizationCode } = payment
    const card = method === 'debito' || method === 'credito'
    setError('')
    if (!lines.length) return
    if (!method) { setError('Escolha a forma de pagamento.'); return }
    const cashCents = received.trim() ? receivedCents : totais.total
    const checkCash = (message: string) => { setError(message); receivedRef.current?.focus() }
    if (method === 'dinheiro' && cashCents < totais.total) { checkCash('O valor recebido é menor que o total.'); return }
    if (method === 'dinheiro' && change > TROCO_SUSPEITO) { checkCash(`Confira o valor recebido: o troco daria ${formatarDinheiro(change / 100)}.`); return }
    if (retained.length ? faltaNaReceita(prescription) : presented.length && !prescriptionPresented) { goTo('receita'); return }
    const sale = await run(() => vendasApi.registrar({
      customerId: customer?.id,
      items: items.map((l) => ({
        productId: l.product.id, quantity: l.quantity, discountPercent: l.discountPercent,
        campaignId: l.campaign?.id ?? null, expectedSalePrice: l.product.salePrice
      })),
      saleDiscountPercent: saleDiscount,
      paymentMethod: method,
      cashReceived: method === 'dinheiro' ? cashCents / 100 : undefined,
      installments: method === 'credito' ? installments : undefined,
      cardBrand: card ? cardBrand || undefined : undefined,
      authorizationCode: method !== 'dinheiro' ? authorizationCode || undefined : undefined,
      prescription: retained.length ? prescription : undefined,
      prescriptionPresented: presented.length && !retained.length ? prescriptionPresented : undefined
    }))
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

  /** Recarrega preço e estoque dos itens do carrinho (depois de uma tentativa de venda que falhou). */
  const refreshCart = async () => {
    const fresh = await Promise.all(lines.map((line) => produtosApi.buscar(line.product.id).catch(() => null)))
    carrinho.updateProducts(fresh.filter((product) => product !== null))
    setCampaigns(await campanhasApi.ativas())
  }

  const reset = () => {
    carrinho.clear(); setStep('itens')
    setSaleDiscount(0); setItemDiscounts(false); setDiscountMode('ask')
    setPayment(pagamentoVazio)
    changeCustomer(); setNewCustomer(clienteNovo)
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
  const cash = payment.method === 'dinheiro'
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
  }, [step, clientMode, discountMode, hasCustomer])

  return {
    busy, error, setError, run, busca, carrinho, campaigns, items, totais,
    step: currentStep, steps, stepIndex, finishing, done, goTo, next, back, add, confirmSearch, newSale, finish, focusCart,
    cliente: { customer, mode: clientMode, cpf, setCpf, newCustomer, setNewCustomer, lookupCustomer, registerCustomer, startRegister, withoutCustomer, changeCustomer },
    receita: { retained, presented, prescription, setPrescription, prescriptionPresented, confirmPrescription, removePrescriptionItems },
    desconto: { mode: discountMode, setMode: setDiscountMode, itemDiscounts, setItemDiscounts, saleDiscount, setSaleDiscount, noDiscount, pickDiscount },
    pagamento: { ...payment, change, receivedCents, changePayment, chooseMethod },
    refs: { received: receivedRef, cart: cartRef, body: bodyRef }
  }
}

/** Tudo o que as etapas da venda recebem. */
export type Venda = ReturnType<typeof useVenda>
