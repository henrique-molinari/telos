// A chave de acesso fica só em memória (nunca em localStorage, sessionStorage ou cookie).
let token = "";
export const setToken = (t: string) => { token = t.trim(); };

export type Problem = {
  status: number; title?: string; detail?: string; code?: string; retryAfter?: number;
  errors?: { field?: string; message?: string; code?: string; title?: string; detail?: string }[];
  engineErrors?: { code?: string; title?: string; detail?: string }[];
};

export async function api<T>(path: string, body?: unknown, signal?: AbortSignal): Promise<T> {
  const headers: Record<string, string> = { Accept: "application/json, application/problem+json" };
  if (token) headers.Authorization = "Bearer " + token;
  if (body !== undefined) headers["Content-Type"] = "application/json";
  let res: Response;
  try {
    res = await fetch("/api/v1" + path, {
      method: body === undefined ? "GET" : "POST", headers, signal,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch (e) {
    if (signal?.aborted) throw e;
    throw { status: 0, title: "Sem conexão com a Telos", detail: "Verifique sua internet e tente novamente." } as Problem;
  }
  const json = await res.json().catch(() => null);
  if (!res.ok || json === null) {
    throw { ...json, status: res.status, retryAfter: Number(res.headers.get("Retry-After")) || undefined } as Problem;
  }
  return json as T;
}

export type TaxLine = { base: string; rate: string; reductionPercent: string | null; effectiveRate: string; amount: string };
export type Result = {
  id: string; year: number; itemState: string; simulated: boolean; simulationReasons: string[];
  taxes: {
    cbs: TaxLine | null;
    ibs: { state: TaxLine | null; municipal: TaxLine | null; amount: string } | null;
    is: { base: string; rate: string | null; adRem: string | null; amount: string } | null;
  } | null;
  totals: { baseCbsIbs: string | null; cbs: string | null; ibs: string | null; is: string | null; total?: string | null } | null;
  errors: { code: string; title: string; detail: string }[];
  assumptions: { tax: string; valuePercent: string; source: string | null; sourceUrl: string | null; sourceDate: string | null; status: string | null; origin: string }[];
  engine: { version: string; databaseVersion: string };
  referenceDate: { date: string | null };
  calculationMemory: { cbs?: string; ibsState?: string; ibsMunicipal?: string; is?: string } | null;
  legalNotice: string;
};
export type Cst = { codigo: string; descricao: string; classificacoesTributarias?: { codigo: string; descricao: string }[] };
