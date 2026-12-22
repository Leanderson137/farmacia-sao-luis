import { formatarNumero } from '@/comum/utils/formato'
import type { ProdutosSituacoesResponse } from '@/modulos/produtos'
import { type SituacaoDoEstoque, situacoesDoEstoque } from './filtros'

/** As situações do estoque como filtros, com quantos produtos há em cada uma. */
export const FiltroPorSituacao = ({ value, counts, onChange }: {
  value: SituacaoDoEstoque; counts: ProdutosSituacoesResponse | null; onChange: (value: SituacaoDoEstoque) => void
}) => (
  <div className="stk-situations" role="tablist" aria-label="Situação do estoque">
    {situacoesDoEstoque.map((s) => {
      const count = counts?.[s.value]
      return (
        <button key={s.value} type="button" role="tab" aria-selected={value === s.value}
          className={`stk-situation${value === s.value ? ' active' : ''}`} onClick={() => onChange(s.value)}>
          {'tone' in s && (count ?? 0) > 0 && <span className={`stk-dot ${s.tone}`} />}
          {s.label}
          <span className="stk-count">{count === undefined ? '·' : formatarNumero(count)}</span>
        </button>
      )
    })}
  </div>
)
