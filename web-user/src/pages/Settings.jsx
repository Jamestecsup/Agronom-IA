import { useEffect, useState } from "react";
import { OPTIONS, DEFAULT_APPEARANCE, saveAppearance } from "../appearance";
import { deleteAllChats, deleteAllPlants, deleteChat, deletePlant, getPlantNetKey, listIdentifiedPlants, listPresets,
  listProviders, probePlantNetKey, probeProvider, removePlantNetKey, removeProvider, savePlantNetKey, savePreferences,
  saveProvider, selectProvider } from "../api";
import ConfirmDialog from "../components/ConfirmDialog";

const labels = {
  mode: "Tema", accent: "Acento", font: "Tipografía", scale: "Tamaño de texto",
  density: "Densidad", garden: "Diseño del jardín", motion: "Movimiento",
};

const ICONS = {
  sliders: <>
    <path d="M4 7h9" /><path d="M17 7h3" /><circle cx="15" cy="7" r="2" />
    <path d="M4 17h3" /><path d="M11 17h9" /><circle cx="9" cy="17" r="2" />
  </>,
  spark: <path d="m12 3 1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9Z" />,
  key: <>
    <circle cx="8" cy="15" r="3.5" /><path d="m10.5 12.5 7-7" />
    <path d="m15 8 2 2" /><path d="m17.5 5.5 2 2" />
  </>,
  shield: <>
    <path d="M12 3 5 6v5c0 4.4 2.9 8.3 7 10 4.1-1.7 7-5.6 7-10V6Z" />
    <path d="m9 12 2 2 4-4" />
  </>,
  user: <>
    <circle cx="12" cy="8" r="3.5" />
    <path d="M5 20c0-3.4 3.1-5.5 7-5.5s7 2.1 7 5.5" />
  </>,
  eye: <>
    <path d="M2.5 12S6 6.5 12 6.5 21.5 12 21.5 12 18 17.5 12 17.5 2.5 12 2.5 12Z" />
    <circle cx="12" cy="12" r="2.5" />
  </>,
  check: <path d="m5 12.5 4.5 4.5L19 7.5" />,
  reset: <><path d="M4 11a8 8 0 1 1 2.3 6.2" /><path d="M4 5v6h6" /></>,
  plus: <path d="M12 5v14M5 12h14" />,
  trash: <>
    <path d="M4 7h16" /><path d="M9 7V4h6v3" /><path d="m6 7 1 13h10l1-13" />
    <path d="M10 11v5M14 11v5" />
  </>,
  alert: <>
    <path d="M12 4 2.5 20h19Z" /><path d="M12 10v4" /><path d="M12 17h.01" />
  </>,
  plug: <>
    <path d="M9 3v5M15 3v5" /><path d="M6 8h12v4a6 6 0 0 1-12 0Z" /><path d="M12 18v3" />
  </>,
};

function SettingsIcon({ name, className }) {
  return <svg className={className} viewBox="0 0 24 24" fill="none" stroke="currentColor"
    strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{ICONS[name]}</svg>;
}

