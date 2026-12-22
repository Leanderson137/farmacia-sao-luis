import type { ReactNode } from 'react'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { Aviso } from '@/comum/utils/erros'
import { umaCampanha, umaVendaRegistrada, umProduto } from '@/comum/testes/exemplos'
import { clientesApi } from '@/modulos/clientes'
import { produtosApi } from '@/modulos/produtos'
import { campanhasApi, vendasApi } from '../api'
import { TelaDeVendas } from './TelaDeVendas'

// A tela de vendas sem o menu lateral (que depende do roteador do Next).
vi.mock('@/comum/layout/Layout', () => ({ Layout: ({ children }: { children: ReactNode }) => <div>{children}</div> }))

const dipirona = umProduto()
const clonazepam = umProduto({
  id: 'p-clonazepam', name: 'Clonazepam 2mg 30 comp', barcode: '7890000000017', sku: 'FSL-2', categoryId: 'c-controlados',
  salePrice: 25, controlList: 'B1', retainsPrescription: true
})

const lancar = async (user: ReturnType<typeof userEvent.setup>, nome: string) => {
  await user.type(screen.getByLabelText('Buscar produto'), `${nome}{Enter}`)
  await screen.findByText('Item atual')
}

describe('Tela de vendas', () => {
  beforeEach(() => {
    vi.spyOn(produtosApi, 'listar').mockImplementation(async (filtro) =>
      [dipirona, clonazepam].filter((p) => !filtro?.search || p.name.toLowerCase().includes(String(filtro.search).toLowerCase())))
    vi.spyOn(produtosApi, 'buscarPorCodigo').mockResolvedValue({ product: null })
    vi.spyOn(campanhasApi, 'ativas').mockResolvedValue([])
    vi.spyOn(vendasApi, 'registrar').mockResolvedValue(umaVendaRegistrada())
  })
  afterEach(() => { vi.restoreAllMocks() })

  it('faz uma venda inteira pelo teclado: item, sem CPF, sem desconto e dinheiro', async () => {
    const user = userEvent.setup()
    render(<TelaDeVendas />)
    await lancar(user, 'Dipirona')

    await user.keyboard('{F2}')                               // itens → cliente
    expect(await screen.findByText('Seguir sem CPF')).toBeInTheDocument()
    await user.keyboard('{F2}')                               // sem CPF → desconto
    expect(await screen.findByText('Vai dar desconto?')).toBeInTheDocument()
    await user.click(screen.getByText('Seguir para o pagamento'))
    expect(await screen.findByText('Forma de pagamento')).toBeInTheDocument()
    await user.click(screen.getByRole('radio', { name: /Dinheiro/ }))
    await user.type(await screen.findByPlaceholderText('0,00'), '10{Enter}')

    await waitFor(() => expect(vendasApi.registrar).toHaveBeenCalledTimes(1))
    expect(vendasApi.registrar).toHaveBeenCalledWith(expect.objectContaining({
      items: [{ productId: 'p-dipirona', quantity: 1, discountPercent: 0, campaignId: null, expectedSalePrice: 8.9 }],
      paymentMethod: 'dinheiro', cashReceived: 10, saleDiscountPercent: 0
    }))
  })

  it('lança a quantidade digitada antes do nome (3*dipirona)', async () => {
    const user = userEvent.setup()
    render(<TelaDeVendas />)
    await lancar(user, '3*Dipirona')
    expect(screen.getByText(/^3 ×/)).toBeInTheDocument()
  })

  it('não deixa finalizar em dinheiro com valor menor que o total', async () => {
    const user = userEvent.setup()
    render(<TelaDeVendas />)
    await lancar(user, 'Dipirona')
    await user.keyboard('{F2}{F2}')
    await user.click(await screen.findByText('Seguir para o pagamento'))
    await user.click(await screen.findByRole('radio', { name: /Dinheiro/ }))
    await user.type(await screen.findByPlaceholderText('0,00'), '5{Enter}')
    expect(await screen.findByRole('alert')).toHaveTextContent('O valor recebido é menor que o total.')
    expect(vendasApi.registrar).not.toHaveBeenCalled()
  })

  it('controlado pede os dados da receita antes do desconto', async () => {
    const user = userEvent.setup()
    render(<TelaDeVendas />)
    await lancar(user, 'Clonazepam')
    await user.keyboard('{F2}{F2}')                           // cliente → receita
    await user.keyboard('{F2}')                               // tenta seguir sem preencher
    expect(await screen.findByRole('alert')).toHaveTextContent('Preencha a data da receita.')
  })

  it('aplica a campanha ativa no total', async () => {
    vi.mocked(campanhasApi.ativas).mockResolvedValue([umaCampanha()])
    const user = userEvent.setup()
    render(<TelaDeVendas />)
    await lancar(user, 'Dipirona')
    expect(screen.getAllByText(/Semana da saúde/).length).toBeGreaterThan(0)
    // 8,90 com 10% = 8,01
    expect(screen.getAllByText(/8,01/).length).toBeGreaterThan(0)
  })

  it('preenche o comprador da receita com o cliente identificado pelo CPF', async () => {
    vi.spyOn(clientesApi, 'buscarPorCpf').mockResolvedValue({ id: 'c1', name: 'Maria Teste', cpf: '52998224725', phone: null })
    const user = userEvent.setup()
    render(<TelaDeVendas />)
    await lancar(user, 'Clonazepam')
    await user.keyboard('{F2}')
    await user.type(await screen.findByLabelText('CPF do cliente'), '52998224725{Enter}')
    expect(await screen.findByLabelText('Comprador (quem retira)')).toHaveValue('Maria Teste')
    expect(screen.getByLabelText('Número do documento')).toHaveValue('529.982.247-25')
  })

  it('Esc no valor recebido volta para as formas de pagamento, sem sair da etapa', async () => {
    const user = userEvent.setup()
    render(<TelaDeVendas />)
    await lancar(user, 'Dipirona')
    await user.keyboard('{F2}{F2}')
    await user.click(await screen.findByText('Seguir para o pagamento'))
    await user.click(await screen.findByRole('radio', { name: /Dinheiro/ }))
    await user.click(await screen.findByPlaceholderText('0,00'))
    await user.keyboard('{Escape}')
    expect(screen.getByRole('radio', { name: /Dinheiro/ })).toHaveFocus()
  })

  it('não lança mais do que há em estoque', async () => {
    const user = userEvent.setup()
    render(<TelaDeVendas />)
    await lancar(user, '99*Dipirona')
    expect(screen.getByText(/^30 ×/)).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('só havia 30 unidade(s) disponíveis')
  })

  it('F2 repetido no pagamento registra a venda uma vez só', async () => {
    let responder: (venda: ReturnType<typeof umaVendaRegistrada>) => void = () => undefined
    vi.mocked(vendasApi.registrar).mockImplementation(() => new Promise((resolve) => { responder = resolve }))
    const user = userEvent.setup()
    render(<TelaDeVendas />)
    await lancar(user, 'Dipirona')
    await user.keyboard('{F2}{F2}')
    await user.click(await screen.findByText('Seguir para o pagamento'))
    await user.click(await screen.findByRole('radio', { name: /Pix/ }))
    await user.keyboard('{F2}{F2}{F2}')
    expect(vendasApi.registrar).toHaveBeenCalledTimes(1)
    responder(umaVendaRegistrada())
    expect(await screen.findByText(/Venda .* registrada/)).toBeInTheDocument()
  })

  it('com o servidor desligado, avisa em vez de dizer que o produto não existe', async () => {
    const desligado = new Aviso('Não foi possível falar com o servidor. Verifique se o sistema está ligado.')
    vi.mocked(produtosApi.listar).mockRejectedValue(desligado)
    vi.mocked(produtosApi.buscarPorCodigo).mockRejectedValue(desligado)
    const user = userEvent.setup()
    render(<TelaDeVendas />)
    await user.type(screen.getByLabelText('Buscar produto'), '7891000000017{Enter}')
    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível falar com o servidor')
  })
})
