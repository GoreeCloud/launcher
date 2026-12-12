"""Identify the editable Universal Search node, not its semantic wrapper."""

def focused_search_input(nodes):
    wrappers=[n for n in nodes if n.get("content-desc")=="Universal Search query"]
    if len(wrappers)!=1:
        return False
    wrapper=wrappers[0]
    box=wrapper.get("bounds")
    package=wrapper.get("package")
    if not box or not package:
        return False
    fields=[n for n in nodes if n.get("class")=="android.widget.EditText"
            and n.get("package")==package and n.get("bounds")==box]
    return (len(fields)==1 and fields[0].get("focusable")=="true"
            and fields[0].get("focused")=="true")
