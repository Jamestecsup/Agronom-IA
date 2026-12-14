import { useEffect, useRef, useState } from "react";
import { confirmCandidate, identify, uploadImages } from "../api";
import CandidateCard from "../components/CandidateCard";
import TermDialog from "../components/TermDialog";
import { preparePhoto } from "../image";

const MAX_FILES = 5;
const MAX_BYTES = 8 * 1024 * 1024;

const ORGANS = [
  { value: "auto", label: "Automático" },
  { value: "flower", label: "Flor" },
  { value: "leaf", label: "Hoja" },
  { value: "fruit", label: "Fruto" },
  { value: "bark", label: "Corteza" },
  { value: "habit", label: "Planta entera" },
];

const ORGAN_ICONS = {
  auto: <path d="m12 3 1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9Z" />,
  flower: <>
    <circle cx="12" cy="7.4" r="2.4" />
    <circle cx="12" cy="16.6" r="2.4" />
    <circle cx="7.4" cy="12" r="2.4" />
    <circle cx="16.6" cy="12" r="2.4" />
    <circle cx="12" cy="12" r="2.2" />
  </>,
  leaf: <>
    <path d="M20 4C10 4 4 8.5 4 15c0 3 2 5 5 5 6.5 0 11-6 11-16Z" />
    <path d="M4 20 15 9" />
  </>,
  fruit: <>
    <circle cx="12" cy="14.5" r="6" />
    <path d="M12 8.5c0-2.2 1.4-4 3.8-4.3M12 8.5c-1.6-.9-3.4-.7-4.5.5" />
  </>,
  bark: <path d="M8 4c-1 4 1 6 0 10s1 6 0 6M12 4c-1 4 1 6 0 10s1 6 0 6M16 4c-1 4 1 6 0 10s1 6 0 6" />,
  habit: <>
    <path d="M12 21v-9" />
    <path d="M12 15c-3.5 0-5.5-2.2-5.5-5.5C10 9.5 12 11.7 12 15Z" />
    <path d="M12 12.5c0-3.5 2.2-5.5 5.5-5.5 0 3.5-2.2 5.5-5.5 5.5Z" />
    <path d="M5 21h14" />
  </>,
};

function OrganIcon({ name }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6"
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      {ORGAN_ICONS[name]}
    </svg>
  );
}


/**
 * Escáner: sube 1-5 fotos, indica el órgano y pide la identificación a Django.
 * Si hay dudas muestra las candidatas para que el agricultor elija.
 */
