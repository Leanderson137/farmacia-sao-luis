import { Campo } from '@/comum/componentes'
import type { CategoriaResponse } from '../tipos'
import type { CampoDoFormulario } from './dados'

/** Nome, apresentação, código, preços e estoque mínimo. */
export const DadosGerais = ({ form, set, categories }: CampoDoFormulario & { categories: CategoriaResponse[] }) => (
    <div className="form-grid">
      <Campo label="Nome do produto *" className="span-2">
        <input className="form-control" value={form.name} onChange={(e) => set('name', e.target.value)} maxLength={200} autoFocus />
      </Campo>
      <Campo label="Categoria *">
        <select className="form-select" value={form.categoryId} onChange={(e) => set('categoryId', e.target.value)}>
          {categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
        </select>
      </Campo>
      <Campo label="Princípio ativo"><input className="form-control" value={form.activeIngredient} onChange={(e) => set('activeIngredient', e.target.value)} /></Campo>
      <Campo label="Concentração"><input className="form-control" value={form.concentration} onChange={(e) => set('concentration', e.target.value)} placeholder="500 mg" /></Campo>
      <Campo label="Apresentação"><input className="form-control" value={form.presentation} onChange={(e) => set('presentation', e.target.value)} placeholder="Caixa com 10 comprimidos" /></Campo>
      <Campo label="Fabricante"><input className="form-control" value={form.manufacturer} onChange={(e) => set('manufacturer', e.target.value)} /></Campo>
      <Campo label="Código de barras (EAN)"><input className="form-control" value={form.barcode} onChange={(e) => set('barcode', e.target.value.replace(/\D/g, ''))} maxLength={14} inputMode="numeric" /></Campo>
      <Campo label="SKU interno" hint="Gerado automaticamente se vazio."><input className="form-control" value={form.sku} onChange={(e) => set('sku', e.target.value)} /></Campo>
      <Campo label="Preço de venda (R$) *"><input className="form-control" value={form.salePrice} onChange={(e) => set('salePrice', e.target.value)} inputMode="decimal" placeholder="0,00" /></Campo>
      <Campo label="PMC (R$)" hint="Preço máximo ao consumidor (CMED)."><input className="form-control" value={form.pmc} onChange={(e) => set('pmc', e.target.value)} inputMode="decimal" /></Campo>
      <Campo label="Unidade"><input className="form-control" value={form.unitOfMeasure} onChange={(e) => set('unitOfMeasure', e.target.value.toUpperCase())} maxLength={6} /></Campo>
      <Campo label="Estoque mínimo"><input type="number" min={0} className="form-control" value={form.minimumStock} onChange={(e) => set('minimumStock', e.target.value)} /></Campo>
      <Campo label="Alertar validade com (dias)"><input type="number" min={1} className="form-control" value={form.alertDaysBeforeExpiry} onChange={(e) => set('alertDaysBeforeExpiry', e.target.value)} /></Campo>
      <Campo label="Situação">
        <select className="form-select" value={form.active ? 'true' : 'false'} onChange={(e) => set('active', e.target.value === 'true')}>
          <option value="true">Ativo</option><option value="false">Inativo</option>
        </select>
      </Campo>
    </div>
)
