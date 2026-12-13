import { useEffect, useState } from "react";
import { getPlant, getPlantCoverUrl } from "../api";
import Link from "../components/Link";
import Result from "./Result";
import { navigate } from "../route";

export default function Plant({ id }) {
  const [entry, setEntry] = useState(null);
  const [error, setError] = useState("");
  useEffect(() => {
    let active = true;
    let photo;
    getPlant(id).then((data) => {
      if (!active) return;
      setEntry({ plant: data.plant, createdAt: data.summary.created_at });
      return getPlantCoverUrl(id).then((url) => {
        photo = url;
        if (active) setEntry((current) => ({ ...current, photo }));
        else if (photo) URL.revokeObjectURL(photo);
      });
    }).catch((error) => { if (active) setError(error.message); });
    return () => { active = false; if (photo) URL.revokeObjectURL(photo); };
  }, [id]);
  if (error) return <p role="alert">{error}</p>;
  if (!entry) return <p role="status">Cargando la ficha…</p>;
  return <Result entry={entry} onBack={() => navigate("/garden")}
    action={<Link className="btn" to={"/chat?plant=" + id}>
      <svg className="btn-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor"
        strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
        <path d="M21 11.5a8.4 8.4 0 0 1-8.5 8.5 8.9 8.9 0 0 1-3.8-.9L3 21l1.9-5.7a8.9 8.9 0 0 1-.9-3.8A8.4 8.4 0 0 1 12.5 3 8.4 8.4 0 0 1 21 11.5Z" />
      </svg>
      Abrir conversación
    </Link>} />;
}
