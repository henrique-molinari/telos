import { parseAmount, parseRate } from "./format";

export const EMPTY = {
  date: "", uf: "", city: "", kind: "ncm", code: "", cst: "", cClassTrib: "",
  amount: "", quantity: "", unit: "",
  override: false, cbs: "", ibsState: "", ibsMunicipal: "", isAdValorem: "", isAdRem: "",
  useIs: false, isCst: "", isClass: "", isAmount: "", isQuantity: "", isUnit: "",
};
export type Form = typeof EMPTY;
export type Field = keyof Form;
export type Errors = Partial<Record<Field, string>>;
/** De onde vêm as alíquotas do ano (GET /assumptions?year=). */
export type RateOrigin = "ENGINE" | "TABLE" | "NONE" | null;

export const EXAMPLE: Form = {
  ...EMPTY, date: "2026-06-10", uf: "RS", city: "4314902", code: "10063021", cst: "000", cClassTrib: "000001",
  amount: "1.000,00", quantity: "1", unit: "UN",
};

export const asksRates = (f: Form, origin: RateOrigin) => origin === "NONE" || (origin === "TABLE" && f.override);

export function validate(f: Form, origin: RateOrigin): Errors {
  const e: Errors = {};
  const need = (k: Field, ok: boolean, msg: string) => { if (!ok) e[k] = msg; };
  const digits = (k: Field, n: number) => {
    const v = String(f[k]).trim();
    need(k, v.length === n && /^\d+$/.test(v), `Informe ${n} dígitos.`);
  };
  const amount = (k: Field, required: boolean) => {
    const v = String(f[k]).trim();
    if (!v) { if (required) e[k] = "Preencha este campo."; return; }
    need(k, parseAmount(v) !== null, "Use um número como 1.000,00, com até 4 casas.");
  };
  need("date", /^\d{4}-\d{2}-\d{2}$/.test(f.date), "Informe a data da operação.");
  need("uf", /^[A-Z]{2}$/.test(f.uf), "Escolha o estado.");
  need("city", /^\d{1,7}$/.test(f.city), "Escolha um município da lista.");
  digits("code", f.kind === "ncm" ? 8 : 9);
  digits("cst", 3);
  digits("cClassTrib", 6);
  amount("amount", !f.useIs);
  amount("quantity", false);
  need("unit", /^[A-Za-z0-9]{0,10}$/.test(f.unit.trim()), "Até 10 letras ou números.");
  if (asksRates(f, origin)) {
    for (const k of ["cbs", "ibsState", "ibsMunicipal"] as const) need(k, parseRate(f[k]) !== null, "Informe de 0 a 100.");
  }
  if (f.useIs && origin !== "ENGINE") {
    for (const k of ["isAdValorem", "isAdRem"] as const) need(k, !f[k].trim() || parseRate(f[k]) !== null, "Informe de 0 a 100.");
  }
  if (f.useIs) {
    digits("isCst", 3);
    digits("isClass", 6);
    amount("isAmount", true);
    amount("isQuantity", true);
    need("isUnit", /^[A-Za-z0-9]{1,10}$/.test(f.isUnit.trim()), "Até 10 letras ou números.");
  }
  return e;
}

/** Monta o corpo de POST /simulations. Chamar só depois de validate() sem erros. */
export function buildRequest(f: Form, origin: RateOrigin) {
  const body: Record<string, unknown> = {
    taxEventDate: f.date, uf: f.uf, municipalityCode: Number(f.city),
    [f.kind]: f.code.trim(), cst: f.cst.trim(), cClassTrib: f.cClassTrib.trim(),
  };
  if (f.amount.trim()) body.amount = parseAmount(f.amount);
  if (f.quantity.trim()) body.quantity = parseAmount(f.quantity);
  if (f.unit.trim()) body.unit = f.unit.trim();
  if (f.useIs) {
    body.selectiveTax = {
      cst: f.isCst.trim(), cClassTrib: f.isClass.trim(), amount: parseAmount(f.isAmount),
      quantity: parseAmount(f.isQuantity), unit: f.isUnit.trim(),
    };
  }
  // Em ano resolvido pelo motor, alíquota digitada antes não vai no corpo.
  if (origin !== "ENGINE") {
    const rates: Record<string, unknown> = {};
    if (asksRates(f, origin)) {
      rates.cbs = parseRate(f.cbs);
      rates.ibsState = parseRate(f.ibsState);
      rates.ibsMunicipal = parseRate(f.ibsMunicipal);
    }
    const is: Record<string, string> = {};
    if (f.useIs && f.isAdValorem.trim()) is.adValorem = parseRate(f.isAdValorem)!;
    if (f.useIs && f.isAdRem.trim()) is.adRem = parseRate(f.isAdRem)!;
    if (Object.keys(is).length) rates.is = is;
    if (Object.keys(rates).length) body.nominalRates = rates;
  }
  return body;
}

/** Campo da API (errors[].field) para campo da tela. */
export const API_FIELD: Record<string, Field> = {
  taxEventDate: "date", uf: "uf", municipalityCode: "city", ncm: "code", nbs: "code", ncmOrNbs: "code",
  cst: "cst", cClassTrib: "cClassTrib", amount: "amount", amountPresent: "amount", quantity: "quantity", unit: "unit",
  "nominalRates.cbs": "cbs", "nominalRates.ibsState": "ibsState", "nominalRates.ibsMunicipal": "ibsMunicipal",
  "nominalRates.is.adValorem": "isAdValorem", "nominalRates.is.adRem": "isAdRem",
  "selectiveTax.cst": "isCst", "selectiveTax.cClassTrib": "isClass", "selectiveTax.amount": "isAmount",
  "selectiveTax.quantity": "isQuantity", "selectiveTax.unit": "isUnit",
};
