import { useEffect, useRef, useState, type ChangeEvent, type ClipboardEvent, type FormEvent } from "react";
import { api, setToken, type Cst, type Problem, type Result } from "./api";
import Field from "./Field";
import { API_FIELD, EMPTY, EXAMPLE, asksRates, buildRequest, validate, type Errors, type Field as Name, type Form, type RateOrigin } from "./form";
import { maskMoney, money, parseAmount, pasteMoney, pct } from "./format";
import { SemResultado, Transicao } from "./Contexto";
import Municipio, { fold, type City } from "./Municipio";
import Resultado from "./Resultado";

const UFS = "AC AL AM AP BA CE DF ES GO MA MG MS MT PA PB PE PI PR RJ RN RO RR RS SC SE SP TO".split(" ");
type Rate = { tax: string; valuePercent: string; source: string };

export default function App() {
  const [f, setF] = useState<Form>(EMPTY);
  const [errors, setErrors] = useState<Errors>({});
  const [access, setAccess] = useState<"checking" | "open" | "locked" | "offline">("checking");
  const [keyDraft, setKeyDraft] = useState("");
  const [keyError, setKeyError] = useState("");
  const [session, setSession] = useState(0); // muda quando a chave é aceita: recarrega as listas
  const [cities, setCities] = useState<City[] | null>([]);
  const [cityText, setCityText] = useState("");
  const [csts, setCsts] = useState<Cst[]>([]);
  const [origin, setOrigin] = useState<RateOrigin>(null);
  const [table, setTable] = useState<Rate[]>([]);
  const [ratesFailed, setRatesFailed] = useState(false);
  const [retry, setRetry] = useState(0);
  const [result, setResult] = useState<Result | null>(null);
  const [stale, setStale] = useState(false);
  const [problem, setProblem] = useState<Problem | null>(null);
  const [busy, setBusy] = useState(false);
  const [wait, setWait] = useState(0);
  const form = useRef<HTMLFormElement>(null);
  const year = f.date.slice(0, 4);

  async function checkAccess() {
    try {
      await api("/assumptions");
      setAccess("open");
      setKeyError("");
      setSession((n) => n + 1);
    } catch (e) {
      const p = e as Problem;
      setAccess(p.status === 401 ? "locked" : "offline");
      if (p.status !== 401) setProblem(p);
    }
  }
  useEffect(() => { void checkAccess(); }, []);

  async function unlock(event: FormEvent) {
    event.preventDefault();
    setToken(keyDraft);
    setKeyError("");
    try {
      await api("/assumptions");
      setAccess("open");
      setSession((n) => n + 1);
    } catch (e) {
      const p = e as Problem;
      setKeyError(p.status === 401 ? "Chave não aceita. Confira e tente de novo." : p.detail ?? "Não foi possível validar a chave.");
    }
  }

  useEffect(() => {
    if (!f.uf) { setCities([]); return; }
    const stop = new AbortController();
    setCities(null);
    fetch(`/municipios/${f.uf}.json`, { signal: stop.signal })
      .then((r) => (r.ok ? r.json() : Promise.reject()))
      .then(setCities)
      .catch(() => { if (!stop.signal.aborted) setCities([]); });
    return () => stop.abort();
  }, [f.uf]);

  // Mantém o nome na tela quando o código vem de fora (exemplo).
  useEffect(() => {
    const found = cities?.find(([id]) => String(id) === f.city);
    if (found) setCityText(found[1]);
  }, [cities, f.city]);

  useEffect(() => {
    if (access !== "open" || year < "2000") { setOrigin(null); setCsts([]); return; }
    const stop = new AbortController();
    setOrigin(null);
    setRatesFailed(false);
    api<{ origin: RateOrigin; assumptions: Rate[] }>(`/assumptions?year=${year}`, undefined, stop.signal)
      .then((b) => { setOrigin(b.origin); setTable(b.assumptions); })
      .catch(() => { if (!stop.signal.aborted) setRatesFailed(true); });
    api<Cst[]>(`/engine/classifications?date=${f.date}`, undefined, stop.signal)
      .then((list) => {
        setCsts(list);
        // Código que não existe na lista da nova data não pode ficar escondido no formulário.
        setF((old) => {
          const cst = list.find((c) => c.codigo === old.cst);
          if (!old.cst || !list.length) return old;
          if (!cst) return { ...old, cst: "", cClassTrib: "" };
          const classes = cst.classificacoesTributarias ?? [];
          return !classes.length || classes.some((c) => c.codigo === old.cClassTrib) ? old : { ...old, cClassTrib: "" };
        });
      })
      .catch(() => { if (!stop.signal.aborted) setCsts([]); });
    return () => stop.abort();
  }, [access, session, year, f.date, retry]);

  useEffect(() => {
    if (!wait) return;
    const t = setTimeout(() => setWait((s) => s - 1), 1000);
    return () => clearTimeout(t);
  }, [wait]);

  function change(patch: Partial<Form>) {
    setF((old) => ({ ...old, ...patch }));
    setErrors((old) => {
      const next = { ...old };
      for (const k of Object.keys(patch)) delete next[k as Name];
      return next;
    });
    setStale(true);
  }

  const bind = (name: Name) => ({
    name,
    value: f[name] as string,
    onChange: (e: ChangeEvent<HTMLInputElement | HTMLSelectElement>) => change({ [name]: e.target.value }),
    onBlur: () => { if (f[name]) setErrors((old) => ({ ...old, [name]: validate(f, origin)[name] })); },
  });
  // Mostra como o número foi lido, no formato brasileiro.
  const number = (name: Name) => ({
    ...bind(name),
    inputMode: "decimal" as const,
    autoComplete: "off",
    onBlur: () => {
      const raw = f[name] as string;
      if (!raw) return;
      const parsed = parseAmount(raw);
      if (parsed === null) setErrors((old) => ({ ...old, [name]: validate(f, origin)[name] }));
      else setF((old) => ({ ...old, [name]: money(parsed) }));
    },
  });
  const reais = (name: Name) => ({
    ...bind(name),
    inputMode: "numeric" as const,
    autoComplete: "off",
    placeholder: "0,00",
    onChange: (e: ChangeEvent<HTMLInputElement>) => change({ [name]: maskMoney(e.target.value) }),
    onPaste: (e: ClipboardEvent<HTMLInputElement>) => {
      e.preventDefault();
      const value = pasteMoney(e.clipboardData.getData("text"));
      if (value !== null) change({ [name]: value });
    },
  });
  const code = (name: Name, length: number) => ({ ...bind(name), inputMode: "numeric" as const, maxLength: length, autoComplete: "off" });

  function typeCity(text: string) {
    setCityText(text);
    const found = cities?.find(([, n]) => fold(n) === fold(text));
    change({ city: found ? String(found[0]) : "" });
  }

  function focusFirst(found: Errors) {
    requestAnimationFrame(() => {
      const el = form.current?.querySelector<HTMLElement>("[aria-invalid]");
      el?.closest("details")?.setAttribute("open", "");
      (el ?? form.current?.querySelector<HTMLElement>(`[name="${Object.keys(found)[0]}"]`))?.focus();
    });
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    const found = validate(f, origin);
    setErrors(found);
    setProblem(null);
    if (Object.keys(found).length) return focusFirst(found);
    setBusy(true);
    try {
      setResult(await api<Result>("/simulations", buildRequest(f, origin)));
      setStale(false);
    } catch (e) {
      const p = e as Problem;
      if (p.status === 401) { setAccess("locked"); setKeyError("A chave deixou de ser aceita. Informe de novo."); }
      if (p.status === 429) setWait(p.retryAfter ?? 60);
      const fromApi: Errors = {};
      p.errors?.forEach((x) => {
        const name = x.field && API_FIELD[x.field];
        if (name) fromApi[name] = x.message;
      });
      if (p.code === "PREMISSA_AUSENTE") setOrigin("NONE");
      setErrors(fromApi);
      setProblem(p);
      setResult(null);
      if (Object.keys(fromApi).length) focusFirst(fromApi);
    } finally {
      setBusy(false);
    }
  }

  const classes = csts.find((c) => c.codigo === f.cst)?.classificacoesTributarias ?? [];
  const tableText = table.map((a) => `${a.tax.replace("_", " ")} ${pct(a.valuePercent)}`).join(", ");

  return (
    <>
      <header className="topo">
        <div className="faixa">
          <div className="marca">
            <img src="/img/logo-telos.png" alt="" width="28" height="36" />
            <img src="/img/nome-telos.png" alt="Telos" width="70" height="30" />
          </div>
          <h1>Estime CBS, IBS e Imposto Seletivo de uma operação</h1>
          <p>Cálculo feito pelo motor oficial da Receita Federal. É uma estimativa, não um parecer.</p>
        </div>
      </header>

      <main>

        {access === "locked" && (
          <form className="chave entra" onSubmit={unlock}>
            <Field id="chave" label="Chave de acesso" error={keyError} hint="Fica só na memória desta aba.">
              {(a) => <input {...a} type="password" autoComplete="off" spellCheck={false} required value={keyDraft} onChange={(e) => setKeyDraft(e.target.value)} />}
            </Field>
            <button type="submit">Entrar</button>
          </form>
        )}
        {access === "offline" && <button type="button" className="secundario" onClick={() => { setProblem(null); void checkAccess(); }}>Tentar conectar de novo</button>}

        <div className="colunas">
          <form ref={form} onSubmit={submit} noValidate aria-label="Dados da operação">
            <button type="button" className="secundario" onClick={() => { setF(EXAMPLE); setErrors({}); setStale(true); }}>Usar exemplo</button>

            <fieldset>
              <legend>Quando e onde</legend>
              <div className="grade">
                <Field id="date" label="Data da operação" error={errors.date}>
                  {(a) => <input {...a} {...bind("date")} type="date" />}
                </Field>
                <Field id="uf" label="Estado" error={errors.uf}>
                  {(a) => (
                    <select {...a} {...bind("uf")} onChange={(e) => { setCityText(""); change({ uf: e.target.value, city: "" }); }}>
                      <option value="">Escolha</option>
                      {UFS.map((u) => <option key={u}>{u}</option>)}
                    </select>
                  )}
                </Field>
                <Field id="city" label="Município" error={errors.city} hint={f.uf ? undefined : "Escolha o estado primeiro."}>
                  {(a) => cities && f.uf && cities.length === 0
                    ? <input {...a} {...code("city", 7)} placeholder="Código IBGE" />
                    : <Municipio a={a} cities={cities ?? []} text={cityText} disabled={!f.uf || cities === null} onText={typeCity} />}
                </Field>
              </div>
            </fieldset>

            <fieldset>
              <legend>O que é vendido</legend>
              <div className="opcoes">
                {([["ncm", "Mercadoria"], ["nbs", "Serviço"]] as const).map(([v, label]) => (
                  <label key={v}>
                    <input type="radio" name="kind" value={v} checked={f.kind === v} onChange={() => change({ kind: v, code: "" })} />
                    {label}
                  </label>
                ))}
              </div>
              <div className="grade">
                <Field id="code" label={f.kind === "ncm" ? "NCM do produto" : "NBS do serviço"} error={errors.code} hint={`${f.kind === "ncm" ? 8 : 9} dígitos, sem pontos.`}>
                  {(a) => <input {...a} {...code("code", f.kind === "ncm" ? 8 : 9)} />}
                </Field>
                <Field id="cst" label="Situação tributária (CST)" error={errors.cst}>
                  {(a) => csts.length
                    ? (
                      <select {...a} {...bind("cst")} onChange={(e) => change({ cst: e.target.value, cClassTrib: "" })}>
                        <option value="">Escolha</option>
                        {csts.map((c) => <option key={c.codigo} value={c.codigo}>{c.codigo}: {c.descricao}</option>)}
                      </select>
                    )
                    : <input {...a} {...code("cst", 3)} />}
                </Field>
                <Field id="cClassTrib" label="Classificação tributária" error={errors.cClassTrib}>
                  {(a) => classes.length
                    ? (
                      <select {...a} {...bind("cClassTrib")}>
                        <option value="">Escolha</option>
                        {classes.map((c) => <option key={c.codigo} value={c.codigo}>{c.codigo}: {c.descricao}</option>)}
                      </select>
                    )
                    : <input {...a} {...code("cClassTrib", 6)} />}
                </Field>
              </div>
            </fieldset>

            <fieldset>
              <legend>Quanto</legend>
              <div className="grade">
                <Field id="amount" label="Valor da operação (R$)" error={errors.amount}>
                  {(a) => <input {...a} {...reais("amount")} />}
                </Field>
                <Field id="quantity" label="Quantidade" error={errors.quantity}>
                  {(a) => <input {...a} {...number("quantity")} />}
                </Field>
                <Field id="unit" label="Unidade" error={errors.unit} hint="Ex.: UN, KG, LT.">
                  {(a) => <input {...a} {...bind("unit")} maxLength={10} autoComplete="off" />}
                </Field>
              </div>
              <p className="nota">Não informe dados reais de empresas.</p>
            </fieldset>

            {ratesFailed && (
              <p className="nota nota-erro" role="alert">
                ⚠ Não foi possível consultar as alíquotas de {year}.{" "}
                <button type="button" className="secundario" onClick={() => setRetry((n) => n + 1)}>Tentar de novo</button>
              </p>
            )}

            {(origin === "NONE" || origin === "TABLE") && (
              <fieldset className="entra">
                <legend>Alíquotas de {year}</legend>
                {origin === "TABLE" ? (
                  <>
                    <p className="nota">Tabela da Telos: {tableText}.</p>
                    <label className="marcar"><input type="checkbox" checked={f.override} onChange={(e) => change({ override: e.target.checked })} />Usar as minhas alíquotas</label>
                  </>
                ) : (
                  <p className="nota">Não há alíquotas cadastradas para {year}. Informe as suas; o resultado será uma simulação.</p>
                )}
                {asksRates(f, origin) && (
                  <div className="grade entra">
                    {([["cbs", "CBS (%)"], ["ibsState", "IBS estadual (%)"], ["ibsMunicipal", "IBS municipal (%)"]] as const).map(([k, label]) => (
                      <Field key={k} id={k} label={label} error={errors[k]}>{(a) => <input {...a} {...bind(k)} inputMode="decimal" autoComplete="off" />}</Field>
                    ))}
                  </div>
                )}
              </fieldset>
            )}

            <label className="marcar"><input type="checkbox" checked={f.useIs} onChange={(e) => change({ useIs: e.target.checked })} />O item tem Imposto Seletivo</label>
            {f.useIs && (
              <fieldset className="entra">
                <legend>Imposto Seletivo</legend>
                <div className="grade">
                  <Field id="isCst" label="CST do IS" error={errors.isCst}>{(a) => <input {...a} {...code("isCst", 3)} />}</Field>
                  <Field id="isClass" label="Classificação do IS" error={errors.isClass}>{(a) => <input {...a} {...code("isClass", 6)} />}</Field>
                  <Field id="isAmount" label="Base do IS (R$)" error={errors.isAmount}>{(a) => <input {...a} {...reais("isAmount")} />}</Field>
                  <Field id="isQuantity" label="Quantidade do IS" error={errors.isQuantity}>{(a) => <input {...a} {...number("isQuantity")} />}</Field>
                  <Field id="isUnit" label="Unidade do IS" error={errors.isUnit}>{(a) => <input {...a} {...bind("isUnit")} maxLength={10} />}</Field>
                  {origin !== "ENGINE" && (
                    <>
                      <Field id="isAdValorem" label="IS ad valorem (%)" error={errors.isAdValorem}>{(a) => <input {...a} {...bind("isAdValorem")} inputMode="decimal" />}</Field>
                      <Field id="isAdRem" label="IS ad rem" error={errors.isAdRem}>{(a) => <input {...a} {...bind("isAdRem")} inputMode="decimal" />}</Field>
                    </>
                  )}
                </div>
              </fieldset>
            )}

            <button type="submit" className="calcular" disabled={busy || wait > 0 || access !== "open" || (!!f.date && origin === null)} aria-busy={busy}>
              {busy ? "Calculando…" : wait > 0 ? `Aguarde ${wait} s` : "Calcular tributos"}
            </button>
          </form>

          <section className="saida" aria-label="Resultado">
            {problem && (
              <div className="erro entra" role="alert">
                <h2>⚠ {problem.title ?? "Não foi possível concluir"}</h2>
                <p>{problem.detail ?? `Erro HTTP ${problem.status}.`}</p>
                <ul>
                  {problem.errors?.filter((e) => !(e.field && API_FIELD[e.field])).map((e, i) => <li key={i}>{e.message ?? [e.code, e.title, e.detail].filter(Boolean).join(": ")}</li>)}
                  {problem.engineErrors?.map((e, i) => <li key={"m" + i}>{[e.code, e.title, e.detail].filter(Boolean).join(": ")}</li>)}
                </ul>
              </div>
            )}
            {result && <Resultado r={result} stale={stale} />}
            {!result && !problem && <SemResultado />}
          </section>
        </div>
        <Transicao year={year} />
      </main>

      <footer className="rodape">
        <div className="rodape-grade">
          <div>
            <div className="marca">
              <img src="/img/logo-telos.png" alt="" width="22" height="29" />
              <img src="/img/nome-telos.png" alt="Telos" width="56" height="24" />
            </div>
            <p>Estimativa, não é parecer contábil ou jurídico. A Telos não tem vínculo com órgãos públicos.</p>
          </div>
          <a className="guaxim" href="https://guaxim.com/" target="_blank" rel="noreferrer">
            Uma solução
            <img src="/img/guaxim.png" alt="Guaxim!" width="200" height="58" />
          </a>
        </div>
      </footer>
    </>
  );
}