export default function Settings({ username, appearance, onAppearance }) {
  const [data, setData] = useState({ providers: [], active_id: null });
  const [presets, setPresets] = useState([]);
  const [plants, setPlants] = useState([]);
  const [edit, setEdit] = useState(null);
  const [preset, setPreset] = useState("");
  const [confirm, setConfirm] = useState(null);
  const [plant, setPlant] = useState("");
  const [busy, setBusy] = useState(false);
  const [ready, setReady] = useState(false);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");
  const [plantNet, setPlantNet] = useState(null);
  const [plantNetTest, setPlantNetTest] = useState(null);
  useEffect(() => {
    let active = true;
    Promise.all([listProviders(), listPresets(), listIdentifiedPlants(), getPlantNetKey()])
      .then(([profiles, choices, garden, credential]) => {
        if (!active) return;
        setData(profiles);
        setPresets(choices.presets);
        setPlants(garden.plants);
        setPlantNet(credential);
        setReady(true);
      }).catch((reason) => { if (active) setError(reason.message); });
    return () => { active = false; };
  }, []);

  function appearanceChange(values) { onAppearance(saveAppearance(values)); }

  async function perform(action, message) {
    if (busy) return;
    setBusy(true);
    setNotice("");
    setError("");
    try {
      await action();
      setConfirm(null);
      setNotice(message);
    } catch (problem) {
      setConfirm(null);
      setError(problem.message);
    } finally { setBusy(false); }
  }

  async function providerAction(action) {
    await action();
    setData(await listProviders());
  }

  function submitProvider(event) {
    event.preventDefault();
    if (busy) return;
    const form = event.currentTarget;
    const value = Object.fromEntries(new FormData(form));
    form.elements.api_key.value = "";
    if (!value.api_key) delete value.api_key;
    for (const key of ["context_window", "max_output_tokens", "max_concurrency"]) {
      if (value[key]) value[key] = Number(value[key]);
      else delete value[key];
    }
    perform(async () => {
      await providerAction(() => {
        const sent = saveProvider(value, edit?.id);
        delete value.api_key;
        return sent;
      });
      setEdit(null);
      setPreset("");
      form.reset();
    }, "Proveedor guardado. Prueba la conexión antes de activarlo.");
  }

  function submitPlantNet(event) {
    event.preventDefault();
    if (busy) return;
    const form = event.currentTarget;
    const value = String(new FormData(form).get("plantnet_key") || "").trim();
    form.reset();
    setPlantNetTest(null);
    if (!value) return;
    perform(async () => setPlantNet(await savePlantNetKey(value)), "Clave de Pl@ntNet guardada.");
  }

  function testPlantNet(form) {
    if (busy) return;
    const value = String(new FormData(form).get("plantnet_key") || "").trim();
    setPlantNetTest(null);
    perform(async () => {
      setPlantNetTest(await probePlantNetKey(value || undefined));
    }, "La clave de Pl@ntNet funciona.");
  }

  const selectedPlant = plants.find((item) => item.id === plant);
  const defaults = edit || presets[preset] || {};
  const plantNetLabel = !plantNet ? "Cargando" : plantNet.source === "user" ? "Tu clave"
    : plantNet.source === "system" ? "Clave del sistema" : "Sin clave";
  return <section className="settings-page" aria-labelledby="settings-heading">
    <header className="settings-hero">
      <div className="settings-hero-copy">
        <span className="settings-eyebrow"><SettingsIcon name="sliders" /> Preferencias de la cuenta</span>
        <h1 id="settings-heading">Ajustes</h1>
        <p>Configura la apariencia, conecta tus servicios y decide qué datos conservar.</p>
      </div>
      <div className="settings-hero-side">
        <span className="settings-user-chip"><SettingsIcon name="user" /> {username}</span>
        <nav className="settings-jump" aria-label="Secciones de ajustes">
          <a href="#appearance">Apariencia</a>
          <a href="#models">Modelos</a>
          <a href="#plantnet">Pl@ntNet</a>
          <a href="#account">Cuenta</a>
          <a href="#privacy">Privacidad</a>
        </nav>
      </div>
    </header>
    {error && <p className="alert error" role="alert">{error}</p>}
    {notice && <p className="alert ok" role="status">{notice}</p>}
    <div className="settings-grid">
      <article className="settings-card card inset" id="appearance" aria-labelledby="appearance-heading">
        <header className="settings-card-head">
          <span className="settings-card-icon"><SettingsIcon name="sliders" /></span>
          <div className="settings-card-title">
            <h2 id="appearance-heading">Apariencia</h2>
            <p>Tema, acento, tipografía y tamaño de lectura.</p>
          </div>
          <span className="settings-badge">7 preferencias</span>
        </header>
        <form onSubmit={(event) => { event.preventDefault(); perform(() => savePreferences(appearance), "Apariencia sincronizada."); }}>
          <div className="field-grid">
            {Object.entries(OPTIONS).map(([key, options]) => <label key={key}>{labels[key]}
              <select value={appearance[key]} onChange={(event) => appearanceChange({ ...appearance, [key]: event.target.value })}>
                {Object.entries(options).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </select></label>)}
          </div>
          <div className="theme-preview">
            <SettingsIcon name="eye" />
            <div><strong>Vista previa</strong><p>Revisa el contraste y la lectura antes de guardar.</p></div>
          </div>
          <div className="settings-actions actions">
            <button className="btn" disabled={busy}><SettingsIcon name="check" /> Guardar apariencia</button>
            <button className="btn ghost" type="button" disabled={busy}
              onClick={() => appearanceChange(DEFAULT_APPEARANCE)}>
              <SettingsIcon name="reset" /> Restablecer
            </button>
          </div>
        </form>
      </article>

      <article className="settings-card card inset" id="models" aria-labelledby="models-heading">
        <header className="settings-card-head">
          <span className="settings-card-icon"><SettingsIcon name="spark" /></span>
          <div className="settings-card-title">
            <h2 id="models-heading">Modelos de IA</h2>
            <p>Prueba, activa o retira los proveedores de tu cuenta.</p>
          </div>
          <span className={`settings-badge ${data.active_id ? "ok" : ""}`}>
            {data.active_id ? "Modelo propio" : "Modelo del sistema"}
          </span>
        </header>
        {ready && <button className="btn ghost" disabled={busy || data.active_id == null}
          onClick={() => perform(() => providerAction(() => selectProvider(null, false)), "Modelo del sistema activo.")}>
          {data.active_id == null ? "Modelo del sistema activo" : "Usar modelo del sistema"}
        </button>}
        {!ready && !error && <p role="status">Cargando proveedores…</p>}
        <ul className="provider-list">{data.providers.map((provider) => <li key={provider.id}
          className={data.active_id === provider.id ? "provider active" : "provider"}>
          <div className="provider-top">
            <span className="provider-avatar">{(provider.name || "?").slice(0, 1).toUpperCase()}</span>
            <div className="provider-copy">
              <strong>{provider.name}{data.active_id === provider.id ? " · Activo" : ""}</strong>
              <span>{provider.model}</span>
            </div>
            {data.active_id === provider.id && <span className="provider-active-pill"><SettingsIcon name="check" /> Activo</span>}
          </div>
          <div className="provider-meta">
            <span><SettingsIcon name="key" /> clave terminada en {provider.key_suffix}</span>
            <span className={`provider-status ${provider.status}`}>
              {provider.status === "activo" ? `Prueba: ${provider.latency_ms} ms · visión ${provider.supports_vision ? "sí" : "no"} · JSON ${provider.supports_json_mode ? "sí" : "no"}`
                : provider.status === "fallido" ? "La conexión falló" : "Pendiente de prueba"}
            </span>
          </div>
          <div className="settings-actions actions">
            <button className="btn ghost small" disabled={busy} onClick={() => perform(() => providerAction(() => probeProvider(provider.id)), "Prueba terminada.")}>Probar conexión</button>
            <button className="btn ghost small" disabled={busy || provider.status !== "activo" || data.active_id === provider.id}
              onClick={() => setConfirm({ kind: "activate", provider })}>Activar</button>
            <button className="btn ghost small" disabled={busy} onClick={() => setEdit(provider)}>Editar</button>
            <button className="btn ghost small" disabled={busy} onClick={() => setConfirm({ kind: "remove", provider })}>Eliminar</button>
          </div>
        </li>)}</ul>
        <h3 className="settings-subhead"><SettingsIcon name={edit ? "sliders" : "plus"} /> {edit ? "Editar proveedor" : "Añadir proveedor"}</h3>
        {!edit && <label>Rellenar con un modelo conocido
          <select onChange={(event) => setPreset(event.target.value)} value={preset}>
            <option value="">Configuración propia</option>
            {presets.map((item, i) => <option key={item.model} value={i}>{item.name}</option>)}
          </select>
        </label>}
        <form key={edit?.id || "new-" + preset} onSubmit={submitProvider}>
          <div className="field-grid">
            <label>Nombre<input name="name" required maxLength={80} defaultValue={defaults.name} /></label>
            <label>URL base<input name="base_url" required type="url" maxLength={500} defaultValue={defaults.base_url} /></label>
            <label>Identificador del modelo<input name="model" required maxLength={160} defaultValue={defaults.model} /></label>
            <label>{edit ? "Nueva clave (opcional)" : "Clave del proveedor"}<input name="api_key" type="password"
              required={!edit} minLength={8} maxLength={1024} autoComplete="new-password" /></label>
          </div>
          <details><summary>Límites de contexto y concurrencia</summary><div className="field-grid">
            <label>Ventana de contexto<input type="number" name="context_window" min="1024" max="262144" defaultValue={defaults.context_window} /></label>
            <label>Tokens de salida<input type="number" name="max_output_tokens" min="128" max="8192" defaultValue={defaults.max_output_tokens} /></label>
            <label>Llamadas simultáneas<input type="number" name="max_concurrency" min="1" max="4" defaultValue={defaults.max_concurrency} /></label>
          </div></details>
          <div className="settings-actions actions">
            <button className="btn" disabled={busy}>{edit ? "Guardar cambios" : "Añadir proveedor"}</button>
            {edit && <button type="button" className="btn ghost" disabled={busy} onClick={() => setEdit(null)}>Cancelar edición</button>}
          </div>
        </form>
      </article>

      <article className="settings-card card inset" id="plantnet" aria-labelledby="plantnet-heading">
        <header className="settings-card-head">
          <span className="settings-card-icon"><SettingsIcon name="key" /></span>
          <div className="settings-card-title">
            <h2 id="plantnet-heading">Pl@ntNet</h2>
            <p>Clave obligatoria para identificar plantas desde las fotos.</p>
          </div>
          <span className={`settings-badge ${plantNet?.source === "user" ? "ok" : plantNet?.source === "none" ? "warn" : ""}`}>
            {plantNetLabel}
          </span>
        </header>
        {!plantNet && !error && <p role="status">Cargando credencial…</p>}
        {plantNet && <div className={`credential-status ${plantNet.source}`}>
          <SettingsIcon name={plantNet.source === "none" ? "alert" : "check"} />
          <p>{plantNet.source === "user" ? `Usando tu clave terminada en ${plantNet.key_suffix}.`
            : plantNet.source === "system" ? "Usando la clave del sistema."
              : "No hay ninguna clave configurada: la identificación no funcionará hasta que guardes una."}</p>
        </div>}
        <form onSubmit={submitPlantNet}>
          <label>{plantNet?.user_configured ? "Nueva clave (opcional)" : "Clave de Pl@ntNet"}
            <input name="plantnet_key" type="password" required={plantNet?.source === "none"}
              minLength={8} maxLength={1024} autoComplete="new-password" />
          </label>
          <div className="settings-actions actions">
            <button className="btn" disabled={busy}><SettingsIcon name="check" /> Guardar clave</button>
            <button className="btn ghost" disabled={busy} type="button"
              onClick={(event) => testPlantNet(event.currentTarget.form)}>
              <SettingsIcon name="plug" /> Probar clave
            </button>
            {plantNet?.user_configured && <button className="btn ghost" disabled={busy} type="button"
              onClick={() => perform(async () => { setPlantNetTest(null); setPlantNet(await removePlantNetKey()); },
                "Clave eliminada. Se usará la del sistema.")}>
              Quitar mi clave
            </button>}
          </div>
        </form>
        {plantNetTest && <p className="hint credential-test" role="status">
          <SettingsIcon name="check" /> Clave válida{plantNetTest.plan ? ` · plan ${plantNetTest.plan}` : ""}
          {plantNetTest.status ? ` (${plantNetTest.status})` : ""} · {plantNetTest.latency_ms} ms.
        </p>}
      </article>

      <article className="settings-card card inset" id="account" aria-labelledby="account-heading">
        <header className="settings-card-head">
          <span className="settings-card-icon"><SettingsIcon name="user" /></span>
          <div className="settings-card-title">
            <h2 id="account-heading">Cuenta</h2>
            <p>Datos de la sesión activa en este dispositivo.</p>
          </div>
        </header>
        <div className="account-row">
          <span className="account-avatar">{(username || "?").slice(0, 1).toUpperCase()}</span>
          <div className="account-copy"><strong>{username}</strong><span>Sesión activa</span></div>
        </div>
      </article>

      <article className="settings-card card inset danger-zone" id="privacy" aria-labelledby="privacy-heading">
        <header className="settings-card-head">
          <span className="settings-card-icon"><SettingsIcon name="shield" /></span>
          <div className="settings-card-title">
            <h2 id="privacy-heading">Datos y privacidad</h2>
            <p>Elimina conversaciones o identificaciones de tu cuenta. Estas acciones no se pueden deshacer.</p>
          </div>
          <span className="settings-badge danger">Zona sensible</span>
        </header>
        <label className="privacy-picker">Planta
          <select value={plant} onChange={(event) => setPlant(event.target.value)}>
            <option value="">Elige una planta</option>
            {plants.map((item) => <option key={item.id} value={item.id}>{item.common_name || item.scientific_name}</option>)}
          </select>
        </label>
        <div className="privacy-groups">
          <div className="privacy-group">
            <span className="privacy-group-label">Planta seleccionada</span>
            <div className="settings-actions actions">
              <button className="btn ghost danger" disabled={!plant || busy} onClick={() => setConfirm({ kind: "plantChat" })}>
                <SettingsIcon name="trash" /> Eliminar chat de la planta
              </button>
              <button className="btn ghost danger" disabled={!plant || busy} onClick={() => setConfirm({ kind: "plant" })}>
                <SettingsIcon name="trash" /> Eliminar planta seleccionada
              </button>
            </div>
          </div>
          <div className="privacy-group">
            <span className="privacy-group-label">Todo tu jardín</span>
            <div className="settings-actions actions">
              <button className="btn ghost danger" disabled={busy} onClick={() => setConfirm({ kind: "allChats" })}>
                <SettingsIcon name="trash" /> Eliminar todos los chats
              </button>
              <button className="btn ghost danger" disabled={plants.length === 0 || busy} onClick={() => setConfirm({ kind: "allPlants" })}>
                <SettingsIcon name="trash" /> Eliminar todas las plantas
              </button>
            </div>
          </div>
        </div>
      </article>
    </div>
    {confirm && <ConfirmDialog busy={busy}
      title={confirm.kind === "activate" ? "Activar proveedor" : "Confirmar eliminación"}
      text={confirm.kind === "activate"
        ? `Aceptas que ${confirm.provider.name} (${confirm.provider.base_url}) reciba los datos necesarios para procesar fichas, conversaciones, fotos y horarios según el uso.`
        : confirm.kind === "remove" ? "Se eliminarán el perfil y su credencial."
          : confirm.kind === "plantChat" ? `Se eliminarán los mensajes y fotos de progreso del chat de ${selectedPlant?.common_name || selectedPlant?.scientific_name || "la planta"}. La ficha seguirá en tu jardín.`
            : confirm.kind === "allChats" ? "Se eliminarán los mensajes y las fotos de progreso de todas las conversaciones. Las plantas seguirán en tu jardín."
              : confirm.kind === "plant" ? `Se eliminará ${selectedPlant?.common_name || selectedPlant?.scientific_name || "la planta"} por completo: ficha, fotos, chat, tareas de cuidado e historial de identificación.`
                : "Se eliminarán todas las plantas con sus fichas, fotos, chats y tareas de cuidado."}
      confirmLabel={confirm.kind === "activate" ? "Acepto y activo" : "Eliminar"}
      onClose={() => setConfirm(null)} onConfirm={() => perform(async () => {
        if (confirm.kind === "activate") await providerAction(() => selectProvider(confirm.provider.id, true));
        else if (confirm.kind === "remove") await providerAction(() => removeProvider(confirm.provider.id));
        else if (confirm.kind === "plantChat") await deleteChat(plant);
        else if (confirm.kind === "allChats") await deleteAllChats();
        else if (confirm.kind === "plant") await deletePlant(plant);
        else await deleteAllPlants();
        if (confirm.kind !== "activate" && confirm.kind !== "remove") {
          const remaining = (await listIdentifiedPlants()).plants;
          setPlants(remaining);
          if (!remaining.some((item) => item.id === plant)) setPlant("");
        }
      }, confirm.kind === "activate" ? "Proveedor activo." : "Eliminación completada.")} />}
  </section>;
}
