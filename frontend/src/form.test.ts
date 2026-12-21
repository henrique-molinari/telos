import { describe, expect, it } from "vitest";
import { maskMoney, money, parseAmount, parseRate, pasteMoney } from "./format";
import { search, type City } from "./Municipio";
import { EXAMPLE, buildRequest, validate } from "./form";

describe("números", () => {
  it("entende o formato brasileiro e o com ponto", () => {
    expect(parseAmount("1.000")).toBe("1000");
    expect(parseAmount("1.000,50")).toBe("1000.50");
    expect(parseAmount("1000.50")).toBe("1000.50");
    expect(parseAmount("0.125")).toBe("0.125");
    expect(parseAmount("1,2,3")).toBeNull();
    expect(parseAmount("-1")).toBeNull();
    expect(parseRate("0,100")).toBe("0.100");
    expect(parseRate("101")).toBeNull();
  });
  it("mascara o valor pelos centavos e respeita o colado", () => {
    expect(maskMoney("1")).toBe("0,01");
    expect(maskMoney("100000")).toBe("1.000,00");
    expect(maskMoney("0,0")).toBe("");
    expect(pasteMoney("1000")).toBe("1.000,00");
    expect(pasteMoney("R$ 1.234,5")).toBe("1.234,50");
    expect(pasteMoney("abc")).toBeNull();
  });
  it("formata sem passar por float", () => {
    expect(money("123456789012345.6789")).toBe("123.456.789.012.345,6789");
  });
});

describe("município", () => {
  const cities: City[] = [[1, "Alto Alegre"], [2, "Porto Alegre"], [3, "Alegrete"], [4, "Pelotas"]];
  it("só busca com 2 letras, sem acento, e põe o começo na frente", () => {
    expect(search(cities, "a")).toEqual([]);
    expect(search(cities, "ALÉ").map((c) => c[1])).toEqual(["Alegrete", "Alto Alegre", "Porto Alegre"]);
  });
});

describe("requisição", () => {
  const rates = { ...EXAMPLE, cbs: "1", ibsState: "1", ibsMunicipal: "1" };
  it("não envia alíquotas em ano do motor", () => {
    expect(buildRequest(rates, "ENGINE")).not.toHaveProperty("nominalRates");
    expect(buildRequest(EXAMPLE, "ENGINE")).toMatchObject({ amount: "1000.00", municipalityCode: 4314902, ncm: "10063021" });
  });
  it("exige as três quando não há tabela", () => {
    expect(validate(EXAMPLE, "NONE")).toHaveProperty("cbs");
    expect(buildRequest(rates, "NONE").nominalRates).toEqual({ cbs: "1", ibsState: "1", ibsMunicipal: "1" });
  });
  it("ignora alíquota de IS quando o item não tem IS", () => {
    const hidden = { ...rates, isAdValorem: "5", isAdRem: "x" };
    expect(validate(hidden, "NONE")).toEqual({});
    expect(buildRequest(hidden, "NONE").nominalRates).not.toHaveProperty("is");
  });
  it("usa a tabela quando não há substituição", () => {
    expect(validate(EXAMPLE, "TABLE")).toEqual({});
    expect(buildRequest(rates, "TABLE")).not.toHaveProperty("nominalRates");
  });
});
