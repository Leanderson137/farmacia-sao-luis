import logo from '@/assets/logo-fsl.png'

interface BrandLogoProps {
  size?: number
  className?: string
}

/** Marca da Farmácia São Luís: o círculo branco com as letras FSL. */
const BrandLogo = ({ size = 44, className = '' }: BrandLogoProps) => (
  <img className={`brand-logo ${className}`.trim()} src={logo.src} width={size} height={size} alt="Farmácia São Luís" />
)

export default BrandLogo
