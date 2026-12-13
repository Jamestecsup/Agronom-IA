import { useEffect, useRef, useState } from "react";
import Markdown from "../components/Markdown";
import PlantPhoto from "../components/PlantPhoto";
import { deleteChat, getCapabilities, getChatHistory, listChatPlants, listIdentifiedPlants, sendChat } from "../api";
import Link from "../components/Link";
import Cover from "../components/Cover";
import ConfirmDialog from "../components/ConfirmDialog";
import { preparePhoto } from "../image";
import { navigate } from "../route";

export default function Chat({ initialPlant = "" }) {
  const [plants, setPlants] = useState([]);
  const [selectedId, setSelectedId] = useState(initialPlant);
  const [photo, setPhoto] = useState(null);
  const [vision, setVision] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);
  const [messages, setMessages] = useState([]);
  const [draft, setDraft] = useState("");
  const [loadingPlants, setLoadingPlants] = useState(true);
  const [loadingHistory, setLoadingHistory] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const bodyRef = useRef(null);
  const followLatest = useRef(true);
  const photoInput = useRef(null);
  const inputRef = useRef(null);
  const submitting = useRef(false);
  const activePlantId = useRef(selectedId);
  activePlantId.current = selectedId;
  const selectedPlant = plants.find((plant) => plant.id === selectedId);
  const conversations = plants.filter((plant) => plant.hasChat);
  const listed = selectedPlant && !selectedPlant.hasChat ? [selectedPlant, ...conversations] : conversations;
  const suggestions = ["¿Cuánto debo regarla?", "¿Qué luz necesita?", "¿Cómo evito plagas?"];

  useEffect(() => {
    let active = true;
    Promise.all([listIdentifiedPlants(), listChatPlants()])
      .then(([data, chats]) => {
        if (!active) return;
        const ids = new Set(chats.plant_ids);
        const items = data.plants.map((plant) => ({ ...plant, hasChat: ids.has(plant.id) }));
        setPlants(items);
        setSelectedId((current) =>
          items.some((plant) => plant.id === current) ? current : items.find((plant) => plant.hasChat)?.id || "",
        );
      })
      .catch((problem) => active && setError(problem.message))
      .finally(() => active && setLoadingPlants(false));
    getCapabilities().then((data) => {
      if (active) setVision(data.features.chat_photo);
    }).catch((problem) => {
      if (!active) return;
      setVision({
        available: false,
        reason: problem.status === 404
          ? "La API en ejecución aún no informa si el modelo admite fotos."
          : "No se pudo verificar si el modelo admite fotos.",
      });
    });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (initialPlant && plants.some((plant) => plant.id === initialPlant)) setSelectedId(initialPlant);
  }, [initialPlant, plants]);

  useEffect(() => {
    if (!selectedId) {
      setMessages([]);
      setLoadingHistory(false);
      return undefined;
    }
    let active = true;
    followLatest.current = true;
    setMessages([]);
    setError("");
    setBusy(false);
    setLoadingHistory(true);
    getChatHistory(selectedId)
      .then((data) => active && setMessages(data.messages || []))
      .catch((problem) => active && setError(problem.message))
      .finally(() => active && setLoadingHistory(false));
    return () => {
      active = false;
    };
  }, [selectedId]);

  useEffect(() => {
    const body = bodyRef.current;
    if (body && followLatest.current) body.scrollTop = body.scrollHeight;
  }, [messages, busy]);

  function selectPlant(id) {
    setSelectedId(id);
    setPhoto(null);
    navigate("/chat?plant=" + encodeURIComponent(id));
  }

  async function submit(event) {
    event.preventDefault();
    const text = draft.trim();
    if ((!text && !photo) || !selectedPlant || submitting.current || busy || deleting || loadingHistory) return;
    submitting.current = true;
    followLatest.current = true;
    const plantId = selectedPlant.id;
    const outgoing = { id: `local-${Date.now()}`, role: "user", content: text || "Foto de progreso" };
    setMessages((previous) => [...previous, outgoing]);
    setDraft("");
    setError("");
    setBusy(true);
    try {
      const image = photo && vision?.available ? await preparePhoto(photo) : null;
      const data = await sendChat(text, plantId, image);
      if (!selectedPlant.hasChat) {
        setPlants((items) => items.map((plant) => plant.id === plantId ? { ...plant, hasChat: true } : plant));
      }
      if (activePlantId.current === plantId) {
        setPhoto(null);
        setMessages((previous) => [
          ...previous,
          { id: `reply-${Date.now()}`, role: "assistant", content: data.reply },
        ]);
      }
    } catch (problem) {
      if (activePlantId.current === plantId) {
        setMessages((previous) => previous.filter((message) => message !== outgoing));
        setDraft(draft);
        setError(problem.message);
      }
    } finally {
      submitting.current = false;
      if (activePlantId.current === plantId) setBusy(false);
    }
  }

  async function removeConversation() {
    const id = deleteTarget.id;
    setDeleting(true);
    setError("");
    try {
      await deleteChat(id);
      setPlants((items) => items.map((plant) => plant.id === id ? { ...plant, hasChat: false } : plant));
      if (activePlantId.current === id) {
        const next = conversations.find((plant) => plant.id !== id);
        setMessages([]);
        setDraft("");
        setPhoto(null);
        setSelectedId(next?.id || "");
        navigate(next ? "/chat?plant=" + encodeURIComponent(next.id) : "/chat", true);
      }
    } catch (problem) {
      setError(problem.message);
    } finally {
      setDeleteTarget(null);
      setDeleting(false);
    }
  }

  return (
    <section className="chat-page">
      <aside className="chat-plant-list" aria-label="Conversaciones">
        <div className="chat-page-heading">
          <h2>Conversaciones</h2>
          {conversations.length > 0 && (
            <span className="chat-count" aria-label={`${conversations.length} conversaciones`}>{conversations.length}</span>
          )}
        </div>
        {loadingPlants ? (
          <p className="chat-empty-list">Cargando conversaciones…</p>
        ) : listed.length === 0 ? (
          <div className="chat-empty-list">
            <span className="chat-empty-icon" aria-hidden="true">✿</span>
            <p>Aún no tienes conversaciones.</p>
          </div>
        ) : (
          <>
            <label className="chat-plant-picker">
              Conversaciones
              <select value={selectedId} disabled={busy || deleting} onChange={(event) => selectPlant(event.target.value)}>
                {selectedPlant && !selectedPlant.hasChat && <option value={selectedId}>Nueva conversación</option>}
                {conversations.map((plant) => <option key={plant.id} value={plant.id}>
                  {plant.common_name || plant.scientific_name} · {new Date(plant.created_at).toLocaleDateString("es-PE")}
                </option>)}
              </select>
            </label>
            <div className="chat-plant-options">
              {listed.map((plant) => (
                <button
                  key={plant.id}
                  className={`chat-plant-option ${selectedId === plant.id ? "active" : ""}`}
                  disabled={busy || deleting}
                  aria-pressed={selectedId === plant.id}
                  onClick={() => selectPlant(plant.id)}
                >
                  <span className="chat-plant-thumb" aria-hidden="true">
                    <Cover id={plant.id} alt="" />
                  </span>
                  <span className="chat-plant-copy">
                    <strong>{plant.common_name || plant.scientific_name}</strong>
                    <em>{plant.scientific_name}</em>
                  </span>
                  <span className="chat-plant-date">
                    {plant.hasChat
                      ? new Date(plant.created_at).toLocaleDateString("es-PE", { day: "numeric", month: "short" })
                      : "Nueva"}
                  </span>
                </button>
              ))}
            </div>
          </>
        )}
        <Link className="chat-garden-link" to="/garden">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8"
            strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M12 5v14M5 12h14" />
          </svg>
          Iniciar un chat desde mi jardín
        </Link>
      </aside>

      <div className="chat-conversation">
        <header className="chat-conversation-head">
          {selectedPlant ? (
            <span className="chat-head-avatar">
              <Cover id={selectedPlant.id} alt={selectedPlant.common_name || selectedPlant.scientific_name} />
            </span>
          ) : (
            <span className="chat-head-avatar chat-head-avatar-empty" aria-hidden="true">
              <PlantPhoto />
            </span>
          )}
          <div className="chat-conversation-title">
            <span className="chat-head-eyebrow"><i aria-hidden="true" />Asistente botánico</span>
            <strong>{selectedPlant?.common_name || selectedPlant?.scientific_name || "Chat botánico"}</strong>
            <span>
              {selectedPlant
                ? `${selectedPlant.scientific_name} · ${Math.round(selectedPlant.confidence * 100)}% de similitud`
                : "Tus conversaciones se guardan en tu cuenta"}
            </span>
          </div>
          {selectedPlant?.hasChat && <details className="chat-menu" key={selectedId}>
            <summary aria-label="Opciones del chat" title="Opciones del chat">
              <span aria-hidden="true">•••</span>
            </summary>
            <button className="btn ghost" disabled={busy || loadingHistory || deleting} onClick={(event) => {
              const menu = event.currentTarget.closest("details");
              menu.open = false;
              menu.querySelector("summary").focus();
              setDeleteTarget(selectedPlant);
            }}>
              Eliminar conversación
            </button>
          </details>}
        </header>

        <div className="chat-conversation-body" ref={bodyRef} role="region" aria-label="Historial de mensajes"
          tabIndex={0} onScroll={({ currentTarget: body }) => {
            followLatest.current = body.scrollHeight - body.clientHeight - body.scrollTop <= 24;
          }}>
          {!selectedPlant && !loadingPlants && (
            <div className="chat-welcome">
              <span className="chat-welcome-avatar chat-welcome-avatar-empty" aria-hidden="true">
                <PlantPhoto />
              </span>
              <h3>Tu asistente botánico</h3>
              <p>Elige una planta en tu jardín y abre su ficha para iniciar una conversación.</p>
              <Link className="chat-welcome-link" to="/garden">Ir a mi jardín</Link>
            </div>
          )}
          {selectedPlant && loadingHistory && <p className="chat-status" role="status">Recuperando conversación…</p>}
          {selectedPlant && !loadingHistory && messages.length === 0 && (
            <div className="chat-welcome">
              <span className="chat-welcome-avatar">
                <Cover id={selectedPlant.id} alt="" />
              </span>
              <h3>Conversemos sobre {selectedPlant.common_name || selectedPlant.scientific_name}</h3>
              <p>Pregúntame sobre sus cuidados, riego, luz, suelo o posibles plagas.</p>
              <div className="chat-suggestions">
                {suggestions.map((question) => (
                  <button key={question} type="button" className="chat-suggestion" onClick={() => {
                    setDraft(question);
                    inputRef.current?.focus();
                  }}>{question}</button>
                ))}
              </div>
            </div>
          )}
          {messages.map((message) => (
            <div key={message.id} className={`chat-message ${message.role}`}>
              {message.role === "assistant" && (
                <span className="chat-avatar" aria-hidden="true">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"
                    strokeLinecap="round" strokeLinejoin="round">
                    <path d="M12 21v-9m0 2c-5 0-8-3-8-8 5 0 8 3 8 8Zm0-3c0-5 3-8 8-8 0 5-3 8-8 8Z" />
                  </svg>
                </span>
              )}
              <div className="chat-bubble">
                {message.role === "assistant" ? <Markdown text={message.content} /> : message.content}
              </div>
            </div>
          ))}
          {busy && (
            <div className="chat-message assistant" role="status">
              <span className="chat-avatar" aria-hidden="true">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"
                  strokeLinecap="round" strokeLinejoin="round">
                  <path d="M12 21v-9m0 2c-5 0-8-3-8-8 5 0 8 3 8 8Zm0-3c0-5 3-8 8-8 0 5-3 8-8 8Z" />
                </svg>
              </span>
              <div className="chat-bubble chat-typing">
                <span /><span /><span />
                <em className="chat-visually-hidden">Escribiendo…</em>
              </div>
            </div>
          )}
          {error && <div className="alert error" role="alert">{error}</div>}
        </div>

        <form className="chat-page-form" onSubmit={submit}>
          {photo && (
            <div className="chat-photo-chip">
              <span>{photo.name}</span>
              <button type="button" aria-label="Quitar foto" onClick={() => setPhoto(null)}>×</button>
            </div>
          )}
          <div className="chat-composer">
            <input
              ref={inputRef}
              value={draft}
              onChange={(event) => setDraft(event.target.value)}
              placeholder={selectedPlant ? "Escribe tu pregunta…" : "Primero identifica una planta"}
              disabled={!selectedPlant || busy || loadingHistory}
              aria-label="Mensaje para el asistente botánico"
              maxLength={4000}
            />
            <button className="chat-icon-btn" type="button" disabled={!selectedPlant || busy || !vision?.available}
              aria-label="Adjuntar foto" title={vision?.reason || "Adjuntar foto"}
              aria-describedby="chat-photo-reason" onClick={() => photoInput.current?.click()}>
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"
                strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="M4 8h3l2-3h6l2 3h3v11H4Z" />
                <circle cx="12" cy="13" r="3.6" />
              </svg>
            </button>
            <input ref={photoInput} type="file" accept="image/jpeg,image/png,image/webp" hidden
              disabled={!selectedPlant || busy || !vision?.available} onChange={(event) => {
                const file = event.target.files[0];
                setPhoto(file && file.size <= 8 * 1024 * 1024 ? file : null);
                if (file && file.size > 8 * 1024 * 1024) setError("La foto supera 8 MB.");
                event.target.value = "";
              }} />
            <button className="chat-send" type="submit"
              disabled={!selectedPlant || busy || loadingHistory || (!draft.trim() && !photo)}
              aria-label="Enviar mensaje" title="Enviar mensaje">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.9"
                strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <path d="m4 12 16-8-5 16-3.5-6.5L4 12Z" />
              </svg>
            </button>
          </div>
          <small id="chat-photo-reason" className="chat-photo-note">{vision?.reason || ""}</small>
        </form>
      </div>
      {deleteTarget && <ConfirmDialog title="Eliminar conversación"
        text={`Se eliminarán los mensajes y las fotos de progreso de ${deleteTarget.common_name || deleteTarget.scientific_name}. Su ficha seguirá en tu jardín.`}
        confirmLabel="Eliminar" busy={deleting} onConfirm={removeConversation} onClose={() => setDeleteTarget(null)} />}
    </section>
  );
}
