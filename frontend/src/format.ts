// Valores circulam como string decimal. Nada aqui calcula dinheiro.

const DECIMAL = /^\d{1,15}(\.\d{1,4})?$/;

/** "1.000,50", "1000,5", "1000.50" e "1.000" viram decimal com ponto. null = não entendido. */
export function parseAmount(text: string): string | null {
  let s = text.trim().replace(/^R\$\s*/, "").replace(/\s/g, "");
  if (s.includes(",")) s = s.replace(/\./g, "").replace(",", ".");
  else if (/^[1-9]\d{0,2}(\.\d{3})+$/.test(s)) s = s.replace(/\./g, "");
  return DECIMAL.test(s) ? s : null;
}

/** Percentual de 0 a 100: aqui o ponto é sempre decimal. */
export function parseRate(text: string): string | null {
  const s = text.trim().replace(/%$/, "").trim().replace(/,/g, ".");
  return DECIMAL.test(s) && Number(s) <= 100 ? s : null;
}

export function money(s: string | null | undefined): string {
  if (s === null || s === undefined || s === "") return "—";
  const m = /^(-?)(\d+)(?:\.(\d+))?$/.exec(s);
  if (!m) return s;
  return m[1] + m[2].replace(/\B(?=(\d{3})+(?!\d))/g, ".") + (m[3] ? "," + m[3] : "");
}

/** Máscara de reais: os dígitos entram pelos centavos ("100000" vira "1.000,00"). */
export function maskMoney(text: string): string {
  const d = text.replace(/\D/g, "").replace(/^0+/, "").slice(0, 17);
  if (!d) return "";
  const s = d.padStart(3, "0");
  return money(s.slice(0, -2) + "." + s.slice(-2));
}

/** Valor colado mantém o que significa ("1000" é mil, não dez). */
export function pasteMoney(text: string): string | null {
  const v = parseAmount(text);
  if (v === null) return null;
  const [int, dec = ""] = v.split(".");
  return money(int + "." + dec.padEnd(2, "0"));
}

export const pct = (s: string | null | undefined) => (s === null || s === undefined ? "—" : money(s) + "%");

export function dateBr(iso: string | null | undefined): string {
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso ?? "");
  return m ? `${m[3]}/${m[2]}/${m[1]}` : "A VERIFICAR";
}
