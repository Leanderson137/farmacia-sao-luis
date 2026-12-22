export const Abas = <T extends string>({ value, onChange, items }: {
  value: T; onChange: (value: T) => void; items: Array<{ value: T; label: string; count?: number }>
}) => (
  <div className="ui-tabs" role="tablist">
    {items.map((item) => (
      <button
        key={item.value}
        type="button"
        role="tab"
        aria-selected={value === item.value}
        className={value === item.value ? 'active' : ''}
        onClick={() => onChange(item.value)}
      >
        {item.label}
        {item.count !== undefined && <span className="ui-tab-count">{item.count}</span>}
      </button>
    ))}
  </div>
)
