"use strict";

// Página única da Telos. Todo texto vindo da API entra com textContent (nunca innerHTML).
// Valores monetários e alíquotas chegam como string decimal e são formatados só por manipulação de texto.

const $ = (id) => document.getElementById(id);

const STATE_TEXT = {
  CALCULADO: "Calculado pelo motor oficial.",
  CALCULO_SIMULADO: "Calculado pelo motor oficial, com dados simulados.",
  NAO_IMPLEMENTADO: "O motor oficial ainda não implementa o cálculo deste item. Nenhum valor foi estimado.",
};

const ORIGIN_TEXT = {
  ENGINE: "Referência do motor",
  REQUEST: "Informada por você",
  TABLE: "Tabela de premissas da Telos",
};

const TAX_TEXT = {
  CBS: "CBS",
  IBS_STATE: "IBS estadual",
  IBS_MUNICIPAL: "IBS municipal",
  IS_AD_VALOREM: "IS ad valorem",
  IS_AD_REM: "IS ad rem",
};

function el(tag, text, className) {
  const node = document.createElement(tag);
  if (text !== undefined && text !== null) node.textContent = text;
  if (className) node.className = className;
  return node;
}

function clear(node) {
  while (node.firstChild) node.removeChild(node.firstChild);
}

function money(s) {
  if (s === null || s === undefined) return "—";
  const m = /^(-?)(\d+)(?:\.(\d+))?$/.exec(String(s));
  if (!m) return String(s);
  const int = m[2].replace(/\B(?=(\d{3})+(?!\d))/g, ".");
  return m[1] + int + (m[3] ? "," + m[3] : "");
}

function pct(s) {
  return s === null || s === undefined ? "—" : money(s) + "%";
}

// A chave de acesso fica só em memória (nunca em localStorage, sessionStorage ou cookie).
function authHeaders(extra) {
  const headers = Object.assign({}, extra);
  const token = $("apiToken").value.trim();
  if (token) headers.Authorization = "Bearer " + token;
  return headers;
}

function val(id) {
  return $(id).value.trim();
}

function setOrNull(obj, key, value) {
  if (value !== "") obj[key] = value;
}

function buildRequest() {
  const req = {
    taxEventDate: val("taxEventDate"),
    uf: val("uf").toUpperCase(),
    municipalityCode: val("municipalityCode") === "" ? null : Number(val("municipalityCode")),
    cst: val("cst"),
    cClassTrib: val("cClassTrib"),
  };
  req[val("kind") === "ncm" ? "ncm" : "nbs"] = val("code");
  setOrNull(req, "amount", val("amount"));
  setOrNull(req, "quantity", val("quantity"));
  setOrNull(req, "unit", val("unit"));

  const rates = {};
  setOrNull(rates, "cbs", val("rateCbs"));
  setOrNull(rates, "ibsState", val("rateIbsState"));
  setOrNull(rates, "ibsMunicipal", val("rateIbsMunicipal"));
  const is = {};
  setOrNull(is, "adValorem", val("rateIsAdValorem"));
  setOrNull(is, "adRem", val("rateIsAdRem"));
  if (Object.keys(is).length) rates.is = is;
  if (Object.keys(rates).length) req.nominalRates = rates;

  const sel = {};
  setOrNull(sel, "cst", val("isCst"));
  setOrNull(sel, "cClassTrib", val("isClassTrib"));
  setOrNull(sel, "amount", val("isAmount"));
  setOrNull(sel, "quantity", val("isQuantity"));
  setOrNull(sel, "unit", val("isUnit"));
  if (Object.keys(sel).length) req.selectiveTax = sel;
  return req;
}

