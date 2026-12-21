import { useState, type KeyboardEvent } from "react";

export type City = [number, string];
export const fold = (s: string) => s.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase().trim();

const MAX = 8;

/** Nomes que começam com o texto vêm antes dos que só o contêm. */
export function search(cities: City[], text: string): City[] {
  const q = fold(text);
  if (q.length < 2) return [];
  const rank = (name: string) => (fold(name).startsWith(q) ? 0 : 1);
  return cities.filter(([, name]) => fold(name).includes(q)).sort((a, b) => rank(a[1]) - rank(b[1])).slice(0, MAX);
}

type Props = {
  a: { id: string; "aria-invalid"?: true; "aria-describedby"?: string };
  cities: City[];
  text: string;
  disabled: boolean;
  onText: (text: string) => void;
};

export default function Municipio({ a, cities, text, disabled, onText }: Props) {
  const [open, setOpen] = useState(false);
  const [active, setActive] = useState(0);
  const exact = cities.some(([, name]) => fold(name) === fold(text));
  const found = open && !exact ? search(cities, text) : [];
  const expanded = found.length > 0;

  function choose(name: string) {
    onText(name);
    setOpen(false);
  }

  function key(e: KeyboardEvent) {
    if (!expanded) return;
    if (e.key === "ArrowDown" || e.key === "ArrowUp") {
      e.preventDefault();
      setActive((i) => (i + (e.key === "ArrowDown" ? 1 : found.length - 1)) % found.length);
    } else if (e.key === "Enter") {
      e.preventDefault();
      choose(found[active][1]);
    } else if (e.key === "Escape") {
      setOpen(false);
    }
  }

  return (
    <div className="busca">
      <input
        {...a}
        name="city"
        role="combobox"
        aria-expanded={expanded}
        aria-controls="cidades"
        aria-autocomplete="list"
        aria-activedescendant={expanded ? "cidade-" + found[active]?.[0] : undefined}
        autoComplete="off"
        placeholder={disabled ? "" : "Digite o nome"}
        disabled={disabled}
        value={text}
        onChange={(e) => { onText(e.target.value); setOpen(true); setActive(0); }}
        onKeyDown={key}
        onBlur={() => setOpen(false)}
      />
      <ul id="cidades" role="listbox" hidden={!expanded}>
        {found.map(([id, name], i) => (
          // mousedown antes do blur do campo, senão a lista fecha sem escolher
          <li key={id} id={"cidade-" + id} role="option" aria-selected={i === active} onMouseDown={(e) => { e.preventDefault(); choose(name); }}>
            {name}
          </li>
        ))}
      </ul>
      {open && !exact && fold(text).length >= 2 && !expanded && <p className="nota" role="status">Nenhum município com esse nome neste estado.</p>}
    </div>
  );
}
