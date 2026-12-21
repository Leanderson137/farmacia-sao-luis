import { salesApi, type Row } from '@/services/adminApi'
import { dateTime, money, paymentLabels } from '@/utils/format'

const escape = (value: unknown): string =>
  String(value ?? '').replace(/[&<>"']/g, (char) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[char] as string))

/** Abre o comprovante não fiscal da venda em uma janela de impressão (bobina de 80 mm). */
export const printReceipt = async (saleNumber: number): Promise<void> => {
  const sale = await salesApi.receipt(saleNumber)
  const items = sale.items.map((item: Row) => `
    <tr><td colspan="2">${escape(item.productName)}</td></tr>
    <tr class="sub"><td>${item.quantity} x ${money(item.unitPrice)}</td><td class="r">${money(item.lineTotal)}</td></tr>`).join('')
  const payments = sale.payments.map((p: Row) => `
    <tr><td>${escape(paymentLabels[p.method] ?? p.method)}${p.installments > 1 ? ` ${p.installments}x` : ''}</td><td class="r">${money(p.amount)}</td></tr>
    ${p.changeGiven > 0 ? `<tr class="sub"><td>Recebido ${money(p.amountReceived)}</td><td class="r">Troco ${money(p.changeGiven)}</td></tr>` : ''}`).join('')
  const html = `<!doctype html><html lang="pt-BR"><head><meta charset="utf-8"><title>Venda ${sale.saleNumber}</title>
<style>
  @page { size: 80mm auto; margin: 4mm; }
  body { font: 12px/1.45 'IBM Plex Sans', Arial, sans-serif; color: #000; width: 72mm; margin: 0 auto; }
  h1 { font-size: 14px; margin: 0; text-align: center; }
  p { margin: 2px 0; text-align: center; }
  table { width: 100%; border-collapse: collapse; margin-top: 8px; }
  td { padding: 1px 0; vertical-align: top; }
  .r { text-align: right; white-space: nowrap; }
  .sub td { color: #333; padding-bottom: 4px; }
  .total td { border-top: 1px dashed #000; font-weight: 700; font-size: 14px; padding-top: 6px; }
  .note { margin-top: 10px; font-size: 11px; text-align: center; }
</style></head><body>
  <h1>Farmácia São Luís</h1>
  <p>Venda nº ${sale.saleNumber} · ${dateTime(sale.soldAt)}</p>
  ${sale.customerName ? `<p>Cliente: ${escape(sale.customerName)}</p>` : ''}
  <table>${items}
    ${sale.discountTotal > 0 ? `<tr><td>Descontos</td><td class="r">- ${money(sale.discountTotal)}</td></tr>` : ''}
    <tr class="total"><td>Total</td><td class="r">${money(sale.total)}</td></tr>
    ${payments}
  </table>
  <p class="note">Comprovante sem valor fiscal.</p>
  <script>window.onload = () => { window.print(); setTimeout(() => window.close(), 300) }</script>
</body></html>`
  const win = window.open('', '_blank', 'width=360,height=640')
  if (!win) throw new Error('O navegador bloqueou a janela de impressão. Permita pop-ups para este endereço.')
  win.document.write(html)
  win.document.close()
}
