// Fatos de docs/CONTEXTO_PROJETO.md (fonte primária: Senado Federal). Percentuais do IBS por ano estão
// "A VERIFICAR" lá e por isso não aparecem aqui.

const TRIBUTOS = [
  ["CBS", "Federal. Substitui PIS e Cofins."],
  ["IBS", "De estados e municípios. Substitui ICMS e ISS."],
  ["Imposto Seletivo", "Federal. Sobre o que prejudica a saúde ou o meio ambiente."],
];

export function SemResultado() {
  return (
    <div className="vazio">
      <h2>O que você vai ver aqui</h2>
      <dl className="barras">
        {TRIBUTOS.map(([nome, texto]) => (
          <div key={nome} className="barra">
            <dt>{nome}</dt>
            <dd>R$ —</dd>
            <span className="trilho" aria-hidden="true" />
            <dd className="nota">{texto}</dd>
          </div>
        ))}
      </dl>
      <p className="nota">Junto vêm a base, as alíquotas com a fonte e a explicação do cálculo.</p>
    </div>
  );
}

const ANOS: [from: number, to: number, label: string, text: string][] = [
  [2026, 2026, "2026", "Teste: CBS de 0,9% e IBS de 0,1% aparecem na nota, sem recolhimento efetivo."],
  [2027, 2028, "2027 e 2028", "A CBS passa a ser cobrada e PIS e Cofins acabam. Entra o Imposto Seletivo e o IPI vai a zero, exceto na Zona Franca de Manaus."],
  [2029, 2032, "2029 a 2032", "O IBS entra aos poucos no lugar do ICMS e do ISS."],
  [2033, 9999, "2033", "Fim da transição: ICMS e ISS são extintos."],
];

export function Transicao({ year }: { year: string }) {
  const y = Number(year);
  return (
    <section className="transicao" aria-labelledby="transicao-titulo">
      <h2 id="transicao-titulo">A transição, de 2026 a 2033</h2>
      <ol>
        {ANOS.map(([from, to, label, text]) => (
          <li key={label} aria-current={y >= from && y <= to ? "step" : undefined}>
            <strong>{label}</strong>
            <p>{text}</p>
          </li>
        ))}
      </ol>
      <p className="nota">Fonte: Senado Federal. A data escolhida no formulário fica destacada.</p>
    </section>
  );
}
