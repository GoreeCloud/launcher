#!/usr/bin/env python3
"""Offline Gradle runtime inventory and optional APK-marker reconciliation."""
import argparse
import hashlib
import json
import re
from pathlib import Path
from urllib.parse import quote

LIMIT = 16 * 1024 * 1024
TOKEN = re.compile(r"[A-Za-z0-9_.+-]{1,200}")

def require(ok, message):
    if not ok:
        raise ValueError(message)

def load(path):
    with path.open("rb") as stream:
        data = stream.read(LIMIT + 1)
    require(len(data) <= LIMIT, "Input exceeds limit")
    def pairs(items):
        result = {}
        for k, v in items:
            require(k not in result, "Duplicate JSON key")
            result[k] = v
        return result
    return json.loads(data, object_pairs_hook=pairs), hashlib.sha256(data).hexdigest()

def inventory(graph, source, version, digest, markers=None):
    require(re.fullmatch(r"[0-9a-f]{40}", source), "Exact source SHA required")
    require(isinstance(version, str) and TOKEN.fullmatch(version), "Invalid app version")
    require(graph["configuration"] == "releaseRuntimeClasspath", "Wrong configuration")
    root = graph["root"]
    components, edges = graph["components"], graph["edges"]
    require(isinstance(root, str) and len(components) <= 10000 and len(edges) <= 100000, "Invalid graph bounds")
    refs, modules, rows = {}, {}, []
    internal = []
    for item in components:
        key = item["id"]
        require(isinstance(key, str) and key not in refs, "Duplicate component ID")
        g, a, v = item["group"], item["artifact"], item["version"]
        if key == root:
            require(g is None and a is None and v is None, "Unexpected root")
            refs[key] = "launcher-app"
            continue
        if key == "project :gc-ui-compose":
            require(g is None and a is None and v is None, "Unexpected native UI project identity")
            import gc_ui_tokens as ui
            ui.verify_native_module()
            lock = json.loads((ui.VENDOR / "native-module-lock.json").read_text())
            ref = "goreecloud-ui-source-" + lock["commit"]
            refs[key] = ref
            internal.append({"type":"library","bom-ref":ref,"name":"GoreeCloud UI Compose",
                             "version":lock["commit"],"licenses":[{"license":{"id":"MIT"}}],
                             "properties":[{"name":"goreecloud:inventory:source-module","value":lock["path"]}]})
            continue
        require(all(isinstance(x, str) and TOKEN.fullmatch(x) for x in (g, a, v)), "Unsupported component")
        require(key == f"{g}:{a}:{v}" and (g, a) not in modules, "Ambiguous coordinate")
        ref = f"pkg:maven/{quote(g, safe='')}/{quote(a, safe='')}@{quote(v, safe='')}"
        refs[key], modules[g, a] = ref, v
        rows.append({"type":"library","bom-ref":ref,"group":g,"name":a,"version":v,"purl":ref})
    require(root in refs and rows, "Empty or missing root graph")
    adjacency = {ref:set() for ref in refs.values()}
    for edge in edges:
        require(edge["from"] in refs and edge["to"] in refs and type(edge["constraint"]) is bool, "Invalid relationship")
        if not edge["constraint"]:
            adjacency[refs[edge["from"]]].add(refs[edge["to"]])
    bom = {
        "bomFormat":"CycloneDX","specVersion":"1.5","version":1,
        "metadata":{"component":{"type":"application","name":"GoreeCloud Launcher","version":version,"bom-ref":"launcher-app"},
                    "properties":[{"name":"goreecloud:inventory:scope","value":"resolved releaseRuntimeClasspath; not exact APK composition"},
                                  {"name":"goreecloud:inventory:declared-source-sha","value":source},
                                  {"name":"goreecloud:inventory:graph-sha256","value":digest}]},
        "components":sorted(rows+internal,key=lambda x:x["bom-ref"]),
        "dependencies":[{"ref":ref,"dependsOn":sorted(deps)} for ref,deps in sorted(adjacency.items())]
    }
    report = {"status":"source inventory only; not release approval","resolved_components":len(rows),"internal_source_components":len(internal),
              "relationship_count":len(edges),"constraint_count":sum(e["constraint"] for e in edges)}
    if markers is not None:
        m = markers["dependency_marker_inventory"]
        candidates, unresolved = m["candidate_coordinates"], m["unresolved_markers"]
        require(len(candidates)+len(unresolved)==m["marker_count"]<=1000, "Invalid marker count")
        matched, missing, mismatch, seen = [], [], [], set()
        for c in candidates:
            name, ver = c["candidate_maven_coordinate"], c["version"]
            require(name.count(":")==1 and name not in seen, "Ambiguous marker coordinate")
            seen.add(name)
            selected = modules.get(tuple(name.split(":")))
            if selected is None:
                missing.append(name)
            elif selected != ver:
                mismatch.append({"coordinate":name,"marker_version":ver,"resolved_version":selected})
            else:
                matched.append(name)
        report["markers"] = {"exact_matches":sorted(matched),"missing":sorted(missing),
                             "version_mismatches":mismatch,"unresolved_count":len(unresolved)}
    return bom, report

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("graph",type=Path)
    parser.add_argument("--source",required=True)
    parser.add_argument("--version",required=True)
    parser.add_argument("--markers",type=Path)
    parser.add_argument("--output",type=Path,required=True)
    args = parser.parse_args()
    graph, digest = load(args.graph)
    markers = load(args.markers)[0] if args.markers else None
    bom, report = inventory(graph,args.source,args.version,digest,markers)
    with args.output.open("x",encoding="utf-8") as stream:
        json.dump(bom,stream,indent=2)
        stream.write("\n")
    print(json.dumps(report,indent=2))
    if markers and (report["markers"]["missing"] or report["markers"]["version_mismatches"]):
        return 2
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
