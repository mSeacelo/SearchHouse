#!/usr/bin/env python3
"""
Coleta as quatro métricas do Template 21 (Etapa 4, Passo 4) para uma versão do repositório.

Uso (na raiz do repositório):
    pip install lizard
    python3 scripts/metricas.py incremento-1          # mede a tag incremento-1
    python3 scripts/metricas.py HEAD                  # mede a versão candidata
    python3 scripts/metricas.py incremento-1 --sem-cobertura   # pula o Maven

Para cada versão, o script faz um "git worktree" temporário (não mexe na sua cópia de
trabalho) e mede só o código de produção do back-end (backend/src/main/java):

  1. Tamanho por módulo: linhas de código (sem linhas em branco e sem comentários).
  2. Complexidade ciclomática por módulo: média e máxima por método (ferramenta: lizard).
  3. Dependências entre módulos: quantos "import searchhouse.<outro>" cada módulo faz.
  4. Cobertura de comandos e de ramos: JaCoCo, chamado pela linha de comando do Maven,
     o que funciona mesmo na tag incremento-1 (quando o pom ainda não tinha o JaCoCo).

O módulo é o pacote logo abaixo de "searchhouse" (estudante, reserva, vaga, erro...),
lido da declaração "package" de cada arquivo, e não da pasta.

Saída: tabela em Markdown na tela e em docs/metricas/<versão>.md.
"""
import argparse
import collections
import csv
import os
import re
import shutil
import subprocess
import sys
import tempfile

JACOCO = "org.jacoco:jacoco-maven-plugin:0.8.12"
RAIZ_PACOTE = "searchhouse"


def sh(cmd, cwd=None, check=True):
    return subprocess.run(cmd, cwd=cwd, check=check, text=True, capture_output=True)


def modulo_do_pacote(pacote):
    partes = pacote.split(".")
    if len(partes) < 2 or partes[0] != RAIZ_PACOTE:
        return "(raiz)" if pacote == RAIZ_PACOTE else pacote
    return partes[1]


def linhas_de_codigo(texto):
    """Conta linhas que não estão em branco nem são só comentário."""
    sem_bloco = re.sub(r"/\*.*?\*/", lambda m: "\n" * m.group(0).count("\n"), texto, flags=re.S)
    n = 0
    for linha in sem_bloco.splitlines():
        s = linha.strip()
        if s and not s.startswith("//"):
            n += 1
    return n


def arquivos_java(raiz):
    for pasta, _, nomes in os.walk(raiz):
        for nome in nomes:
            if nome.endswith(".java"):
                yield os.path.join(pasta, nome)


def medir_codigo(dir_main):
    tamanho = collections.Counter()
    deps = collections.defaultdict(collections.Counter)
    arquivo_modulo = {}
    for caminho in arquivos_java(dir_main):
        with open(caminho, encoding="utf-8", errors="replace") as f:
            texto = f.read()
        m = re.search(r"^\s*package\s+([\w.]+)\s*;", texto, flags=re.M)
        mod = modulo_do_pacote(m.group(1)) if m else "(sem pacote)"
        arquivo_modulo[os.path.abspath(caminho)] = mod
        tamanho[mod] += linhas_de_codigo(texto)
        for imp in re.findall(r"^\s*import\s+(?:static\s+)?([\w.]+)\s*;", texto, flags=re.M):
            if imp.startswith(RAIZ_PACOTE + "."):
                alvo = modulo_do_pacote(".".join(imp.split(".")[:2]))
                if alvo != mod:
                    deps[mod][alvo] += 1
    return tamanho, deps, arquivo_modulo


def medir_complexidade(dir_main, arquivo_modulo):
    try:
        import lizard
    except ImportError:
        sys.exit("Instale o lizard antes: pip install lizard")
    por_modulo = collections.defaultdict(list)
    pior = {}
    for caminho in arquivos_java(dir_main):
        info = lizard.analyze_file(caminho)
        mod = arquivo_modulo.get(os.path.abspath(caminho), "(sem pacote)")
        for fn in info.function_list:
            por_modulo[mod].append(fn.cyclomatic_complexity)
            if fn.cyclomatic_complexity > pior.get(mod, (0, ""))[0]:
                pior[mod] = (fn.cyclomatic_complexity, fn.name)
    return por_modulo, pior


def medir_cobertura(dir_backend):
    cmd = ["mvn", "-B", "-q", f"{JACOCO}:prepare-agent", "verify", f"{JACOCO}:report"]
    print("Rodando:", " ".join(cmd), "(pode demorar)", file=sys.stderr)
    r = sh(cmd, cwd=dir_backend, check=False)
    arq = os.path.join(dir_backend, "target", "site", "jacoco", "jacoco.csv")
    if r.returncode != 0 or not os.path.exists(arq):
        print(r.stdout[-3000:], r.stderr[-3000:], file=sys.stderr)
        return None, "Maven falhou ou o relatório não foi gerado (veja a saída acima)"
    cob = collections.defaultdict(lambda: [0, 0, 0, 0])  # instr. perdidas, cobertas, ramos perdidos, cobertos
    with open(arq, newline="") as f:
        for linha in csv.DictReader(f):
            mod = modulo_do_pacote(linha["PACKAGE"])
            v = cob[mod]
            v[0] += int(linha["INSTRUCTION_MISSED"]); v[1] += int(linha["INSTRUCTION_COVERED"])
            v[2] += int(linha["BRANCH_MISSED"]); v[3] += int(linha["BRANCH_COVERED"])
    relatorio = os.path.join(dir_backend, "target", "site", "jacoco")
    return cob, relatorio


