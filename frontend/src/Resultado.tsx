import { useEffect, useRef } from "react";
import type { Result, TaxLine } from "./api";
import { dateBr, money, pct } from "./format";

const STATE: Record<string, string> = {
  NAO_IMPLEMENTADO: "O motor oficial ainda não calcula este item. Nenhum valor foi estimado.",
};
const TAX: Record<string, string> = {
  CBS: "CBS", IBS_STATE: "IBS estadual", IBS_MUNICIPAL: "IBS municipal", IS_AD_VALOREM: "IS ad valorem", IS_AD_REM: "IS ad rem",
};
// "referencia_do_motor" repete a origem; fica de fora.
const STATUS: Record<string, string> = { definitiva: "Definitiva", premissa: "Premissa", referencia_do_motor: "" };
const ORIGIN: Record<string, string> = {
  ENGINE: "Referência do motor", REQUEST: "Informada por você", TABLE: "Tabela de premissas da Telos",
};

export default function Resultado({ r, stale }: { r: Result; stale: boolean }) {
  const title = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    title.current?.focus({ preventScroll: true });
    title.current?.closest(".resultado")?.scrollIntoView({ block: "nearest" });
  }, [r]);

  const parts = [
    { key: "cbs", name: "CBS", value: r.totals?.cbs },
    { key: "ibs", name: "IBS", value: r.totals?.ibs },
    { key: "is", name: "Imposto Seletivo", value: r.totals?.is },
  ].filter((p) => p.value != null);
  // Número só para a proporção das barras; o valor exibido é sempre a string da API.
  const max = Math.max(0, ...parts.map((p) => Number(p.value)));

  const lines: [string, TaxLine | null | undefined][] = [
    ["CBS", r.taxes?.cbs], ["IBS estadual", r.taxes?.ibs?.state], ["IBS municipal", r.taxes?.ibs?.municipal],
  ];
  const memory = r.calculationMemory;

  return (
    <div className="resultado entra" key={r.id}>
      <div className="linha">
        <h2 ref={title} tabIndex={-1}>Tributos estimados nesta operação</h2>
        {r.simulated && <span className="selo">SIMULAÇÃO</span>}
      </div>
      {stale && <p className="aviso-velho" role="status">Você mudou o formulário. Calcule de novo para atualizar.</p>}
      {STATE[r.itemState] && <p>{STATE[r.itemState]}</p>}
      {r.errors.map((e) => <p key={e.code} className="nota">{e.detail || e.title}</p>)}

      {r.totals?.total != null && <p className="total"><span>Total</span> R$ {money(r.totals.total)}</p>}
      {parts.length > 0 && (
        <dl className="barras">
          {parts.map((p) => (
            <div key={p.key} className={"barra " + p.key}>
              <dt>{p.name}</dt>
              <dd>R$ {money(p.value)}</dd>
              <span className="trilho" aria-hidden="true">
                <span style={{ inlineSize: max ? (Number(p.value) / max) * 100 + "%" : 0 }} />
              </span>
            </div>
          ))}
        </dl>
      )}
      {r.totals?.baseCbsIbs != null && <p className="nota">Base de CBS e IBS: R$ {money(r.totals.baseCbsIbs)}</p>}

      {r.simulationReasons.length > 0 && <ul className="motivos">{r.simulationReasons.map((m) => <li key={m}>{m}</li>)}</ul>}

      {r.taxes && (
        <details>
          <summary>Base e alíquota de cada tributo</summary>
          <div className="rolagem" tabIndex={0} role="region" aria-label="Detalhe por tributo">
            <table>
              <thead><tr><th scope="col">Tributo</th><th scope="col">Base (R$)</th><th scope="col">Alíquota</th><th scope="col">Redução</th><th scope="col">Efetiva</th><th scope="col">Valor (R$)</th></tr></thead>
              <tbody>
                {lines.map(([name, l]) => l && (
                  <tr key={name}><th scope="row">{name}</th><td>{money(l.base)}</td><td>{pct(l.rate)}</td><td>{pct(l.reductionPercent)}</td><td>{pct(l.effectiveRate)}</td><td>{money(l.amount)}</td></tr>
                ))}
                {r.taxes.is && (
                  <tr><th scope="row">Imposto Seletivo</th><td>{money(r.taxes.is.base)}</td><td>{pct(r.taxes.is.rate)}</td><td>—</td><td>—</td><td>{money(r.taxes.is.amount)}</td></tr>
                )}
              </tbody>
            </table>
          </div>
        </details>
      )}
      {r.assumptions.length > 0 && (
        <details>
          <summary>Alíquotas usadas e fontes</summary>
          <ul className="fontes">
            {r.assumptions.map((a) => (
              <li key={a.tax}>
                <strong>{TAX[a.tax] ?? a.tax}: {pct(a.valuePercent)}</strong>
                <span>{[ORIGIN[a.origin] ?? a.origin, a.status && (STATUS[a.status.toLowerCase()] ?? a.status), a.source, a.sourceDate && dateBr(a.sourceDate)].filter(Boolean).join(", ")}</span>
                {a.sourceUrl?.startsWith("https://") && <a href={a.sourceUrl} target="_blank" rel="noreferrer">Abrir fonte</a>}
              </li>
            ))}
          </ul>
        </details>
      )}
      {memory && Object.values(memory).some(Boolean) && (
        <details>
          <summary>Como o motor calculou</summary>
          {([["CBS", memory.cbs], ["IBS estadual", memory.ibsState], ["IBS municipal", memory.ibsMunicipal], ["Imposto Seletivo", memory.is]] as const)
            .map(([name, text]) => text && <p key={name} className="memoria"><strong>{name}.</strong> {text}</p>)}
        </details>
      )}

      <p className="nota">Motor oficial da Receita Federal {r.engine.version} (base {r.engine.databaseVersion}), referência {dateBr(r.referenceDate.date)}.</p>
      <p className="nota">{r.legalNotice}</p>
    </div>
  );
}
