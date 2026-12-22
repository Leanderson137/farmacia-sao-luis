import logo from './logo-fsl.png'

interface MarcaProps {
  size?: number
  className?: string
}

/** Marca da Farmácia São Luís: o círculo branco com as letras FSL. */
export const Marca = ({ size = 44, className = '' }: MarcaProps) => (
  <img className={`brand-logo ${className}`.trim()} src={logo.src} width={size} height={size} alt="Farmácia São Luís" />
)
