"""Identify the active editor preview by its exclusive in-preview Delete action."""
import re

def rectangle(node):
    match=re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",node.get("bounds",""))
    if not match:return None
    x1,y1,x2,y2=map(int,match.groups())
    return (x1,y1,x2,y2) if x1<x2 and y1<y2 else None

def active_editor_preview(nodes,index=None):
    actions=[n for n in nodes if n.get("content-desc")=="Delete page"]
    if len(actions)!=1:return None
    action=actions[0]
    inner=rectangle(action)
    package=action.get("package")
    if inner is None or not package:return None
    previews=[]
    for n in nodes:
        if not re.fullmatch(r"Home preview [1-8]",n.get("content-desc","")) or n.get("package")!=package:
            continue
        outer=rectangle(n)
        if outer and outer[0]<=inner[0]<inner[2]<=outer[2] and outer[1]<=inner[1]<inner[3]<=outer[3]:
            previews.append(n)
    if len(previews)!=1:return None
    preview=previews[0]
    if index is not None and preview.get("content-desc")!=f"Home preview {index}":return None
    return preview
