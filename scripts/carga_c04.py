#!/usr/bin/env python3
"""
Teste de desempenho do cenário C04 (Etapa 4, Passo 5 — cenário de qualidade medido).

C04: "30 calouros consultam repúblicas com vagas ao mesmo tempo, no início do semestre.
      Medida: até 2 s por consulta."

O script dispara N consultas SIMULTÂNEAS a GET /api/republicas?somenteComVagas=true
(todas as threads esperam numa barreira e partem juntas), repete isso por R rodadas
e mede o tempo de resposta de cada consulta. Só usa a biblioteca padrão do Python.

Uso (com o sistema rodando: docker compose up --build):
    py scripts/carga_c04.py                       # 30 simultâneos, 10 rodadas, limite 2 s
    py scripts/carga_c04.py --usuarios 30 --rodadas 20 --limite 2.0
    py scripts/carga_c04.py --url http://localhost:8080   # direto na API (sem o nginx)

Saída: resumo na tela e em docs/metricas/carga-c04.md (para o relatório / Template 20).
Critério usado: o cenário passa se TODAS as consultas responderem com sucesso (HTTP 200)
em até --limite segundos. O resumo também mostra média, mediana, p95 e máximo.
"""
import argparse
import datetime
import os
import platform
import statistics
import threading
import time
import urllib.error
import urllib.request

CAMINHO = "/api/republicas?somenteComVagas=true"


def uma_consulta(url, barreira, resultados, indice, timeout):
    barreira.wait()  # todos partem ao mesmo tempo
    inicio = time.perf_counter()
    status = None
    erro = None
    try:
        with urllib.request.urlopen(url, timeout=timeout) as resp:
            resp.read()
            status = resp.status
    except urllib.error.HTTPError as e:
        status = e.code
        erro = f"HTTP {e.code}"
    except Exception as e:  # timeout, conexão recusada...
        erro = type(e).__name__ + ": " + str(e)
    resultados[indice] = (time.perf_counter() - inicio, status, erro)


def rodada(url, usuarios, timeout):
    barreira = threading.Barrier(usuarios)
    resultados = [None] * usuarios
    threads = [threading.Thread(target=uma_consulta, args=(url, barreira, resultados, i, timeout))
               for i in range(usuarios)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    return resultados


def percentil(valores, p):
    ordenados = sorted(valores)
    k = max(0, min(len(ordenados) - 1, round(p / 100 * len(ordenados) + 0.5) - 1))
    return ordenados[k]


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--url", default="http://localhost:3000", help="endereço do sistema (padrão: front-end/nginx)")
    ap.add_argument("--usuarios", type=int, default=30, help="consultas simultâneas por rodada (C04: 30)")
    ap.add_argument("--rodadas", type=int, default=10, help="quantas vezes repetir a rajada")
    ap.add_argument("--limite", type=float, default=2.0, help="tempo máximo por consulta, em segundos (C04: 2)")
    ap.add_argument("--aquecimento", type=int, default=3, help="consultas antes de medir (JVM fria)")
    args = ap.parse_args()

    url = args.url.rstrip("/") + CAMINHO
    timeout = max(10.0, args.limite * 5)

    print(f"Alvo: {url}")
    try:
        for _ in range(args.aquecimento):
            urllib.request.urlopen(url, timeout=timeout).read()
    except Exception as e:
        raise SystemExit(f"O sistema não respondeu ({e}). Ele está rodando? (docker compose up --build)")

    todos = []
    for r in range(1, args.rodadas + 1):
        res = rodada(url, args.usuarios, timeout)
        todos.extend(res)
        tempos = [t for t, _, _ in res]
        print(f"Rodada {r:2d}: {args.usuarios} simultâneos | máx {max(tempos):.3f} s | média {statistics.mean(tempos):.3f} s")

    tempos = [t for t, _, _ in todos]
    falhas = [(t, s, e) for t, s, e in todos if s != 200]
    acima = [t for t, s, _ in todos if s == 200 and t > args.limite]
    passou = not falhas and not acima

    linhas = [
        "# Cenário C04 — medição de desempenho",
        "",
        f"- Data: {datetime.datetime.now():%d/%m/%Y %H:%M}",
        f"- Máquina: {platform.system()} {platform.release()} ({platform.machine()}), {os.cpu_count()} núcleos",
        f"- Alvo: `GET {CAMINHO}` em {args.url}",
        f"- Carga: {args.usuarios} consultas simultâneas × {args.rodadas} rodadas = {len(todos)} consultas",
        f"- Critério: todas as consultas com HTTP 200 em até {args.limite:.1f} s (medida do C04)",
        "",
        "| Métrica | Valor |",
        "| --- | --- |",
        f"| Consultas | {len(todos)} |",
        f"| Falhas (erro ou HTTP ≠ 200) | {len(falhas)} |",
        f"| Acima de {args.limite:.1f} s | {len(acima)} |",
        f"| Média | {statistics.mean(tempos):.3f} s |",
        f"| Mediana | {statistics.median(tempos):.3f} s |",
        f"| p95 | {percentil(tempos, 95):.3f} s |",
        f"| Máximo | {max(tempos):.3f} s |",
        "",
        f"**Resultado: {'PASSOU' if passou else 'NÃO PASSOU'}**",
    ]
    if falhas:
        linhas += ["", "Exemplos de falha:"] + [f"- {e or s}" for _, s, e in falhas[:5]]
    texto = "\n".join(linhas) + "\n"
    print()
    print(texto)

    pasta = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs", "metricas")
    os.makedirs(pasta, exist_ok=True)
    destino = os.path.normpath(os.path.join(pasta, "carga-c04.md"))
    with open(destino, "w", encoding="utf-8") as f:
        f.write(texto)
    print(f"Salvo em {destino}")


if __name__ == "__main__":
    main()
