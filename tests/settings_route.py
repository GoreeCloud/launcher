"""Where each launcher setting lives since settings are a list of places. Labels not listed here belong to a dialog or an older page."""
PLACES={
    "Personal home":(),"Work home":("Workday","Waiting","Work switch","Work widget style","Next Work meeting"),
    "Home screen":("Home pages","Lock home & dock editing","Home grid","Home grid columns","Home spacing","Reset home grid","Default Home items","Glance weather","Home app selection","Recommended layout","Work profile"),
    "Dock":("Dock apps per page","Manage dock apps","Dock appearance","Dock icon size","Dock icon labels","Dock pages"),
    "App drawer":("Drawer background","Drawer rows","Drawer columns","Sort apps","Manage hidden apps","Favorites"),
    "Folders":("Folder appearance","Folder window","Folder search"),
    "Universal Search":("Search presentation","Home swipe-down","Search suggestions","Search privacy","Search calculator","Search unit conversions","Search device actions","GoreeCloud Search server","Web search","Configure AI Support",
        "Frequent and Recent enabled · on-device","Frequent and Recent history off"),
    "Appearance":("Wallpapers","Icon size","Icon labels","Icon masking","Icon animations","Widget animations","Icon pack","Launcher theme","Light","Dark"),
    "Gestures & interaction":("Home gestures","Set as default launcher","Request Android Home role","Create folders by dragging (preview)","On · hold over icon to group","Off · existing folders accept apps"),
    "Notification badges":("Show notification badges","Android notification access","Off · no notification counts"),
    "Privacy & recovery":("Report a security problem","Reset to my setup","Earlier versions","Layout backup and restore","Local recovery copy","Clear launch history","Privacy & about"),
    "Getting started":("Setup Wizard","Tips"),
}
def place(label):return next((title for title,items in PLACES.items() if label in items),None)
def next_tap(nodes,label):
    """The node to tap on the way to [label], or None when the caller should scroll the current page."""
    where=place(label)
    if where is None:return None
    def find(text=None,desc=None):return next((n for n in nodes if (text is not None and n.get("text")==text) or (desc is not None and n.get("content-desc")==desc)),None)
    inside=find(desc="Back to all settings")
    if inside is None:
        # Only the first page has both the settings search and the way out; dialogs and old versions have neither.
        return find(text=where) if find(desc="Back from settings") is not None and find(text="Search settings") is not None and not any(n.get("content-desc","").startswith("Go to ") for n in nodes) else None
    title=next((n for n in nodes if n.get("text")==where),None)
    if title is None:return inside
    return find(text="More options")
