import { FormEvent, KeyboardEvent, ReactNode, useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { ArrowLeft, Banknote, Check, CreditCard, Minus, Plus, Printer, QrCode, ScanBarcode, Trash2, Wallet, X } from 'lucide-react'
import Layout from '@/components/Layout'
import PrescriptionFields, { emptyPrescription, type PrescriptionForm } from '@/screens/vendas/PrescriptionFields'
import { campaignsApi, customersApi, productsApi, salesApi, type Row } from '@/services/adminApi'
import { useAction } from '@/hooks/useApi'
import { formatCpf, isValidCpf, normalizeCpf } from '@/utils/cpf'
import { money } from '@/utils/format'
import { printReceipt } from '@/utils/printReceipt'
import '@/screens/vendas/Sales.css'

type Method = 'dinheiro' | 'pix' | 'debito' | 'credito'
const methods: Array<{ value: Method; label: string; icon: typeof Banknote }> = [
  { value: 'dinheiro', label: 'Dinheiro', icon: Banknote }, { value: 'pix', label: 'Pix', icon: QrCode },
  { value: 'debito', label: 'Débito', icon: Wallet }, { value: 'credito', label: 'Crédito', icon: CreditCard }
]
const methodLabel = (method: Method | null): string => methods.find((m) => m.value === method)?.label ?? ''

/** A venda anda uma pergunta por vez: itens → cliente → receita (se precisar) → desconto → pagamento. */
type Step = 'itens' | 'cliente' | 'receita' | 'desconto' | 'pagamento'
const stepLabels: Record<Step, string> = { itens: 'Itens', cliente: 'Cliente', receita: 'Receita', desconto: 'Desconto', pagamento: 'Pagamento' }
type ClientMode = 'cpf' | 'askRegister' | 'register'

interface Line { product: Row; quantity: number; discountPercent: number }

const cents = (value: number): number => Math.round(Number(value) * 100)
const clampPercent = (value: string | number): number => Math.min(100, Math.max(0, Number(String(value).replace(',', '.')) || 0))

/** Mesma regra do servidor: maior desconto; empate favorece a campanha do produto e a que termina antes. */
const campaignFor = (product: Row, campaigns: Row[]): Row | null => campaigns
  .filter((c) => c.productId === product.id || (c.categoryId && c.categoryId === product.categoryId))
  .sort((a, b) => b.discountPercent - a.discountPercent || Number(Boolean(b.productId)) - Number(Boolean(a.productId)) ||
    new Date(a.endsAt).getTime() - new Date(b.endsAt).getTime())[0] ?? null

const prescriptionMissing = (rx: PrescriptionForm): string | null => {
  const required: Array<[keyof PrescriptionForm, string]> = [
    ['issueDate', 'a data da receita'], ['prescriberName', 'o nome do prescritor'], ['prescriberCouncilNumber', 'o número do conselho'],
    ['prescriberUf', 'a UF do conselho'], ['patientName', 'o nome do paciente'], ['buyerName', 'o nome do comprador'], ['buyerDocument', 'o documento do comprador']
  ]
  const missing = required.find(([key]) => !String(rx[key] ?? '').trim())
  return missing ? `Preencha ${missing[1]}.` : null
}

const Question = ({ title, hint, children }: { title: string; hint?: ReactNode; children: ReactNode }) => (
  <div className="pdv-question">
    <h3>{title}</h3>
    {hint && <p className="pdv-question-hint">{hint}</p>}
    {children}
  </div>
)

const Choice = ({ n, label, detail, onClick, autoFocus, active }: {
  n: number; label: string; detail?: string; onClick: () => void; autoFocus?: boolean; active?: boolean
}) => (
  <button type="button" className={`pdv-choice${active ? ' active' : ''}`} onClick={onClick} autoFocus={autoFocus}>
    <span className="pdv-choice-key">{n}</span>
    <span className="pdv-choice-text"><strong>{label}</strong>{detail && <small>{detail}</small>}</span>
    <kbd className="pdv-enter">Enter</kbd>
  </button>
)

/** Valor em destaque: "R$" pequeno, reais grandes, centavos menores. */
const Amount = ({ cents: value, className }: { cents: number; className?: string }) => {
  const [int, dec] = money(value / 100).replace(/^-?R\$\s?/, '').split(',')
  return <span className={`pdv-amount ${className ?? ''}`}><span className="pdv-amount-cur">R$</span>{value < 0 ? '−' : ''}{int}<span className="pdv-amount-dec">,{dec}</span></span>
}

const Sales = () => {
  const [results, setResults] = useState<Row[]>([])
  const [resultsTerm, setResultsTerm] = useState('')
  const [highlight, setHighlight] = useState(-1)
  const [selectedLine, setSelectedLine] = useState<string | null>(null)
  const [campaigns, setCampaigns] = useState<Row[]>([])
  const [search, setSearch] = useState('')
  const [lines, setLines] = useState<Line[]>([])
  const [step, setStep] = useState<Step>('itens')
  const [clientMode, setClientMode] = useState<ClientMode>('cpf')
  const [cpf, setCpf] = useState('')
  const [customer, setCustomer] = useState<Row | null>(null)
  const [newCustomer, setNewCustomer] = useState({ name: '', phone: '' })
  const [discountMode, setDiscountMode] = useState<'ask' | 'edit'>('ask')
  const [itemDiscounts, setItemDiscounts] = useState(false)
  const [saleDiscount, setSaleDiscount] = useState(0)
  const [method, setMethod] = useState<Method | null>(null)
  const [received, setReceived] = useState('')
  const [installments, setInstallments] = useState(1)
  const [authorizationCode, setAuthorizationCode] = useState('')
  const [cardBrand, setCardBrand] = useState('')
  const [prescription, setPrescription] = useState<PrescriptionForm>(emptyPrescription)
  const [prescriptionPresented, setPrescriptionPresented] = useState(false)
  const [done, setDone] = useState<Row | null>(null)
  const { busy, error, setError, run } = useAction()
  const searchRef = useRef<HTMLInputElement>(null)
  const receivedRef = useRef<HTMLInputElement>(null)
  const resultsRef = useRef<HTMLUListElement>(null)
  const cartRef = useRef<HTMLDivElement>(null)
  const bodyRef = useRef<HTMLDivElement>(null)

  // Com milhares de produtos cadastrados, a busca é feita no servidor (nome, princípio ativo ou código).
  const searchProducts = useCallback(
    (term: string) => productsApi.list({ search: term || undefined, limit: 40, sort: 'stock' }),
    []
  )

  const load = useCallback(async () => {
    const [loadedCampaigns, loadedResults] = await Promise.all([campaignsApi.active(), searchProducts('')])
    setCampaigns(loadedCampaigns)
    setResults(loadedResults)
  }, [searchProducts])

  /** Recarrega preço e estoque dos itens do carrinho (depois de uma tentativa de venda que falhou). */
  const refreshCart = async () => {
    const fresh = await Promise.all(lines.map((line) => productsApi.get(line.product.id).catch(() => null)))
    setLines((current) => current.map((line) => {
      const product = fresh.find((p) => p?.id === line.product.id)
      return product ? { ...line, product } : line
    }))
    setCampaigns(await campaignsApi.active())
  }

  useEffect(() => { void run(load) }, [load, run])
  useEffect(() => { searchRef.current?.focus() }, [])

  // Quantidade digitada antes do produto: "3*dipirona" ou "3*7891234567890" lança 3 unidades.
  const parseSearch = (value: string): { quantity: number; term: string } => {
    const match = /^(\d{1,3})\s*[*xX]\s*(.*)$/.exec(value.trim())
    return match && Number(match[1]) > 0 ? { quantity: Number(match[1]), term: match[2].trim() } : { quantity: 1, term: value.trim() }
  }
  const { quantity: searchQuantity, term: searchTerm } = parseSearch(search)

  useEffect(() => {
    let active = true
    const timer = setTimeout(() => {
      searchProducts(searchTerm).then((rows) => {
        if (!active) return
        setResults(rows); setResultsTerm(searchTerm); setHighlight(searchTerm ? 0 : -1)
      }).catch(() => undefined)
    }, searchTerm ? 180 : 0)
    return () => { active = false; clearTimeout(timer) }
  }, [searchTerm, searchProducts])

  // Mantém o produto destacado visível enquanto anda com as setas.
  useEffect(() => {
    if (highlight >= 0) resultsRef.current?.querySelectorAll('li')[highlight]?.scrollIntoView({ block: 'nearest' })
  }, [highlight])

  const quantityInCart = (id: string): number => lines.find((l) => l.product.id === id)?.quantity ?? 0

  const add = (product: Row, quantity = 1) => {
    setDone(null)
    setError('')
    if (!product.active) {
      setError(`${product.name} está inativo: ainda não teve entrada de estoque. Lance a nota de entrada em Compras.`)
      setSearch('')
      return
    }
    const available = product.availableQuantity - quantityInCart(product.id)
    if (available <= 0) {
      setError(`${product.name}: só há ${product.availableQuantity} unidade(s) válidas em estoque.`)
      setSearch('') // libera a busca para a próxima bipada
      return
    }
    const added = Math.min(quantity, available)
    if (added < quantity) setError(`${product.name}: só havia ${available} unidade(s) disponíveis; lancei ${added}.`)
    setLines((current) => current.some((l) => l.product.id === product.id)
      ? current.map((l) => l.product.id === product.id ? { ...l, quantity: l.quantity + added } : l)
      : [...current, { product, quantity: added, discountPercent: 0 }])
    setSelectedLine(product.id)
    setSearch('')
    searchRef.current?.focus()
  }

  const setQuantity = (id: string, quantity: number) =>
    setLines((current) => current.flatMap((l) => l.product.id !== id ? [l] : quantity <= 0 ? [] : [{ ...l, quantity: Math.min(quantity, l.product.availableQuantity) }]))

  /** Item que + / − / Delete alteram: o escolhido no carrinho ou, se nenhum, o último lançado. */
  const currentLine = (): Line | undefined => lines.find((l) => l.product.id === selectedLine) ?? lines[lines.length - 1]
  const changeLine = (delta: number | 'remove') => {
    const line = currentLine()
    if (!line) return
    setError('')
    if (delta === 'remove') {
      const index = lines.indexOf(line)
      setQuantity(line.product.id, 0)
      const neighbour = lines[index + 1] ?? lines[index - 1]
      setSelectedLine(neighbour?.product.id ?? null)
      return
    }
    if (delta > 0 && line.quantity >= line.product.availableQuantity) {
      setError(`${line.product.name}: só há ${line.product.availableQuantity} unidade(s) válidas em estoque.`)
      return
    }
    if (line.quantity + delta <= 0) return
    setQuantity(line.product.id, line.quantity + delta)
  }
  const moveLine = (delta: number) => {
    if (!lines.length) return
    const index = lines.findIndex((l) => l.product.id === currentLine()?.product.id)
    setSelectedLine(lines[Math.min(lines.length - 1, Math.max(0, index + delta))].product.id)
  }

  const onSearchKey = async (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault()
      const delta = event.key === 'ArrowDown' ? 1 : -1
      setHighlight((current) => Math.min(results.length - 1, Math.max(searchTerm ? 0 : -1, current + delta)))
      return
    }
    // Com a busca vazia, + e − mudam a quantidade do item escolhido e Delete o remove.
    if (!search && (event.key === '+' || event.key === '-' || event.key === 'Delete')) {
      event.preventDefault()
      changeLine(event.key === '+' ? 1 : event.key === '-' ? -1 : 'remove')
      return
    }
    if (event.key === 'Escape') {
      if (search) { event.preventDefault(); event.stopPropagation(); setSearch('') }
      return
    }
    if (event.key !== 'Enter') return
    event.preventDefault()
    const term = searchTerm
    if (!term) {
      if (highlight >= 0 && results[highlight]) add(results[highlight], searchQuantity)
      else if (lines.length) next()
      else if (done) newSale()
      return
    }
    // O leitor de código de barras digita e aperta Enter antes da busca terminar: procura o código direto.
    const exact = results.find((p) => p.barcode === term || p.sku === term) ??
      (/^[\w-]{4,}$/.test(term) && !/\s/.test(term) ? (await productsApi.byBarcode(term).catch(() => ({ product: null }))).product : null)
    if (exact) { add(exact, searchQuantity); return }
    if (/^\d{8,14}$/.test(term)) { setError(`Código ${term} não cadastrado. Cadastre em Estoque → Tabela ANVISA.`); setSearch(''); return }
    // A lista pode estar atrasada em relação ao que foi digitado: busca de novo antes de escolher.
    const list = resultsTerm === term ? results : await searchProducts(term).catch(() => [] as Row[])
    const chosen = list[resultsTerm === term ? Math.max(0, highlight) : 0]
    if (chosen) add(chosen, searchQuantity)
    else setError(`Nenhum produto encontrado para “${term}”.`)
  }

  /** Carrinho pelo teclado (F3): ↑ ↓ escolhem o item, + − mudam a quantidade, Delete remove. */
  const onCartKey = (event: KeyboardEvent<HTMLDivElement>) => {
    const keys: Record<string, () => void> = {
      ArrowDown: () => moveLine(1), ArrowUp: () => moveLine(-1),
      '+': () => changeLine(1), '=': () => changeLine(1), '-': () => changeLine(-1),
      Delete: () => changeLine('remove'), Backspace: () => changeLine('remove'),
      Escape: () => searchRef.current?.focus(), Enter: () => searchRef.current?.focus()
    }
    const action = keys[event.key]
    if (!action) return
    event.preventDefault(); event.stopPropagation()
    action()
  }

  // ---- Totais (espelham o cálculo do servidor) ----
  const priced = lines.map((line) => {
    const price = cents(line.product.salePrice)
    const campaign = campaignFor(line.product, campaigns)
    const campaignPrice = campaign ? Math.round(price * (100 - campaign.discountPercent) / 100) : price
    const gross = price * line.quantity
    const campaignDiscount = (price - campaignPrice) * line.quantity
    const itemDiscount = Math.round((gross - campaignDiscount) * line.discountPercent / 100)
    return { ...line, price, campaign, gross, campaignDiscount, itemDiscount, net: gross - campaignDiscount - itemDiscount }
  })
  const subtotal = priced.reduce((sum, l) => sum + l.gross, 0)
  const campaignDiscount = priced.reduce((sum, l) => sum + l.campaignDiscount, 0)
  const itemDiscount = priced.reduce((sum, l) => sum + l.itemDiscount, 0)
  const saleDiscountValue = Math.round((subtotal - campaignDiscount - itemDiscount) * saleDiscount / 100)
  const total = subtotal - campaignDiscount - itemDiscount - saleDiscountValue
  const manualDiscount = itemDiscount + saleDiscountValue
  const receivedCents = cents(Number(received.replace(/\./g, '').replace(',', '.')) || 0)
  const change = receivedCents - total
  const units = lines.reduce((sum, line) => sum + line.quantity, 0)

  const retained = lines.filter((l) => l.product.retainsPrescription || l.product.controlList)
  const presented = lines.filter((l) => l.product.requiresPrescription && !l.product.retainsPrescription && !l.product.controlList)
  const needsPrescription = retained.length > 0 || presented.length > 0

  const steps: Step[] = ['itens', 'cliente', ...(needsPrescription ? ['receita' as const] : []), 'desconto', 'pagamento']
  const stepIndex = steps.indexOf(step)

  // Se o carrinho esvaziar, ou a receita deixar de ser necessária, volta para um passo que existe.
  useEffect(() => {
    if (!lines.length && step !== 'itens') setStep('itens')
    else if (step === 'receita' && !needsPrescription) setStep('desconto')
  }, [lines.length, step, needsPrescription])

  const quickCash = useMemo(() => {
    if (total <= 0) return []
    const options = new Set<number>([total])
    for (const step of [1000, 2000, 5000, 10000]) options.add(Math.ceil(total / step) * step)
    return [...options].sort((a, b) => a - b).slice(0, 4)
  }, [total])

  const reset = () => {
    setLines([]); setStep('itens'); setSaleDiscount(0); setItemDiscounts(false); setDiscountMode('ask');
    setReceived(''); setInstallments(1); setAuthorizationCode(''); setCardBrand(''); setMethod(null)
    setCpf(''); setCustomer(null); setNewCustomer({ name: '', phone: '' }); setClientMode('cpf');
    setPrescription(emptyPrescription); setPrescriptionPresented(false)
  }

  const goTo = (next: Step) => {
    setError('')
    if (next === 'receita' && customer && !prescription.buyerName && !prescription.buyerDocument) {
      // Quem compra costuma ser o próprio cliente: já deixa nome e CPF preenchidos.
      setPrescription({ ...prescription, buyerName: customer.name, buyerDocumentType: 'CPF', buyerDocument: formatCpf(customer.cpf) })
    }
    setStep(next)
    if (next === 'itens') setTimeout(() => searchRef.current?.focus(), 0)
  }
  const next = () => {
    if (step === 'itens' && !lines.length) return
    if (step === 'receita') {
      if (retained.length) {
        const missing = prescriptionMissing(prescription)
        if (missing) { setError(missing); return }
      } else if (!prescriptionPresented) { setError('Confirme se a receita foi apresentada.'); return }
    }
    if (step === 'cliente' && !customer) {
      // F2 no meio do cadastro faz a ação da tela (buscar ou cadastrar) em vez de pular o cliente.
      if (clientMode === 'cpf' && normalizeCpf(cpf).length === 11) { void lookupCustomer(); return }
      if (clientMode === 'register') { void registerCustomer(); return }
      withoutCustomer(); return
    }
    const following = steps[stepIndex + 1]
    if (following) goTo(following)
  }
  /** Voltar desfaz uma pergunta por vez: primeiro dentro da etapa, depois a etapa anterior. */
  const back = () => {
    setError('')
    if (step === 'cliente' && !customer && clientMode === 'register') { setClientMode('askRegister'); return }
    if (step === 'cliente' && customer) choices = [next, changeCustomer]
  if (step === 'cliente' && !customer && clientMode === 'askRegister') { setClientMode('cpf'); return }
    if (step === 'desconto' && discountMode === 'edit') { setDiscountMode('ask'); return }
    if (stepIndex > 0) goTo(steps[stepIndex - 1])
  }

  // ---- Cliente ----
  const lookupCustomer = async (event?: FormEvent) => {
    event?.preventDefault()
    if (!normalizeCpf(cpf)) { withoutCustomer(); return } // Enter com o CPF vazio = continuar sem CPF
    if (!isValidCpf(cpf)) { setError('CPF inválido. Confira os números.'); return }
    setError('')
    const found = await run(() => customersApi.findByCpf(cpf))
    if (found === undefined) return
    if (found) {
      setCustomer(found);
      goTo(steps[stepIndex + 1])
    } else {
      setClientMode('askRegister')
    }
  }
  const registerCustomer = async (event?: FormEvent) => {
    event?.preventDefault()
    if (!isValidCpf(cpf)) { setError('CPF inválido. Confira os números.'); return }
    if (!newCustomer.name.trim()) { setError('Informe o nome do cliente.'); return }
    const created = await run(() => customersApi.create({ name: newCustomer.name.trim(), cpf: normalizeCpf(cpf), phone: newCustomer.phone.trim() || undefined }))
    if (created) { setCustomer(created); goTo(steps[stepIndex + 1]) }
  }
  const withoutCustomer = () => {
    setCustomer(null); setCpf(''); setClientMode('cpf')
    setNewCustomer({ name: '', phone: '' })
    goTo(steps[stepIndex + 1])
  }
  const changeCustomer = () => { setCustomer(null); setCpf(''); setClientMode('cpf') }

  // ---- Desconto ----
  const noDiscount = () => {
    setSaleDiscount(0); setItemDiscounts(false)
    setLines((current) => current.map((l) => ({ ...l, discountPercent: 0 })))
    setDiscountMode('ask');
    goTo(steps[stepIndex + 1])
  }

  // ---- Pagamento ----
  const chooseMethod = (value: Method) => {
    setMethod(value); setError('')
    // Dinheiro: cursor no valor recebido. Pix e cartão: cursor na forma escolhida, e Enter finaliza.
    setTimeout(() => {
      if (value === 'dinheiro') receivedRef.current?.focus()
      else bodyRef.current?.querySelector<HTMLElement>('.pdv-method[aria-checked="true"]')?.focus()
    }, 0)
  }

  const finish = async () => {
    setError('')
    if (!lines.length) return
    if (!method) { setError('Escolha a forma de pagamento.'); return }
    const cashCents = received.trim() ? receivedCents : total
    if (method === 'dinheiro' && cashCents < total) { setError('O valor recebido é menor que o total.'); receivedRef.current?.focus(); return }
    if (method === 'dinheiro' && change > 100000) { setError(`Confira o valor recebido: o troco daria ${money(change / 100)}.`); receivedRef.current?.focus(); return }
    if (retained.length && prescriptionMissing(prescription)) { goTo('receita'); return }
    if (!retained.length && presented.length && !prescriptionPresented) { goTo('receita'); return }
    const sale = await run(() => salesApi.create({
      customerId: customer?.id,
      items: priced.map((l) => ({
        productId: l.product.id, quantity: l.quantity, discountPercent: l.discountPercent,
        campaignId: l.campaign?.id ?? null, expectedSalePrice: l.product.salePrice
      })),
      saleDiscountPercent: saleDiscount,
      paymentMethod: method,
      cashReceived: method === 'dinheiro' ? cashCents / 100 : undefined,
      installments: method === 'credito' ? installments : undefined,
      cardBrand: method === 'debito' || method === 'credito' ? cardBrand || undefined : undefined,
      authorizationCode: method !== 'dinheiro' ? authorizationCode || undefined : undefined,
      prescription: retained.length ? prescription : undefined,
      prescriptionPresented: presented.length && !retained.length ? prescriptionPresented : undefined
    }))
    if (sale) {
      setDone(sale)
      reset()
      void searchProducts(searchTerm).then((rows) => { setResults(rows); setResultsTerm(searchTerm); setHighlight(searchTerm ? 0 : -1) })
      // A próxima bipada já começa outra venda.
      setTimeout(() => searchRef.current?.focus(), 0)
    } else {
      // Preço, campanha ou estoque podem ter mudado: recarrega para a próxima tentativa.
      void refreshCart()
    }
  }

  const newSale = () => { setDone(null); setError(''); searchRef.current?.focus() }

  const finishing = Boolean(done) && lines.length === 0

  // Atalhos das perguntas: as teclas 1, 2, 3, 4 escolhem a opção da tela atual.
  let choices: Array<() => void> = []
  if (step === 'cliente' && customer) choices = [next, changeCustomer]
  if (step === 'cliente' && !customer && clientMode === 'askRegister') choices = [() => { setError(''); setClientMode('register') }, withoutCustomer]
  if (step === 'receita' && !retained.length) choices = [() => { setPrescriptionPresented(true); goTo(steps[stepIndex + 1]) },
    () => setLines((current) => current.filter((l) => !presented.some((p) => p.product.id === l.product.id)))]
  if (step === 'desconto' && discountMode === 'ask') choices = [() => setDiscountMode('edit'), noDiscount]
  if (step === 'pagamento') choices = methods.map((m) => () => chooseMethod(m.value))

  // F2 avança (ou finaliza no pagamento); F4 vai para a busca; Esc volta um passo.
  useEffect(() => {
    const onKey = (event: globalThis.KeyboardEvent) => {
      const target = event.target as HTMLElement
      const typing = ['INPUT', 'SELECT', 'TEXTAREA'].includes(target.tagName)
      if (event.key === 'F2') {
        event.preventDefault()
        if (done && !lines.length) newSale()
        else if (step === 'pagamento') void finish()
        else next()
      }
      if (event.key === 'F4') { event.preventDefault(); searchRef.current?.focus() }
      if (event.key === 'F3') {
        event.preventDefault()
        if (!lines.length) return
        if (step !== 'itens') goTo('itens')
        setTimeout(() => cartRef.current?.focus(), 0)
      }
      if (event.key === 'F8' && done && !lines.length) { event.preventDefault(); void run(() => printReceipt(done.saleNumber)) }
      if (event.key === 'Escape' && step === 'pagamento' && typing && target.closest('.pdv-payment')) {
        // Esc dentro do valor recebido (ou da bandeira) volta para as formas de pagamento antes de voltar de etapa.
        event.preventDefault()
        bodyRef.current?.querySelector<HTMLElement>('.pdv-method.active, .pdv-method')?.focus()
        return
      }
      if (event.key === 'Escape' && step !== 'itens' && target !== searchRef.current) { event.preventDefault(); back() }
      if (event.key.startsWith('Arrow') && step !== 'itens' && !finishing && moveFocus(event, target)) return
      if (!typing && !event.ctrlKey && !event.altKey && !event.metaKey && /^[1-4]$/.test(event.key)) {
        const choice = choices[Number(event.key) - 1]
        if (choice) { event.preventDefault(); choice() }
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  })

  /** ↑ ↓ ← → andam pelas opções e campos da etapa, na ordem da tela. Em campos de texto, ← → só saem do campo nas pontas. */
  const moveFocus = (event: globalThis.KeyboardEvent, target: HTMLElement): boolean => {
    const body = bodyRef.current
    if (!body || event.altKey || event.ctrlKey || event.metaKey) return false
    const forward = event.key === 'ArrowDown' || event.key === 'ArrowRight'
    const vertical = event.key === 'ArrowDown' || event.key === 'ArrowUp'
    const items = Array.from(body.querySelectorAll<HTMLElement>('button, input, select, [tabindex="0"]'))
      .filter((el) => el.tabIndex >= 0 && !(el as HTMLButtonElement).disabled && !el.hidden && el.offsetParent !== null)
    if (!items.length) return false
    if (!body.contains(target)) {
      if (target === searchRef.current || target === cartRef.current) return false
      event.preventDefault(); items[0].focus(); return true
    }
    if (target.tagName === 'TEXTAREA') return false
    if (target.tagName === 'SELECT' && vertical) return false
    if (target.tagName === 'INPUT') {
      const input = target as HTMLInputElement
      if (input.type === 'date' || input.type === 'number') return false
      if (!vertical) {
        const atStart = input.selectionStart === 0 && input.selectionEnd === 0
        const atEnd = input.selectionStart === input.value.length
        if ((forward && !atEnd) || (!forward && !atStart)) return false
      }
    }
    const index = items.indexOf(target)
    const nextItem = items[index + (forward ? 1 : -1)]
    if (!nextItem) return false
    event.preventDefault()
    nextItem.focus()
    if (nextItem instanceof HTMLInputElement) nextItem.select()
    return true
  }

  // Ao trocar de tela, o cursor vai para o primeiro campo ou opção, para tudo seguir pelo teclado.
  useEffect(() => {
    if (step === 'itens') return
    const timer = setTimeout(() => {
      const body = bodyRef.current
      if (!body || body.contains(document.activeElement)) return
      if (step === 'pagamento' && method === 'dinheiro') { receivedRef.current?.focus(); return }
      body.querySelector<HTMLElement>('.pdv-method.active, .pdv-chip.active, .pdv-choice, .pdv-chip, input:not([type=checkbox]), select, .pdv-method')?.focus()
    }, 0)
    return () => clearTimeout(timer)
  }, [step, clientMode, discountMode, Boolean(customer)]) // eslint-disable-line react-hooks/exhaustive-deps


  // ---- Conteúdo de cada passo ----
  const selected = currentLine()
  const selectedPriced = priced.find((l) => l.product.id === selected?.product.id)

  /** Cupom à direita: itens, descontos e total. Com F3 vira um carrinho editável pelo teclado. */
  const renderReceiptLines = () => (
    <div className="pdv-receipt-lines" ref={cartRef} tabIndex={lines.length ? 0 : -1} onKeyDown={onCartKey}
      aria-label="Itens da venda. Setas escolhem, + e − mudam a quantidade, Delete remove">
      {priced.map((line) => (
        <div key={line.product.id} className={`pdv-rline${selected?.product.id === line.product.id ? ' selected' : ''}`}
          onClick={() => setSelectedLine(line.product.id)}>
          <span className="pdv-rline-name" title={line.product.name}>{line.product.name}</span>
          <span className="pdv-rline-total">{money(line.net / 100)}</span>
          <span className="pdv-rline-meta">
            {line.quantity} × {money(line.price / 100)}
            {line.campaign && <em> · {line.campaign.name} −{line.campaign.discountPercent}%</em>}
            {line.discountPercent > 0 && <em> · −{line.discountPercent}%</em>}
          </span>
          <span className="pdv-rline-tools">
            <button type="button" tabIndex={-1} onClick={(event) => { event.stopPropagation(); setQuantity(line.product.id, line.quantity - 1) }} aria-label="Diminuir">{line.quantity === 1 ? <Trash2 size={13} /> : <Minus size={13} />}</button>
            <button type="button" tabIndex={-1} onClick={(event) => { event.stopPropagation(); setQuantity(line.product.id, line.quantity + 1) }} aria-label="Aumentar" disabled={line.quantity >= line.product.availableQuantity}><Plus size={13} /></button>
          </span>
        </div>
      ))}
      {!lines.length && <p className="pdv-receipt-empty">Nenhum item ainda.</p>}
    </div>
  )

  /** Etapa dos itens: o item atual em destaque, como no visor de um caixa. */
  const renderCurrentItem = () => !selectedPriced ? (
    <div className="pdv-idle">
      <ScanBarcode size={44} strokeWidth={1.1} />
      <h3>{finishing ? 'Pronto para a próxima venda' : 'Bipe o primeiro produto'}</h3>
      <p>Ou digite o nome na busca, escolha com <kbd>↑</kbd> <kbd>↓</kbd> e lance com <kbd>Enter</kbd>.</p>
    </div>
  ) : (
    <div className="pdv-current">
      <p className="pdv-current-label">Item atual</p>
      <h3 className="pdv-current-name">{selectedPriced.product.name}</h3>
      <p className="pdv-current-meta">
        {money(selectedPriced.price / 100)} a unidade
        {selectedPriced.campaign && <span className="pdv-current-promo">{selectedPriced.campaign.name} −{selectedPriced.campaign.discountPercent}%</span>}
        {selectedPriced.product.requiresPrescription && <span className="pdv-current-rx">Exige receita</span>}
      </p>
      <div className="pdv-current-row">
        <div className="pdv-stepper" aria-label="Quantidade">
          <button type="button" tabIndex={-1} onClick={() => changeLine(-1)} disabled={selectedPriced.quantity <= 1} aria-label="Diminuir"><Minus size={18} /></button>
          <span>{selectedPriced.quantity}</span>
          <button type="button" tabIndex={-1} onClick={() => changeLine(1)} disabled={selectedPriced.quantity >= selectedPriced.product.availableQuantity} aria-label="Aumentar"><Plus size={18} /></button>
        </div>
        <Amount cents={selectedPriced.net} className="pdv-current-total" />
      </div>
      <p className="pdv-current-next">Terminou? Aperte <kbd>Enter</kbd> com a busca vazia para seguir.</p>
    </div>
  )

  const renderClient = () => {
    if (customer) {
      return (
        <Question title="Cliente identificado" hint={<>CPF {formatCpf(customer.cpf)}{customer.phone ? ` · ${customer.phone}` : ''}</>}>
          <div className="pdv-choices">
            <Choice n={1} label={customer.name.split(' ').slice(0, 3).join(' ')} detail="Continuar com este cliente" onClick={choices[0]} autoFocus />
            <Choice n={2} label="Trocar cliente" detail="Digitar outro CPF ou seguir sem" onClick={choices[1]} />
          </div>
        </Question>
      )
    }
    if (clientMode === 'cpf') {
      return (
        <Question title="CPF do cliente" hint="Digite o CPF e aperte Enter. Com o campo vazio, a venda segue sem CPF.">
          <form className="pdv-form" onSubmit={(event) => void lookupCustomer(event)}>
            <input className="pdv-big-input" value={formatCpf(cpf)} onChange={(event) => setCpf(event.target.value)}
              placeholder="000.000.000-00" inputMode="numeric" autoFocus aria-label="CPF do cliente"
              onKeyDown={(event) => { if (event.key === 'Enter') { event.preventDefault(); void lookupCustomer() } }} />
            <button type="button" className="pdv-choice pdv-choice-quiet" onClick={withoutCustomer}>
              <span className="pdv-choice-text"><strong>Continuar sem CPF</strong></span>
              <kbd className="pdv-enter">Enter</kbd>
            </button>
          </form>
        </Question>
      )
    }
    if (clientMode === 'askRegister') {
      return (
        <Question title="CPF sem cadastro" hint={<>O CPF {formatCpf(cpf)} ainda não está cadastrado. Quer cadastrar o cliente?</>}>
          <div className="pdv-choices">
            <Choice n={1} label="Sim, cadastrar" detail="Nome e telefone, leva poucos segundos" onClick={choices[0]} autoFocus />
            <Choice n={2} label="Não" detail="Seguir sem CPF" onClick={choices[1]} />
          </div>
        </Question>
      )
    }
    return (
      <Question title="Cadastrar cliente" hint="Enter passa para o próximo campo; no último, cadastra e segue.">
        <form className="pdv-form" onSubmit={(event) => void registerCustomer(event)} onKeyDown={enterMovesToNextField}>
          <label className="pdv-field">CPF
            <input value={formatCpf(cpf)} onChange={(event) => setCpf(event.target.value)} placeholder="000.000.000-00" inputMode="numeric" />
          </label>
          <label className="pdv-field">Nome
            <input value={newCustomer.name} onChange={(event) => setNewCustomer({ ...newCustomer, name: event.target.value })} autoFocus />
          </label>
          <label className="pdv-field"><span>Telefone <small>opcional</small></span>
            <input value={newCustomer.phone} onChange={(event) => setNewCustomer({ ...newCustomer, phone: event.target.value })} inputMode="tel" placeholder="(85) 9 0000-0000" />
          </label>
        </form>
      </Question>
    )
  }

  /** Em formulários, Enter vai para o próximo campo; no último, faz o passo seguir. */
  const enterMovesToNextField = (event: KeyboardEvent<HTMLElement>) => {
    const target = event.target as HTMLElement
    if (event.key !== 'Enter' || !['INPUT', 'SELECT'].includes(target.tagName)) return
    event.preventDefault()
    const fields = Array.from(event.currentTarget.querySelectorAll<HTMLElement>('input, select'))
      .filter((el) => !(el as HTMLInputElement).disabled && el.offsetParent !== null && (el as HTMLInputElement).type !== 'checkbox')
    const following = fields[fields.indexOf(target) + 1]
    if (following) following.focus()
    else next()
  }

  const renderPrescription = () => retained.length ? (
    <Question title="Dados da receita" hint="Obrigatórios para o livro de controlados. Enter passa para o próximo campo.">
      <div className="pdv-rx" onKeyDown={enterMovesToNextField}>
        <PrescriptionFields value={prescription} onChange={setPrescription} productNames={retained.map((l) => l.product.name)} disabled={busy} />
      </div>
    </Question>
  ) : (
    <Question title="A receita foi apresentada?" hint={<>Exigida para {presented.map((l) => l.product.name).join(', ')}.</>}>
      <div className="pdv-choices">
        <Choice n={1} label="Sim" detail="Conferi a receita" onClick={choices[0]} autoFocus active={prescriptionPresented} />
        <Choice n={2} label="Não" detail={presented.length === 1 ? 'Tirar o item da venda' : 'Tirar esses itens da venda'} onClick={choices[1]} />
      </div>
    </Question>
  )

  const pickDiscount = (value: number) => { setSaleDiscount(value); setTimeout(next, 0) }

  const renderDiscount = () => discountMode === 'ask' ? (
    <Question title="Vai dar desconto?" hint={campaignDiscount > 0 ? <>As promoções já estão aplicadas: −{money(campaignDiscount / 100)}.</> : undefined}>
      <div className="pdv-choices">
        <Choice n={1} label="Sim" detail="Escolher a porcentagem" onClick={choices[0]} active={manualDiscount > 0} />
        <Choice n={2} label="Não" detail="Seguir para o pagamento" onClick={choices[1]} autoFocus />
      </div>
    </Question>
  ) : (
    <Question title="Quanto de desconto?" hint="Escolha com as setas e aperte Enter, ou digite outra porcentagem.">
      <div className="pdv-chips">
        {[5, 10, 15, 20].map((value) => (
          <button key={value} type="button" className={`pdv-chip${saleDiscount === value ? ' active' : ''}`} onClick={() => pickDiscount(value)}>{value}%</button>
        ))}
        <label className="pdv-chip pdv-chip-input">
          <input value={[5, 10, 15, 20].includes(saleDiscount) ? '' : saleDiscount || ''} onChange={(event) => setSaleDiscount(clampPercent(event.target.value))}
            inputMode="decimal" placeholder="Outro" aria-label="Outra porcentagem de desconto"
            onKeyDown={(event) => { if (event.key === 'Enter') { event.preventDefault(); next() } }} />%
        </label>
      </div>
      {manualDiscount > 0 && <p className="pdv-discount-value">Desconto de {money(manualDiscount / 100)}</p>}
      <div className="pdv-text-actions">
        <button type="button" className="pdv-link" onClick={() => setItemDiscounts(!itemDiscounts)}>{itemDiscounts ? 'Ocultar desconto por item' : 'Desconto em um item específico'}</button>
        {manualDiscount > 0 && <button type="button" className="pdv-link" onClick={noDiscount}>Tirar o desconto</button>}
      </div>
      {itemDiscounts && (
        <div className="pdv-item-discounts" onKeyDown={enterMovesToNextField}>
          {priced.map((line) => (
            <label key={line.product.id}>
              <span title={line.product.name}>{line.product.name}</span>
              <input value={line.discountPercent || ''} placeholder="0" inputMode="decimal"
                onChange={(event) => setLines((current) => current.map((l) => l.product.id === line.product.id ? { ...l, discountPercent: clampPercent(event.target.value) } : l))} />%
            </label>
          ))}
        </div>
      )}
    </Question>
  )

  /** Formas de pagamento em lista; os detalhes abrem logo abaixo da forma escolhida. */
  const renderMethodDetails = (value: Method) => {
    if (method !== value) return null
    if (value === 'dinheiro') {
      return (
        <form className="pdv-method-details" onSubmit={(event) => { event.preventDefault(); void finish() }}>
          <label className="pdv-field"><span>Valor recebido <small>vazio = valor exato</small></span>
            <input ref={receivedRef} className="pdv-big-input" inputMode="decimal" value={received} onChange={(event) => setReceived(event.target.value)} placeholder="0,00" />
          </label>
          <div className="pdv-chips pdv-chips-small">
            {quickCash.map((cash) => (
              <button key={cash} type="button" className="pdv-chip" onClick={() => setReceived((cash / 100).toFixed(2).replace('.', ','))}>{cash === total ? 'Valor exato' : money(cash / 100)}</button>
            ))}
          </div>
        </form>
      )
    }
    return (
      <form className="pdv-method-details" onSubmit={(event) => { event.preventDefault(); void finish() }}>
        {value === 'credito' && (
          <label className="pdv-field">Parcelas
            <select value={installments} onChange={(event) => setInstallments(Number(event.target.value))}>
              {Array.from({ length: 12 }, (_, i) => i + 1).map((n) => <option key={n} value={n}>{n}x {n > 1 ? `de ${money(total / 100 / n)}` : 'à vista'}</option>)}
            </select>
          </label>
        )}
        <div className="pdv-payment-row">
          {value !== 'pix' && (
            <label className="pdv-field"><span>Bandeira <small>opcional</small></span><input value={cardBrand} onChange={(event) => setCardBrand(event.target.value)} placeholder="Visa, Elo…" /></label>
          )}
          <label className="pdv-field"><span>{value === 'pix' ? 'ID do Pix' : 'Autorização'} <small>opcional</small></span><input value={authorizationCode} onChange={(event) => setAuthorizationCode(event.target.value)} placeholder="Do comprovante" /></label>
        </div>
        <button type="submit" hidden aria-hidden tabIndex={-1} />
      </form>
    )
  }

  const renderPayment = () => (
    <Question title="Forma de pagamento">
      <div className="pdv-methods" role="radiogroup" aria-label="Forma de pagamento">
        {methods.map((m, index) => (
          <div key={m.value} className={`pdv-method-group${method === m.value ? ' open' : ''}`}>
            <button type="button" role="radio" aria-checked={method === m.value} className={`pdv-method${method === m.value ? ' active' : ''}`}
              onClick={() => chooseMethod(m.value)} autoFocus={!method && index === 0}
              onKeyDown={(event) => { if (event.key === 'Enter' && method === m.value) { event.preventDefault(); void finish() } }}>
              <span className="pdv-choice-key">{index + 1}</span>
              <m.icon size={20} strokeWidth={1.6} />
              <strong>{m.label}</strong>
              <kbd className="pdv-enter">{method === m.value && m.value !== 'dinheiro' ? 'Enter finaliza' : 'Enter'}</kbd>
            </button>
            {renderMethodDetails(m.value)}
          </div>
        ))}
      </div>
    </Question>
  )

  const keyHints: Record<Step, ReactNode> = {
    itens: <><kbd>↑</kbd><kbd>↓</kbd> escolher na lista <kbd>Enter</kbd> lançar <kbd>3*</kbd> quantidade <kbd>+</kbd><kbd>−</kbd> ajustar <kbd>Del</kbd> tirar <kbd>F3</kbd> editar cupom</>,
    cliente: <><kbd>↑</kbd><kbd>↓</kbd> escolher <kbd>Enter</kbd> confirmar <kbd>Esc</kbd> voltar <kbd>F4</kbd> buscar produto</>,
    receita: <><kbd>Enter</kbd> próximo campo <kbd>↑</kbd><kbd>↓</kbd> escolher <kbd>Esc</kbd> voltar</>,
    desconto: <><kbd>←</kbd><kbd>→</kbd> escolher <kbd>Enter</kbd> confirmar <kbd>Esc</kbd> voltar</>,
    pagamento: <><kbd>↑</kbd><kbd>↓</kbd> forma de pagamento <kbd>Enter</kbd> confirmar <kbd>Esc</kbd> voltar</>
  }
  const primaryLabel = step === 'pagamento' ? (busy ? 'Registrando…' : 'Finalizar venda')
    : step === 'cliente' && !customer
      ? clientMode === 'register' ? (busy ? 'Cadastrando…' : 'Cadastrar e seguir')
        : clientMode === 'cpf' && normalizeCpf(cpf).length === 11 ? (busy ? 'Buscando…' : 'Buscar CPF')
          : 'Seguir sem CPF'
      : 'Continuar'

  const paidCash = method === 'dinheiro' && received.trim() && receivedCents >= total

  return (
    <Layout>
      <div className="pdv">
        <section className="pdv-catalog" aria-label="Produtos">
          <div className="pdv-search">
            <ScanBarcode size={17} strokeWidth={1.6} />
            <input
              ref={searchRef}
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              onKeyDown={(event) => void onSearchKey(event)}
              placeholder="Bipe ou digite o nome"
              aria-label="Buscar produto"
            />
            {search ? <button type="button" className="ui-icon-button" onClick={() => setSearch('')} aria-label="Limpar busca"><X size={15} /></button> : <kbd>F4</kbd>}
          </div>

          <ul className="pdv-results" ref={resultsRef}>
            {results.map((product, index) => {
              const campaign = campaignFor(product, campaigns)
              const out = product.availableQuantity - quantityInCart(product.id) <= 0
              return (
                <li key={product.id} className={index === highlight ? 'active' : undefined}>
                  <button type="button" tabIndex={-1} onClick={() => add(product, searchQuantity)} disabled={out}>
                    <span className="pdv-result-name">
                      <span className="pdv-result-title" title={product.name}>{product.name}</span>
                      <small>
                        <span className={product.availableQuantity <= product.minimumStock ? 'low' : ''}>{product.availableQuantity === 0 ? 'Sem estoque' : `${product.availableQuantity} un.`}</span>
                        {product.controlList && <em className="pdv-tag">Receita retida</em>}
                        {!product.controlList && product.requiresPrescription && <em className="pdv-tag">Sob prescrição</em>}
                      </small>
                    </span>
                    <span className="pdv-result-price">
                      {campaign && <s>{money(product.salePrice)}</s>}
                      {money(campaign ? Math.round(cents(product.salePrice) * (100 - campaign.discountPercent) / 100) / 100 : product.salePrice)}
                    </span>
                  </button>
                </li>
              )
            })}
            {results.length === 0 && <li className="pdv-empty">Nenhum produto encontrado para “{search}”.</li>}
          </ul>
        </section>

        <section className="pdv-checkout" aria-label="Venda atual">
          <div className="pdv-stage">
            <ol className={`pdv-steps${steps.length > 4 ? ' many' : ''}`} aria-label="Etapas da venda">
              {steps.map((s, index) => {
                const state = finishing ? 'past' : index < stepIndex ? 'past' : index === stepIndex ? 'current' : 'next'
                const reachable = lines.length > 0 && index <= stepIndex
                return (
                  <li key={s} className={state}>
                    <button type="button" tabIndex={-1} onClick={() => reachable && goTo(s)} disabled={!reachable} aria-current={state === 'current' ? 'step' : undefined}>
                      <span className="pdv-step-number">{state === 'past' ? <Check size={12} strokeWidth={3} /> : index + 1}</span>
                      <span className="pdv-step-text">{stepLabels[s]}</span>
                    </button>
                  </li>
                )
              })}
            </ol>

            <div className="pdv-body" ref={bodyRef}>
              {finishing && done ? (
                <div className="pdv-done">
                  <span className="pdv-done-icon"><Check size={28} strokeWidth={2.5} /></span>
                  <h3>Venda {done.saleNumber} registrada</h3>
                  {done.changeGiven > 0
                    ? <p className="pdv-done-change">Troco<Amount cents={cents(done.changeGiven)} /></p>
                    : <p className="pdv-done-change">Total<Amount cents={cents(done.total)} /></p>}
                  <div className="pdv-done-actions">
                    <button type="button" className="pdv-ghost" onClick={() => void run(() => printReceipt(done.saleNumber))}><Printer size={17} />Imprimir comprovante <kbd>F8</kbd></button>
                  </div>
                  <p className="pdv-done-next">Bipe o próximo produto para começar outra venda.</p>
                </div>
              ) : (
                <>
                  {step === 'itens' && renderCurrentItem()}
                  {step === 'cliente' && renderClient()}
                  {step === 'receita' && renderPrescription()}
                  {step === 'desconto' && renderDiscount()}
                  {step === 'pagamento' && renderPayment()}
                </>
              )}
            </div>

            {!finishing && <p className="pdv-keys">{keyHints[step]}</p>}
          </div>

          <aside className="pdv-receipt" aria-label="Cupom da venda">
            <header className="pdv-receipt-head">
              <h2>Venda</h2>
              <span>{units ? `${units} ${units === 1 ? 'item' : 'itens'}` : ''}</span>
            </header>
            {customer && <p className="pdv-receipt-customer">{customer.name} · CPF {formatCpf(customer.cpf)}</p>}

            {renderReceiptLines()}

            <div className="pdv-receipt-totals">
              {subtotal !== total && <p><span>Subtotal</span><span>{money(subtotal / 100)}</span></p>}
              {campaignDiscount > 0 && <p className="minus"><span>Promoções</span><span>−{money(campaignDiscount / 100)}</span></p>}
              {manualDiscount > 0 && <p className="minus"><span>Desconto</span><span>−{money(manualDiscount / 100)}</span></p>}
              {method && step === 'pagamento' && <p><span>{methodLabel(method)}{method === 'credito' && installments > 1 ? ` em ${installments}x` : ''}</span><span>{paidCash ? money(receivedCents / 100) : ''}</span></p>}
              <div className="pdv-receipt-total">
                <span>Total</span>
                <Amount cents={total} />
              </div>
              {paidCash && <p className="pdv-receipt-change"><span>Troco</span><Amount cents={change} /></p>}
            </div>

            {error && <div className="pdv-error" role="alert">{error}</div>}

            <div className="pdv-receipt-actions">
              {stepIndex > 0 && !finishing && (
                <button type="button" className="pdv-ghost pdv-back" onClick={back} aria-label="Voltar (Esc)" title="Voltar (Esc)"><ArrowLeft size={18} /><small>Esc</small></button>
              )}
              {finishing ? (
                <button type="button" className="pdv-primary" onClick={newSale}>Nova venda<kbd>Enter</kbd></button>
              ) : (
                <button type="button" className="pdv-primary" onClick={() => (step === 'pagamento' ? void finish() : next())}
                  disabled={!lines.length || busy || (step === 'pagamento' && !method)}>
                  {primaryLabel}<kbd>Enter</kbd>
                </button>
              )}
            </div>
          </aside>
        </section>
      </div>
    </Layout>
  )
}

export default Sales
