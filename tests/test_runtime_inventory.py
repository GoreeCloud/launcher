import copy
import unittest
from unittest.mock import patch
import runtime_inventory as inv

ROOT = "project :app"
LIB = "org.example:lib:1.2.3"
def graph():
    return {"configuration":"releaseRuntimeClasspath","root":ROOT,
            "components":[{"id":ROOT,"group":None,"artifact":None,"version":None},
                          {"id":LIB,"group":"org.example","artifact":"lib","version":"1.2.3"}],
            "edges":[{"from":ROOT,"to":LIB,"requested":LIB,"constraint":False}]}
def run(g=None, markers=None):
    return inv.inventory(graph() if g is None else g,"a"*40,"1.0.0","b"*64,markers)
def marker(version="1.2.3", coordinate="org.example:lib"):
    return {"dependency_marker_inventory":{"marker_count":1,"unresolved_markers":[],
                "candidate_coordinates":[{"candidate_maven_coordinate":coordinate,"version":version}]}}

class RuntimeInventoryTests(unittest.TestCase):
    def test_graph_to_inventory(self):
        b,r=run()
        self.assertEqual(b["components"][0]["purl"],"pkg:maven/org.example/lib@1.2.3")
        self.assertEqual(r["resolved_components"],1)
        self.assertIn({"ref":"launcher-app","dependsOn":["pkg:maven/org.example/lib@1.2.3"]},b["dependencies"])
    def test_constraint_not_runtime_edge(self):
        g=graph(); g["edges"][0]["constraint"]=True
        b,r=run(g)
        self.assertEqual(r["constraint_count"],1)
        self.assertIn({"ref":"launcher-app","dependsOn":[]},b["dependencies"])
    def test_exact_marker(self):
        _,r=run(markers=marker())
        self.assertEqual(r["markers"]["exact_matches"],["org.example:lib"])
    def test_discrepancies(self):
        _,r=run(markers=marker("9.0.0"))
        self.assertEqual(len(r["markers"]["version_mismatches"]),1)
        _,r=run(markers=marker(coordinate="org.other:lib"))
        self.assertEqual(r["markers"]["missing"],["org.other:lib"])
    def test_bad_edge(self):
        g=graph(); g["edges"][0]["to"]="unknown"
        with self.assertRaises(ValueError): run(g)
    def test_duplicate_component(self):
        g=graph(); g["components"].append(copy.deepcopy(g["components"][1]))
        with self.assertRaises(ValueError): run(g)
    def test_invalid_configuration(self):
        g=graph(); g["configuration"]="testRuntimeClasspath"
        with self.assertRaises(ValueError): run(g)
    def test_unknown_component(self):
        g=graph(); g["components"][1]["group"]=None
        with self.assertRaises(ValueError): run(g)
    def test_pinned_native_project(self):
        g=graph()
        ui="project :gc-ui-compose"
        g["components"].append({"id":ui,"group":None,"artifact":None,"version":None})
        g["edges"].extend([{"from":ROOT,"to":ui,"requested":ui,"constraint":False},
                           {"from":ui,"to":LIB,"requested":LIB,"constraint":False}])
        b,r=run(g)
        self.assertEqual(r["resolved_components"],1)
        self.assertEqual(r["internal_source_components"],1)
        native=next(c for c in b["components"] if c["name"]=="GoreeCloud UI Compose")
        self.assertEqual(native["licenses"],[{"license":{"id":"MIT"}}])
        self.assertIn({"ref":native["bom-ref"],"dependsOn":["pkg:maven/org.example/lib@1.2.3"]},b["dependencies"])
    def test_native_project_requires_verified_source(self):
        g=graph()
        g["components"].append({"id":"project :gc-ui-compose","group":None,"artifact":None,"version":None})
        with patch("gc_ui_tokens.verify_native_module",side_effect=ValueError("source drift")):
            with self.assertRaisesRegex(ValueError,"source drift"): run(g)
    def test_unknown_internal_project_rejected(self):
        g=graph()
        g["components"].append({"id":"project :unreviewed","group":None,"artifact":None,"version":None})
        with self.assertRaises(ValueError): run(g)
    def test_spoofed_native_project_rejected(self):
        g=graph()
        g["components"].append({"id":"project :gc-ui-compose","group":"wrong","artifact":None,"version":None})
        with self.assertRaises(ValueError): run(g)
    def test_duplicate_marker(self):
        m=marker(); d=m["dependency_marker_inventory"]; d["candidate_coordinates"]*=2; d["marker_count"]=2
        with self.assertRaises(ValueError): run(markers=m)

if __name__ == "__main__":
    unittest.main()
