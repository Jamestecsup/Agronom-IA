import Link from "./Link";
import Logo from "./Logo";

const routes = [
  ["/", "Escáner", "scanner"],
  ["/garden", "Mi jardín", "garden"],
  ["/chat", "Chat", "chat"],
  ["/settings", "Ajustes", "settings"],
];

const icons = {
  scanner: <>
    <path d="M4 8V6a2 2 0 0 1 2-2h2M16 4h2a2 2 0 0 1 2 2v2M20 16v2a2 2 0 0 1-2 2h-2M8 20H6a2 2 0 0 1-2-2v-2" />
    <circle cx="12" cy="12" r="3.2" />
  </>,
  garden: <>
    <path d="M12 21v-8" />
    <path d="M12 15c-4.2 0-6.7-2.7-6.7-6.7C9.5 8.3 12 11 12 15Z" />
    <path d="M12 12.2c0-4.2 2.5-6.7 6.7-6.7 0 4.2-2.5 6.7-6.7 6.7Z" />
  </>,
  chat: <path d="M20 14.5a3.5 3.5 0 0 1-3.5 3.5H9.5L4 21V6.5A3.5 3.5 0 0 1 7.5 3h9A3.5 3.5 0 0 1 20 6.5Z" />,
  settings: <>
    <path d="M4 7h10M18 7h2M4 17h2M10 17h10" />
    <circle cx="16" cy="7" r="2.2" />
    <circle cx="8" cy="17" r="2.2" />
  </>,
};

function NavIcon({ name }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      {icons[name]}
    </svg>
  );
}

export default function Header({ username, path, onLogout }) {
  const activePath = path.startsWith("/plants/") ? "/garden" : path === "/scanner" ? "/" : path;
  const initial = (username || "?").slice(0, 1);
  return <header className="header">
    <div className="header-inner">
      <Link className="brand" to="/" aria-label="Agronom-IA, escáner">
        <Logo size={40} className="brand-logo" title="Agronom-IA" />
        <span className="brand-text">
          <span className="brand-title">Agronom-IA</span>
          <span className="brand-tagline">Asistente botánico</span>
        </span>
      </Link>
      <nav aria-label="Navegación principal" className="nav">
        {routes.map(([route, label, icon]) => <Link key={route} to={route}
          className={activePath === route ? "active" : ""} aria-current={activePath === route ? "page" : undefined}>
          <NavIcon name={icon} />
          {label}
        </Link>)}
      </nav>
      <div className="user">
        <span className="user-avatar" aria-hidden="true">{initial}</span>
        <span className="user-copy">
          <strong>{username}</strong>
          <small>Agricultor</small>
        </span>
        <button type="button" className="btn ghost small logout" onClick={onLogout} title="Cerrar sesión">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8"
            strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M9 21H6a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3M16 17l5-5-5-5M21 12H9" />
          </svg>
          Salir
        </button>
      </div>
    </div>
  </header>;
}