export default function Scanner({ onResult }) {
  const [files, setFiles] = useState([]);
  const [organ, setOrgan] = useState("auto");
  const [phase, setPhase] = useState("idle");
  const [drag, setDrag] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [messageTitle, setMessageTitle] = useState("No se pudo identificar.");
  const [candidates, setCandidates] = useState([]);
  const [batchId, setBatchId] = useState("");
  const [selectedTerm, setSelectedTerm] = useState(null);
  const [elapsed, setElapsed] = useState(0);

  const inputRef = useRef(null);
  const filesRef = useRef(files);
  const operation = useRef(null);
  const lastBatch = useRef(null);
  const busy = phase !== "idle";

  useEffect(() => {
    filesRef.current = files;
  }, [files]);

  useEffect(() => {
    // Libera las miniaturas locales al salir de la pantalla.
    return () => {
      operation.current?.abort();
      filesRef.current.forEach((item) => URL.revokeObjectURL(item.url));
    };
  }, []);

  useEffect(() => {
    if (!busy) return;
    const started = Date.now();
    setElapsed(0);
    const tick = setInterval(() => setElapsed(Math.floor((Date.now() - started) / 1000)), 500);
    return () => clearInterval(tick);
  }, [busy]);

  function addFiles(list) {
    if (operation.current) return;
    const selected = Array.from(list || []);
    if (selected.length === 0) return;
    setError("");
    setMessage("");
    setMessageTitle("No se pudo identificar.");
    setCandidates([]);
    setSelectedTerm(null);

    const unsupported = selected.find((file) => {
      const supportedMime = ["image/jpeg", "image/png", "image/webp"].includes(file.type);
      const supportedExtension = /\.(jpe?g|png|webp)$/i.test(file.name);
      return !supportedMime && !supportedExtension;
    });
    if (unsupported) {
      setError(`"${unsupported.name}" no es compatible. Elige JPG, PNG o WebP.`);
      return;
    }

    const tooBig = selected.find((file) => file.size > MAX_BYTES);
    if (tooBig) {
      setError(`"${tooBig.name}" pesa más de 8 MB. Usa una foto más ligera.`);
      return;
    }

    setFiles((previous) => {
      const room = MAX_FILES - previous.length;
      if (room <= 0) {
        setError(`Máximo ${MAX_FILES} fotos por identificación.`);
        return previous;
      }
      const added = selected.slice(0, room).map((file) => ({
        file,
        url: URL.createObjectURL(file),
      }));
      if (selected.length > room) {
        setError(`Solo se añadieron ${room} fotos: el máximo es ${MAX_FILES}.`);
      }
      return [...previous, ...added];
    });
  }

  function removeFile(index) {
    setFiles((previous) => {
      const item = previous[index];
      if (item) URL.revokeObjectURL(item.url);
      return previous.filter((_, position) => position !== index);
    });
  }

  function reset() {
    lastBatch.current = null;
    files.forEach((item) => URL.revokeObjectURL(item.url));
    setFiles([]);
    setOrgan("auto");
    setError("");
    setMessage("");
    setMessageTitle("No se pudo identificar.");
    setCandidates([]);
    setSelectedTerm(null);
    setBatchId("");
  }

  async function handleIdentify() {
    if (files.length === 0 || operation.current) return;
    const controller = new AbortController();
    operation.current = controller;
    setError("");
    setMessage("");
    setMessageTitle("No se pudo identificar.");
    setCandidates([]);
    setSelectedTerm(null);

    try {
      let upload = lastBatch.current?.files === files ? lastBatch.current.upload : null;
      if (!upload) {
        setPhase("preparing");
        const prepared = [];
        for (const item of files) {
          prepared.push(await preparePhoto(item.file));
          controller.signal.throwIfAborted();
        }
        setPhase("uploading");
        upload = await uploadImages(prepared, controller.signal);
        lastBatch.current = { files, upload };
      }
      if (!upload || !upload.batch_id) {
        throw new Error("No pudimos recibir las fotos. Inténtalo de nuevo.");
      }
      setBatchId(upload.batch_id);

      setPhase("analyzing");
      const data = await identify(upload.batch_id, organ, controller.signal);

      if (data.status === "identified" && data.plant) {
        onResult(data.plant, files[0].file);
      } else if (data.status === "ambiguous") {
        setCandidates(data.candidates || []);
      } else if (data.status === "unidentified") {
        setMessageTitle("No se pudo identificar.");
        setMessage(data.message || "No se encontraron coincidencias.");
      } else if (data.status === "insufficient") {
        setMessageTitle("Información insuficiente.");
        setMessage(
          data.message ||
            "Identificamos la planta, pero no encontramos información suficiente sobre sus cuidados."
        );
      } else {
        setError("No pudimos analizar la planta. Revisa la foto e inténtalo de nuevo.");
      }
    } catch (problem) {
      if (problem.name !== "AbortError") setError(problem.message);
    } finally {
      operation.current = null;
      setPhase("idle");
    }
  }

  async function choose(candidate) {
    if (operation.current) return;
    const controller = new AbortController();
    operation.current = controller;
    setError("");
    setMessage("");
    setPhase("confirming");
    try {
      const data = await confirmCandidate(batchId, candidate.scientific_name, controller.signal);
      if (data.status === "insufficient") {
        setMessageTitle("Información insuficiente.");
        setMessage(
          data.message ||
            "Identificamos la planta, pero no encontramos información suficiente sobre sus cuidados."
        );
        return;
      }
      if (!data.plant) {
        throw new Error("No se pudo generar la ficha de la planta elegida.");
      }
      onResult(data.plant, files[0].file);
    } catch (problem) {
      if (problem.name !== "AbortError") setError(problem.message);
    } finally {
      operation.current = null;
      setPhase("idle");
    }
  }

  const phaseLabel =
    phase === "preparing" ? "Preparando fotos…"
      : phase === "uploading"
      ? "Subiendo fotos…"
      : phase === "analyzing"
      ? "Analizando la planta…"
      : phase === "confirming"
      ? "Preparando la ficha…"
      : "";

  return (
    <>
      <section className="scan-hero">
        <span className="scan-eyebrow"><i aria-hidden="true" />Identificación botánica</span>
        <h2>Identifica tu planta</h2>
        <p>
          Sube hasta {MAX_FILES} fotos de la flor, la hoja o la planta entera.
          Cuanta mejor luz y detalle, mejor será la ficha.
        </p>
        <ul className="scan-facts">
          <li><strong>1–5</strong> fotos</li>
          <li><strong>Flor, hoja</strong> o planta entera</li>
          <li><strong>Ficha</strong> con cuidados</li>
        </ul>
      </section>

      <div className="card scan-card">
        <ol className="scan-steps" aria-hidden="true">
          <li className={files.length === 0 ? "active" : "done"}><span>1</span>Fotos</li>
          <li className={files.length > 0 ? "active" : ""}><span>2</span>Órgano</li>
          <li className={files.length > 0 ? "active" : ""}><span>3</span>Identificar</li>
        </ol>

        <div
          className={`dropzone ${drag ? "drag" : ""}`}
          onClick={() => inputRef.current?.click()}
          onDragOver={(event) => {
            event.preventDefault();
            setDrag(true);
          }}
          onDragLeave={() => setDrag(false)}
          onDrop={(event) => {
            event.preventDefault();
            setDrag(false);
            addFiles(event.dataTransfer.files);
          }}
          role="button"
          tabIndex={0}
          onKeyDown={(event) => {
            if (event.key === "Enter" || event.key === " ") {
              event.preventDefault();
              inputRef.current?.click();
            }
          }}
        >
          <span className="dropzone-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6"
              strokeLinecap="round" strokeLinejoin="round">
              <path d="M4 8V6a2 2 0 0 1 2-2h2M16 4h2a2 2 0 0 1 2 2v2M20 16v2a2 2 0 0 1-2 2h-2M8 20H6a2 2 0 0 1-2-2v-2" />
              <path d="M8 12h8M12 8v8" />
            </svg>
          </span>
          <strong>Arrastra tus fotos o haz clic para elegirlas</strong>
          <span className="dropzone-hint">JPG, PNG o WebP · hasta {MAX_FILES} fotos · 8 MB por foto</span>
          <span className="dropzone-cta" aria-hidden="true">Elegir fotos</span>
        </div>

        <input
          ref={inputRef}
          type="file"
          accept="image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp"
          multiple
          hidden
          onChange={(event) => {
            addFiles(event.target.files);
            event.target.value = "";
          }}
        />

        {files.length > 0 && (
          <>
            <div className="previews-head">
              <strong>Fotos listas</strong>
              <span>{files.length} de {MAX_FILES}</span>
            </div>
            <div className="previews">
              {files.map((item, index) => (
                <div className="preview" key={item.url}>
                  <img src={item.url} alt={`Foto ${index + 1}`} />
                  <button
                    className="remove"
                    onClick={() => removeFile(index)}
                    disabled={busy}
                    aria-label={`Quitar foto ${index + 1}`}
                  >
                    ✕
                  </button>
                </div>
              ))}
            </div>
          </>
        )}

        <div className="organ-block">
          <div className="organ-head">
            <strong>¿Qué se ve en la foto?</strong>
            <span>Opcional · mejora la identificación</span>
          </div>
          <div className="organ-row">
            {ORGANS.map((option) => (
              <button
                key={option.value}
                className={`chip ${organ === option.value ? "active" : ""}`}
                aria-pressed={organ === option.value}
                onClick={() => setOrgan(option.value)}
                disabled={busy}
              >
                <OrganIcon name={option.value} />
                {option.label}
              </button>
            ))}
          </div>
        </div>

        <div className="scan-actions">
          <button
            className="btn scan-submit"
            onClick={handleIdentify}
            disabled={files.length === 0 || busy}
          >
            {busy
              ? <span className="spinner" />
              : <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8"
                  strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                  <path d="m12 3 2 6 6 2-6 2-2 6-2-6-6-2 6-2Z" />
                </svg>}
            {busy ? phaseLabel : error ? "Reintentar identificación" : "Identificar"}
          </button>
          {busy && <button type="button" className="btn ghost" onClick={() => {
            operation.current?.abort();
            setMessageTitle("Espera cancelada.");
            setMessage("Si el servidor ya estaba procesando la planta, la ficha puede aparecer en Mi jardín.");
          }}>Cancelar espera</button>}
          {files.length > 0 && (
            <button className="btn ghost" onClick={reset} disabled={busy}>
              Limpiar
            </button>
          )}
          <span className="scan-counter">
            <strong>{files.length}</strong> / {MAX_FILES} fotos
          </span>
        </div>
        {busy && <p className="scan-progress"><span role="status">{phaseLabel}</span> <span>{elapsed} s</span></p>}

        {error && (
          <div className="alert error scan-alert" role="alert">
            {error}
          </div>
        )}

        {message && (
          <div
            className={`alert ${
              messageTitle === "Información insuficiente." ? "warn" : "ok"
            } scan-alert`}
          >
            <strong>{messageTitle}</strong> {message}
            {messageTitle !== "Información insuficiente." && (
              <ul className="steps">
                <li>Acércate a la flor o a la hoja y evita el contraluz.</li>
                <li>Usa luz natural y espera a que la cámara enfoque.</li>
                <li>Prueba con 2 o 3 órganos distintos (flor, hoja, fruto).</li>
              </ul>
            )}
          </div>
        )}

        {candidates.length > 0 && (
          <div className="candidate-block">
            <div className="candidate-head">
              <h3>¿Cuál es tu planta?</h3>
              <p className="hint">
                La app encontró varias especies parecidas. Elige la que coincida
                con la tuya:
              </p>
            </div>
            <div className="candidates">
              {candidates.map((candidate) => (
                <CandidateCard
                  key={candidate.scientific_name}
                  candidate={candidate}
                  busy={busy}
                  onChoose={choose}
                  onTerm={setSelectedTerm}
                />
              ))}
            </div>
          </div>
        )}
      </div>
      <TermDialog term={selectedTerm} onClose={() => setSelectedTerm(null)} />
    </>
  );
}