function showError(problem, httpStatus) {
  const box = $("erro");
  clear(box);
  box.appendChild(el("h2", (problem && problem.title) || "Não foi possível concluir"));
  box.appendChild(el("p", (problem && problem.detail) || "Erro HTTP " + httpStatus + "."));
  if (problem && problem.code) box.appendChild(el("p", "Código: " + problem.code));
  const list = [];
  (problem && problem.errors ? problem.errors : []).forEach((e) => {
    list.push(e.field ? e.field + ": " + e.message : [e.code, e.title, e.detail].filter(Boolean).join(" — "));
  });
  (problem && problem.engineErrors ? problem.engineErrors : []).forEach((e) => {
    list.push("Motor oficial " + [e.code, e.title, e.detail].filter(Boolean).join(" — "));
  });
  if (list.length) {
    const ul = el("ul");
    list.forEach((t) => ul.appendChild(el("li", t)));
    box.appendChild(ul);
  }
  box.hidden = false;
  $("resultado").hidden = true;
  box.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

function addRow(tbody, cells) {
  const tr = el("tr");
  cells.forEach((c, i) => tr.appendChild(el("td", c, i > 0 && c !== null && /^[\d.,%R$ —-]*$/.test(c) ? "num" : "")));
  tbody.appendChild(tr);
}

function taxRow(tbody, label, line) {
  if (!line) return;
  addRow(tbody, [label, money(line.base), pct(line.rate), line.reductionPercent === null ? "—" : pct(line.reductionPercent),
    pct(line.effectiveRate), money(line.amount)]);
}

function showResult(r) {
  $("erro").hidden = true;
  $("selo").hidden = !r.simulated;
  $("estado").textContent = STATE_TEXT[r.itemState] || r.itemState;

  const motivos = $("motivos");
  clear(motivos);
  (r.simulationReasons || []).forEach((m) => motivos.appendChild(el("li", m)));

  const tb = $("tabelaTributos").tBodies[0];
  clear(tb);
  if (r.taxes) {
    taxRow(tb, "CBS", r.taxes.cbs);
    if (r.taxes.ibs) {
      taxRow(tb, "IBS estadual", r.taxes.ibs.state);
      taxRow(tb, "IBS municipal", r.taxes.ibs.municipal);
      addRow(tb, ["IBS total", "", "", "", "", money(r.taxes.ibs.amount)]);
    }
    if (r.taxes.is) {
      addRow(tb, ["Imposto Seletivo", money(r.taxes.is.base), pct(r.taxes.is.rate), "—", "—", money(r.taxes.is.amount)]);
    }
  }
  if (!tb.rows.length) addRow(tb, ["Sem valores calculados para este item.", "", "", "", "", ""]);

  const tt = $("tabelaTotais").tBodies[0];
  clear(tt);
  if (r.totals) {
    addRow(tt, ["Base de CBS e IBS (R$)", money(r.totals.baseCbsIbs)]);
    addRow(tt, ["CBS (R$)", money(r.totals.cbs)]);
    addRow(tt, ["IBS (R$)", money(r.totals.ibs)]);
    addRow(tt, ["IS (R$)", money(r.totals.is)]);
  }

  const tp = $("tabelaPremissas").tBodies[0];
  clear(tp);
  (r.assumptions || []).forEach((a) => {
    const src = [a.source, a.sourceDate].filter(Boolean).join(" — ");
    addRow(tp, [TAX_TEXT[a.tax] || a.tax, pct(a.valuePercent), ORIGIN_TEXT[a.origin] || a.origin, a.status, src]);
  });

  const mem = r.calculationMemory;
  const parts = [];
  if (mem) {
    if (mem.cbs) parts.push("CBS: " + mem.cbs);
    if (mem.ibsState) parts.push("IBS estadual: " + mem.ibsState);
    if (mem.ibsMunicipal) parts.push("IBS municipal: " + mem.ibsMunicipal);
    if (mem.is) parts.push("Imposto Seletivo: " + mem.is);
  }
  $("memoria").textContent = parts.length ? parts.join("\n\n") : "Sem memória de cálculo para este item.";
  $("memoriaBox").open = false;

  const ref = r.referenceDate && r.referenceDate.date ? r.referenceDate.date : "A VERIFICAR";
  $("meta").textContent = "Motor oficial da Receita Federal, versão " + r.engine.version + " (base " + r.engine.databaseVersion +
    "). Data de referência da base: " + ref + ". Simulação " + r.id + ".";
  $("avisoResultado").textContent = r.legalNotice;
  $("resultado").hidden = false;
  $("resultado").scrollIntoView({ behavior: "smooth", block: "start" });
}

async function submit(event) {
  event.preventDefault();
  const form = $("form");
  if (!form.checkValidity()) {
    form.reportValidity();
    return;
  }
  const button = $("submit");
  button.disabled = true;
  button.textContent = "Calculando…";
  try {
    const response = await fetch("/api/v1/simulations", {
      method: "POST",
      headers: authHeaders({ "Content-Type": "application/json", Accept: "application/json, application/problem+json" }),
      body: JSON.stringify(buildRequest()),
    });
    let body = null;
    try {
      body = await response.json();
    } catch (e) {
      body = null;
    }
    if (response.ok && body) showResult(body);
    else showError(body, response.status);
  } catch (e) {
    showError({ title: "Sem conexão com a Telos", detail: "Não foi possível falar com o servidor. Tente novamente." }, 0);
  } finally {
    button.disabled = false;
    button.textContent = "Simular";
  }
}

function updateKind() {
  const ncm = val("kind") === "ncm";
  $("kindLabel").textContent = ncm ? "NCM" : "NBS";
  $("code").pattern = ncm ? "[0-9]{8}" : "[0-9]{9}";
}

async function loadNotice() {
  try {
    const r = await fetch("/api/v1/legal-notice");
    if (r.ok) {
      const body = await r.json();
      if (body && body.text) $("avisoTexto").textContent = body.text;
    }
  } catch (e) {
    // mantém o texto padrão do rodapé
  }
}

async function loadClassifications() {
  try {
    const date = val("taxEventDate");
    if (!date) return;
    const r = await fetch("/api/v1/engine/classifications?date=" + encodeURIComponent(date), { headers: authHeaders({}) });
    if (!r.ok) return;
    const list = await r.json();
    const cst = $("cstList");
    const cls = $("classList");
    clear(cst);
    clear(cls);
    list.forEach((c) => {
      const o = el("option", c.descricao);
      o.value = c.codigo;
      cst.appendChild(o);
      (c.classificacoesTributarias || []).forEach((k) => {
        const ko = el("option", k.descricao);
        ko.value = k.codigo;
        cls.appendChild(ko);
      });
    });
  } catch (e) {
    // sem lista: os campos continuam como texto livre
  }
}

$("form").addEventListener("submit", submit);
$("kind").addEventListener("change", updateKind);
$("taxEventDate").addEventListener("change", loadClassifications);
$("apiToken").addEventListener("change", loadClassifications);
updateKind();
loadNotice();
loadClassifications();
