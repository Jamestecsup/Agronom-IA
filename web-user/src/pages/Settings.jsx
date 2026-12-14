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
  return <section aria-labelledby="settings-heading">
    <div className="section-heading"><div><h1 id="settings-heading">Ajustes</h1><p>Personaliza tu espacio y controla tus datos.</p></div></div>
    {error && <p className="alert error" role="alert">{error}</p>}
    {notice && <p className="alert ok" role="status">{notice}</p>}
    <div className="settings-grid">
      <section className="card inset" aria-labelledby="appearance-heading">
        <h2 id="appearance-heading">Apariencia</h2>
        <form onSubmit={(event) => { event.preventDefault(); perform(() => savePreferences(appearance), "Apariencia sincronizada."); }}>
          <div className="field-grid">
            {Object.entries(OPTIONS).map(([key, options]) => <label key={key}>{labels[key]}
              <select value={appearance[key]} onChange={(event) => appearanceChange({ ...appearance, [key]: event.target.value })}>
                {Object.entries(options).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </select></label>)}
          </div>
          <div className="theme-preview"><strong>Vista previa</strong><p>Revisa el contraste y la lectura antes de guardar.</p></div>
          <div className="actions">
            <button className="btn" disabled={busy}>Guardar apariencia</button>
            <button className="btn ghost" type="button" onClick={() => appearanceChange(DEFAULT_APPEARANCE)}>Restablecer</button>
          </div>
        </form>
      </section>
      <section className="card inset" aria-labelledby="provider-heading">
        <h2 id="provider-heading">Modelos de IA</h2>
        {ready && <button className="btn ghost" disabled={busy || data.active_id == null}
          onClick={() => perform(() => providerAction(() => selectProvider(null, false)), "Modelo del sistema activo.")}>
          {data.active_id == null ? "Modelo del sistema activo" : "Usar modelo del sistema"}
        </button>}
        {!ready && !error && <p role="status">Cargando proveedores…</p>}
        <ul className="provider-list">{data.providers.map((provider) => <li key={provider.id}>
          <strong>{provider.name}{data.active_id === provider.id ? " · Activo" : ""}</strong>
          <span>{provider.model} · clave terminada en {provider.key_suffix}</span>
          <span>{provider.status === "activo" ? `Prueba: ${provider.latency_ms} ms · visión ${provider.supports_vision ? "sí" : "no"} · JSON ${provider.supports_json_mode ? "sí" : "no"}`
            : provider.status === "fallido" ? "La conexión falló" : "Pendiente de prueba"}</span>
          <div className="actions">
            <button className="btn ghost" disabled={busy} onClick={() => perform(() => providerAction(() => probeProvider(provider.id)), "Prueba terminada.")}>Probar conexión</button>
            <button className="btn ghost" disabled={busy || provider.status !== "activo" || data.active_id === provider.id}
              onClick={() => setConfirm({ kind: "activate", provider })}>Activar</button>
            <button className="btn ghost" disabled={busy} onClick={() => setEdit(provider)}>Editar</button>
            <button className="btn ghost" disabled={busy} onClick={() => setConfirm({ kind: "remove", provider })}>Eliminar</button>
          </div>
        </li>)}</ul>
        <h3>{edit ? "Editar proveedor" : "Añadir proveedor"}</h3>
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
          <div className="actions">
            <button className="btn" disabled={busy}>{edit ? "Guardar cambios" : "Añadir proveedor"}</button>
            {edit && <button type="button" className="btn ghost" onClick={() => setEdit(null)}>Cancelar edición</button>}
          </div>
        </form>
      </section>
      <section className="card inset" aria-labelledby="plantnet-heading">
        <h2 id="plantnet-heading">Pl@ntNet</h2>
        <p>La clave de Pl@ntNet es obligatoria para identificar plantas. Guarda la tuya aquí; si no, se usa la del sistema.</p>
        {!plantNet && !error && <p role="status">Cargando credencial…</p>}
        {plantNet && <p>
          {plantNet.source === "user" ? `Usando tu clave terminada en ${plantNet.key_suffix}.`
            : plantNet.source === "system" ? "Usando la clave del sistema."
            : "No hay ninguna clave configurada: la identificación no funcionará hasta que guardes una."}
        </p>}
        <form onSubmit={submitPlantNet}>
          <label>{plantNet?.user_configured ? "Nueva clave (opcional)" : "Clave de Pl@ntNet"}
            <input name="plantnet_key" type="password" required={plantNet?.source === "none"}
              minLength={8} maxLength={1024} autoComplete="new-password" />
          </label>
          <div className="actions">
            <button className="btn" disabled={busy}>Guardar clave</button>
            <button type="button" className="btn ghost" disabled={busy}
              onClick={(event) => testPlantNet(event.currentTarget.form)}>Probar clave</button>
            {plantNet?.user_configured && <button type="button" className="btn ghost" disabled={busy}
              onClick={() => perform(async () => { setPlantNetTest(null); setPlantNet(await removePlantNetKey()); },
                "Clave eliminada. Se usará la del sistema.")}>
              Quitar mi clave
            </button>}
          </div>
        </form>
        {plantNetTest && <p className="hint" role="status">
          Clave válida{plantNetTest.plan ? ` · plan ${plantNetTest.plan}` : ""}
          {plantNetTest.status ? ` (${plantNetTest.status})` : ""} · {plantNetTest.latency_ms} ms.
        </p>}
      </section>
      <section className="card inset" aria-labelledby="privacy-heading">
        <h2 id="privacy-heading">Datos y privacidad</h2>
        <p>Elimina conversaciones o identificaciones de tu cuenta. Estas acciones no se pueden deshacer.</p>
        <label>Planta<select value={plant} onChange={(event) => setPlant(event.target.value)}><option value="">Elige una planta</option>
          {plants.map((item) => <option key={item.id} value={item.id}>{item.common_name || item.scientific_name}</option>)}
        </select></label>
        <div className="actions">
          <button className="btn ghost" disabled={!plant || busy} onClick={() => setConfirm({ kind: "plantChat" })}>Eliminar chat de la planta</button>
          <button className="btn ghost" disabled={!plant || busy} onClick={() => setConfirm({ kind: "plant" })}>Eliminar planta seleccionada</button>
          <button className="btn ghost" disabled={busy} onClick={() => setConfirm({ kind: "allChats" })}>Eliminar todos los chats</button>
          <button className="btn ghost" disabled={plants.length === 0 || busy} onClick={() => setConfirm({ kind: "allPlants" })}>Eliminar todas las plantas</button>
        </div>
      </section>
      <section className="card inset" aria-labelledby="account-heading">
        <h2 id="account-heading">Cuenta</h2><p>Sesión de <strong>{username}</strong>.</p>
      </section>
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
