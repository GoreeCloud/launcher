# Home item movement

Each Home page is a grid with the chosen rows and columns. Shortcuts and folders use one cell. Widgets, GoreeCloud Glance and default folders use a rectangle of cells.

- **Drag:** hold an item, then move in any direction. Open positions are outlined and the landing position is highlighted. Hold at a side edge to continue on the next page.
- **Without dragging:** Widget options has one-step Up, Down, Left and Right, plus Narrower, Wider, Shorter and Taller. App, folder and default-item menus can move an item to another page.
- **Only the moved item moves.** An occupied position resolves to the closest open one. Two shortcuts on the same page swap.
- **Full pages:** nothing is dropped. Rows are added for display only and the page scrolls.

## Storage

- Shortcut positions: `home_slots_<page>` (unchanged).
- Widget rectangles: `widget_cell_<page>`, `widget_extra_cell_<page>`, then `widget_extra2_cell_<page>` and so on, as `row,column,width,height`. Host IDs never change during a move and are never exported.
- Default items: `<item>_cell` and `<item>_page`, included in layout backups.
- A widget from an earlier version has no rectangle until something on its page is edited. Until then its top or bottom position and height select an equivalent one.

The layout lock, pending-widget check and stale-binding checks apply to every move.
