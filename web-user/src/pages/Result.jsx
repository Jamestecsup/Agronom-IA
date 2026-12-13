import { useEffect, useState } from "react";

const ACCENTS = {
  description: "#616161",
  light: "#B26A00",
  watering: "#1565C0",
  soil: "#6D4C41",
  climate: "#00838F",
  flowering: "#C2185B",
  uses: "#E65100",
  care: "#2E7D32",
};

const ICONS = {
  description: <><path d="M7 3h7l4 4v14H7z" /><path d="M14 3v5h5M10 12h5M10 16h5" /></>,
  light: <><circle cx="12" cy="12" r="4" /><path d="M12 2v2m0 16v2M4.93 4.93l1.42 1.42m11.3 11.3 1.42 1.42M2 12h2m16 0h2M4.93 19.07l1.42-1.42m11.3-11.3 1.42-1.42" /></>,
  watering: <><path d="M12 3s-6 7-6 11a6 6 0 0 0 12 0c0-4-6-11-6-11Z" /><path d="M9 15a3 3 0 0 0 3 3" /></>,
  soil: <><path d="M4 7h16M3 12h18M5 17h14" /><path d="M8 7V4m8 8V9m-4 8v3" /></>,
  climate: <><path d="M14 14.7V5a3 3 0 0 0-6 0v9.7a5 5 0 1 0 6 0Z" /><path d="M11 7v10" /></>,
  flowering: <><circle cx="12" cy="12" r="2" /><path d="M12 10c-4-7 4-7 0 0Zm2 2c7-4 7 4 0 0Zm-2 2c4 7-4 7 0 0Zm-2-2c-7 4-7-4 0 0Z" /></>,
  uses: <><path d="M5 4c7 0 12 3 14 9-5 5-12 4-15-1-2-3-1-6 1-8Z" /><path d="M5 20c3-5 6-8 11-10" /></>,
  care: <><path d="M12 21s-8-4.5-8-11a4.5 4.5 0 0 1 8-2 4.5 4.5 0 0 1 8 2c0 6.5-8 11-8 11Z" /><path d="M9 13c1.5 0 2.5.7 3 2 0-2 1-3 3-3" /></>,
  tips: <><circle cx="12" cy="12" r="9" /><path d="m8 12 2.5 2.5L16 9" /></>,
  plant: <><path d="M12 21v-9m0 2c-5 0-8-3-8-8 5 0 8 3 8 8Zm0-3c0-5 3-8 8-8 0 5-3 8-8 8Z" /></>,
};

function CategoryIcon({ name, className = "category-icon" }) {
  return (
    <svg className={className} viewBox="0 0 24 24" fill="none" stroke="currentColor"
      strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      {ICONS[name] || ICONS.plant}
    </svg>
  );
}

/**
 * Ficha de la planta: cabecera con la foto y las 8 categorías. Las palabras
 * del glosario se pueden pulsar para ver su significado.
 */
export default function Result({ entry, onBack, action }) {
  const [term, setTerm] = useState(null);
  const plant = entry.plant;
  const confidence = Math.round((plant.confidence || 0) * 100);

  useEffect(() => {
    function onKey(event) {
      if (event.key === "Escape") setTerm(null);
    }
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  return (
    <>
      <div className="card" style={{ padding: 22 }}>
        <div className="result-head">
          {entry.photo ? (
            <img className="photo" src={entry.photo} alt={plant.common_name} />
          ) : (
            <div className="photo placeholder"><CategoryIcon name="plant" className="placeholder-plant-icon" /></div>
          )}

          <div>
            <h2>{plant.common_name || plant.scientific_name}</h2>
            <div className="scientific">
              {plant.scientific_name}
              {plant.authorship ? ` ${plant.authorship}` : ""}
            </div>
            <div className="family">
              Familia: {plant.family || "sin dato"}
            </div>
            <div className="confidence">
              <span>Confianza: {confidence}%</span>
              <span className="track">
                <span
                  className="fill"
                  style={{ width: `${Math.max(6, confidence)}%` }}
                />
              </span>
            </div>
            {action && <div className="result-actions">{action}</div>}
          </div>
        </div>
      </div>

      <p>Información orientativa generada por IA.</p>
      <div className="sections">
        {(plant.sections || []).map((section) => (
          <article
            className="section"
            key={section.key}
            style={{ "--accent": ACCENTS[section.key] || "#2E7D32" }}
          >
            <h3>
              <span className="section-icon"><CategoryIcon name={section.key} /></span>
              {section.title}
            </h3>

            <p>
              {highlightTerms(section.body || "", section.terms || [], setTerm)}
            </p>

            {section.materials && section.materials.length > 0 && (
              <div className="materials">
                <h4>Materiales recomendados</h4>
                <ul>
                  {section.materials.map((material) => (
                    <li key={material.name}>
                      <strong>{material.name}:</strong> {material.detail}
                    </li>
                  ))}
                </ul>
              </div>
            )}
          </article>
        ))}

        <article className="section" style={{ "--accent": "#2E7D32" }}>
          <h3>
            <span className="section-icon"><CategoryIcon name="tips" /></span>
            Consejos generales
          </h3>
          <ul className="tips">
            <li>
              Riega cuando el sustrato esté seco al tacto y evita encharcar la
              maceta.
            </li>
            <li>
              Dale luz natural abundante y protégela de corrientes de aire
              fuertes.
            </li>
            <li>
              Revisa hojas y tallos cada semana: retira lo seco y actúa pronto
              ante plagas.
            </li>
          </ul>
        </article>
      </div>

      <div style={{ marginTop: 22, textAlign: "center" }}>
        <button className="btn ghost" onClick={onBack}>
          Escanear otra planta
        </button>
        <p className="hint" style={{ marginTop: 10 }}>
          Usa el botón «Preguntar» para consultar dudas sobre esta planta.
        </p>
      </div>

      {term && (
        <div className="term-dialog" onClick={() => setTerm(null)}>
          <div className="term-card" onClick={(event) => event.stopPropagation()}>
            <h3>{term.word}</h3>
            <p>{term.meaning}</p>
            <button className="btn small" onClick={() => setTerm(null)}>
              Entendido
            </button>
          </div>
        </div>
      )}
    </>
  );
}

/**
 * Convierte el cuerpo de la sección en texto con las palabras del glosario
 * resaltadas y pulsables. Se limpia el Markdown básico (**negrita**).
 */
function highlightTerms(body, terms, onTerm) {
  const text = body.replace(/\*\*/g, "");
  const words = terms
    .map((item) => item.word)
    .filter(Boolean)
    .sort((a, b) => b.length - a.length);

  if (words.length === 0) {
    return text;
  }

  const pattern = new RegExp(`(${words.map(escapeRegExp).join("|")})`, "gi");
  return text.split(pattern).map((part, index) => {
    const match = terms.find(
      (item) => item.word.toLowerCase() === part.toLowerCase()
    );
    if (!match) return part;
    return (
      <button
        type="button"
        className="term"
        key={`${part}-${index}`}
        onClick={() => onTerm(match)}
        title={match.meaning}
      >
        {part}
      </button>
    );
  });
}

function escapeRegExp(value) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}