def pct(cobertos, perdidos):
    total = cobertos + perdidos
    return "—" if total == 0 else f"{100 * cobertos / total:.1f}% ({cobertos}/{total})"


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("versao", help="tag, branch ou commit (ex.: incremento-1, v1.0, HEAD)")
    ap.add_argument("--sem-cobertura", action="store_true", help="não roda o Maven")
    args = ap.parse_args()

    raiz_repo = sh(["git", "rev-parse", "--show-toplevel"]).stdout.strip()
    commit = sh(["git", "rev-parse", "--short", args.versao], cwd=raiz_repo).stdout.strip()
    tmp = tempfile.mkdtemp(prefix="metricas-")
    wt = os.path.join(tmp, "wt")
    sh(["git", "worktree", "add", "--detach", wt, args.versao], cwd=raiz_repo)
    try:
        dir_backend = os.path.join(wt, "backend")
        dir_main = os.path.join(dir_backend, "src", "main", "java")
        tamanho, deps, arquivo_modulo = medir_codigo(dir_main)
        cc, pior = medir_complexidade(dir_main, arquivo_modulo)
        cob, rel = (None, "não medida (--sem-cobertura)") if args.sem_cobertura else medir_cobertura(dir_backend)
        modulos = sorted(set(tamanho) | set(cc))

        out = [f"# Métricas de qualidade — {args.versao} ({commit})", ""]
        out += ["Código de produção do back-end (backend/src/main/java). Gerado por scripts/metricas.py.", ""]
        out += ["## 1–2. Tamanho e complexidade ciclomática por módulo", ""]
        out += ["| Módulo | Linhas de código | Métodos | CC média | CC máxima (método) |",
                "| --- | ---: | ---: | ---: | --- |"]
        for m in modulos:
            v = cc.get(m, [])
            media = f"{sum(v) / len(v):.2f}" if v else "—"
            pm = pior.get(m)
            maxima = f"{pm[0]} ({pm[1]})" if pm else "—"
            out.append(f"| {m} | {tamanho[m]} | {len(v)} | {media} | {maxima} |")
        todos = [x for v in cc.values() for x in v]
        if todos:
            out.append(f"| **Total** | **{sum(tamanho.values())}** | **{len(todos)}** | "
                       f"**{sum(todos) / len(todos):.2f}** | **{max(todos)}** |")
        out += ["", "## 3. Dependências entre módulos (imports de outro módulo do sistema)", ""]
        out += ["| Módulo de origem | Depende de (nº de imports) |", "| --- | --- |"]
        for m in modulos:
            alvo = ", ".join(f"{a} ({n})" for a, n in sorted(deps[m].items())) or "nenhum"
            out.append(f"| {m} | {alvo} |")
        out.append(f"\nTotal de arestas entre módulos: {sum(len(v) for v in deps.values())}")
        out += ["", "## 4. Cobertura (JaCoCo)", ""]
        if cob is None:
            out.append(f"Cobertura: {rel}")
        else:
            out += ["| Módulo | Comandos (instruções) | Ramos (branches) |", "| --- | --- | --- |"]
            ti = [0, 0, 0, 0]
            for m in sorted(cob):
                v = cob[m]
                ti = [a + b for a, b in zip(ti, v)]
                out.append(f"| {m} | {pct(v[1], v[0])} | {pct(v[3], v[2])} |")
            out.append(f"| **Total** | **{pct(ti[1], ti[0])}** | **{pct(ti[3], ti[2])}** |")
            destino_rel = os.path.join(raiz_repo, "docs", "metricas", f"jacoco-{args.versao.replace('/', '_')}")
            shutil.rmtree(destino_rel, ignore_errors=True)
            shutil.copytree(rel, destino_rel)
            out.append(f"\nRelatório completo copiado para {os.path.relpath(destino_rel, raiz_repo)}/index.html")
        texto = "\n".join(out) + "\n"
        print(texto)
        pasta = os.path.join(raiz_repo, "docs", "metricas")
        os.makedirs(pasta, exist_ok=True)
        with open(os.path.join(pasta, f"{args.versao.replace('/', '_')}.md"), "w", encoding="utf-8") as f:
            f.write(texto)
    finally:
        sh(["git", "worktree", "remove", "--force", wt], cwd=raiz_repo, check=False)
        shutil.rmtree(tmp, ignore_errors=True)


if __name__ == "__main__":
    main()
