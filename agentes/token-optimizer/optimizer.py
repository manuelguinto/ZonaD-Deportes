"""Adapter for the local, deterministic features of token-optimizer-kit."""

import argparse
import hashlib
import importlib.util
import json
from pathlib import Path
import sqlite3
import sys


HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
ROOT_FILES = {"AGENTS.md", "README.md"}
AREAS = {"services", "frontend", "excel", "docs", "management", "scripts", "tests"}
EXTENSIONS = {".md", ".txt", ".html", ".css", ".java", ".js", ".jsx", ".ts", ".tsx",
              ".mjs", ".cjs", ".py", ".ps1", ".ino", ".h", ".cpp", ".bas", ".vbs"}
PRIVATE = {"node_modules", "target", "dist", "build", "lab", "data", "status", "reports",
           "local-backup", "firebase-export", "venv", "__pycache__"}


class SearchConnection(sqlite3.Connection):
    def close(self):
        # The kit closes after indexing and reopens for the query.
        pass


def project_file(value, *, plan=False, missing=False):
    path = Path(value)
    if path.is_absolute() or ".." in path.parts or not path.parts:
        raise ValueError("Usa una ruta relativa dentro de ZonaD-Deportes.")
    resolved = (ROOT / path).resolve()
    if not resolved.is_relative_to(ROOT) or resolved.relative_to(ROOT) != path:
        raise ValueError("No se permiten enlaces ni rutas externas.")
    for component in path.parts:
        name = component.lower()
        if (name.startswith(".") or name in PRIVATE
                or any(label in name for label in ("secret", "credential", "password", "private-key"))):
            raise ValueError("Ruta excluida del optimizador.")
    if path.name not in ROOT_FILES or len(path.parts) != 1:
        if path.parts[0] not in AREAS or path.suffix.lower() not in (EXTENSIONS | ({".json"} if plan else set())):
            raise ValueError("Formato o área fuera del alcance del optimizador.")
    if resolved.exists():
        if not resolved.is_file() or resolved.stat().st_size > 512 * 1024:
            raise ValueError("Se requiere un archivo de hasta 512 KiB.")
    elif not missing:
        raise FileNotFoundError(path)
    return resolved


def load_kit():
    config = json.loads((HERE / "settings.json").read_text(encoding="utf-8"))
    scripts = Path(config["kitRoot"]) / "scripts"
    for name, expected in config["sha256"].items():
        if hashlib.sha256((scripts / name).read_bytes()).hexdigest().upper() != expected:
            raise ValueError("El kit cambió. Revisa la procedencia y las huellas antes de usarlo.")
    modules = {}
    for name in ("textutil", "files_tools", "search"):
        spec = importlib.util.spec_from_file_location(name, scripts / (name + ".py"))
        module = importlib.util.module_from_spec(spec)
        sys.modules[name] = module
        spec.loader.exec_module(module)
        modules[name] = module
    return config, modules["files_tools"], modules["search"]


def parse_args():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="action", required=True)
    commands.add_parser("estado")
    read = commands.add_parser("leer")
    read.add_argument("archivo")
    read.add_argument("--modo", choices=("indice", "seccion", "lineas", "buscar"), default="indice")
    read.add_argument("--seccion", default="")
    read.add_argument("--desde", type=int, default=0)
    read.add_argument("--hasta", type=int, default=0)
    read.add_argument("--patron", default="")
    search = commands.add_parser("buscar")
    search.add_argument("consulta")
    search.add_argument("archivos", nargs="+")
    edit = commands.add_parser("editar")
    edit.add_argument("plan")
    edit.add_argument("--aplicar", action="store_true")
    return parser.parse_args()


def main():
    args = parse_args()
    config, files, search = load_kit()
    if args.action == "estado":
        return {"kit": config["version"], "python": sys.version.split()[0],
                "funciones": ["leer", "buscar", "editar"], "perfil": "determinista"}
    if args.action == "leer":
        path = project_file(args.archivo)
        result, total, returned = files.read_document(
            path, modo=args.modo, seccion=args.seccion, desde=args.desde,
            hasta=args.hasta, patron=args.patron, max_caracteres=6000)
        return {"texto": result[:6000], "caracteresArchivo": total, "caracteresFragmentos": returned}
    if args.action == "buscar":
        if len(args.archivos) > 30 or len(args.consulta) > 200:
            raise ValueError("Busca en hasta 30 archivos con una consulta de hasta 200 caracteres.")
        selected = sorted({project_file(path) for path in args.archivos})
        search.candidate_files = lambda *unused: iter(selected)
        index = sqlite3.connect(":memory:", factory=SearchConnection)
        try:
            index.executescript(search.SCHEMA)
            search.connect = lambda folder: index
            result, stats = search.search(ROOT, args.consulta, max_resultados=5, modo="palabras",
                                          include_docs=False, budget=10)
        finally:
            sqlite3.Connection.close(index)
        return {"texto": result[:6000], **stats}

    operations = json.loads(project_file(args.plan, plan=True).read_text(encoding="utf-8-sig"))
    if not isinstance(operations, list) or not 1 <= len(operations) <= 20:
        raise ValueError("El plan debe contener entre 1 y 20 operaciones.")
    for operation in operations:
        if not isinstance(operation, dict) or "archivo" not in operation:
            raise ValueError("Cada operación requiere archivo.")
        if any(alias in operation for alias in files.FILE_KEYS if alias != "archivo"):
            raise ValueError("Usa únicamente archivo para indicar el destino.")
        destination = project_file(operation["archivo"], missing=True)
        intermediate = destination.with_name(destination.name + ".tok-tmp")
        if args.aplicar and (intermediate.exists() or intermediate.is_symlink()):
            raise ValueError("Ya existe un archivo temporal para el destino.")
        operation["archivo"] = str(destination)
    result, count, paths = files.edit_files(operations, vista_previa=not args.aplicar)
    return {"texto": result[:6000], "operaciones": count, "archivos": paths, "aplicado": args.aplicar}


if __name__ == "__main__":
    try:
        print(json.dumps(main(), ensure_ascii=False))
    except Exception as error:
        print(json.dumps({"error": type(error).__name__, "detalle": str(error)[:500]}, ensure_ascii=False))
        sys.exit(1)
