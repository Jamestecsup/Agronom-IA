/**
 * Marca de Agronom-IA: brote de dos hojas y chispa de IA sobre un azulejo verde.
 * Los colores vienen de theme.css para adaptarse al modo claro/oscuro.
 */
export default function Logo({ size = 40, className = "", title = "Agronom-IA" }) {
  return (
    <svg
      className={`logo ${className}`}
      width={size}
      height={size}
      viewBox="0 0 64 64"
      role="img"
      aria-label={title}
    >
      <rect className="logo-tile" width="64" height="64" rx="19" />
      <path className="logo-stem" d="M32 53V28" />
      <path className="logo-leaf logo-leaf-soft" d="M32 41C22.6 41 16.5 34.9 16.5 25.5 25.9 25.5 32 31.6 32 41Z" />
      <path className="logo-leaf" d="M32 33C32 21.5 39.5 14 51 14 51 25.5 43.5 33 32 33Z" />
      <circle className="logo-spark" cx="49.5" cy="50.5" r="3.3" />
    </svg>
  );
}
