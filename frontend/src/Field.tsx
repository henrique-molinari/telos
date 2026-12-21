import type { ReactNode } from "react";

type Props = {
  id: string; label: string; error?: string; hint?: string;
  children: (a: { id: string; "aria-invalid"?: true; "aria-describedby"?: string }) => ReactNode;
};

export default function Field({ id, label, error, hint, children }: Props) {
  const note = error || hint ? id + "-nota" : undefined;
  return (
    <div className="campo">
      <label htmlFor={id}>{label}</label>
      {children({ id, "aria-invalid": error ? true : undefined, "aria-describedby": note })}
      {note && <p id={note} className={error ? "nota nota-erro" : "nota"}>{error ? "⚠ " + error : hint}</p>}
    </div>
  );
}
