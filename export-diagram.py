#!/usr/bin/env python3
"""Export the Claude whiteboard of this project's modules into modulith.drawio.png.

    ./export-diagram.py                      # fetch the live board, write modulith.drawio(.png)
    ./export-diagram.py --from-json f.json   # skip the fetch, convert a saved snapshot

The output is a draw.io PNG: a picture that also carries the editable diagram,
so draw.io (desktop, web, IntelliJ/VS Code plugins) opens and edits it.

How the board is read: the whiteboard is a claude.ai artifact whose elements live in
the artifact's database. Only a signed-in claude.ai account reads it, through the
`claude-artifacts` tools of Claude Code. Those tools exist only in an interactive
Claude Code session (not in `claude -p`), so this script starts `claude` in a
pseudo-terminal, asks it to call db_get/db_list, reads the raw tool results from the
session transcript, then stops that session and deletes its transcript.
No credential is stored here: it reuses your own Claude Code login.
The fetched board is cached in .board.json (git-ignored).

Needs: python3, Claude Code (`claude`, signed in), draw.io desktop (`drawio` CLI).
"""
import argparse
import glob
import html
import json
import os
import re
import select
import shutil
import signal
import subprocess
import sys
import time
import uuid
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.abspath(__file__))
SLUG = "3530cc2e-b85e-4655-97c0-d23c300de29c"  # https://claude.ai/artifact/7ZxSR1o3zkpZddbaWY5eLj
CACHE = os.path.join(ROOT, ".board.json")
OUT_DRAWIO = os.path.join(ROOT, "modulith.drawio")
OUT_PNG = os.path.join(ROOT, "modulith.drawio.png")

# ---------------------------------------------------------------- fetch

DB_LIST = "mcp__claude-artifacts__db_list"
DB_GET = "mcp__claude-artifacts__db_get"
PROMPT = (
    f"Load the tools with ToolSearch query \"select:{DB_LIST},{DB_GET}\" if they are not loaded, then make "
    f"these two read-only calls in parallel: {DB_GET} with slug {SLUG} and path \"board/meta\"; "
    f"{DB_LIST} with slug {SLUG}, collection \"elements\", limit 1000. "
    "Never write to the board. After both results arrive, reply only: done."
)


def _tool_results(transcript):
    """{tool name: tool_result content} found so far in a session transcript."""
    names, results = {}, {}
    try:
        lines = open(transcript, encoding="utf-8").read().splitlines()
    except OSError:
        return results
    for line in lines:
        try:
            msg = (json.loads(line).get("message") or {})
        except ValueError:
            continue
        content = msg.get("content")
        if not isinstance(content, list):
            continue
        for block in content:
            if not isinstance(block, dict):
                continue
            if block.get("type") == "tool_use":
                names[block.get("id")] = block.get("name")
            elif block.get("type") == "tool_result" and block.get("tool_use_id") in names:
                results[names[block["tool_use_id"]]] = block
    return results


def _docs(block):
    """The JSON documents (one per line) inside a claude-artifacts tool result."""
    if block.get("is_error"):
        raise SystemExit(f"claude-artifacts call failed: {str(block.get('content'))[:500]}")
    content = block.get("content")
    if isinstance(content, list):
        content = "\n".join(c.get("text", "") for c in content if isinstance(c, dict))
    docs = []
    for line in str(content).splitlines():
        line = line.strip()
        if line.startswith("{"):
            try:
                docs.append(json.loads(line))
            except ValueError:
                pass
    return docs


def fetch_board(timeout=240):
    claude = os.environ.get("CLAUDE_BIN") or shutil.which("claude")
    if not claude:
        raise SystemExit("Claude Code (`claude`) is not on PATH; use --from-json <snapshot>")
    import pty

    sid = str(uuid.uuid4())
    projects = os.path.expanduser("~/.claude/projects")
    pid, fd = pty.fork()  # the child leads its own session: killpg reaches its MCP servers too
    if pid == 0:
        os.chdir(ROOT)
        os.environ.pop("CLAUDECODE", None)
        os.execvp(claude, [claude, "--session-id", sid, "--model", "sonnet",
                           "--allowedTools", f"ToolSearch,{DB_LIST},{DB_GET}", "--", PROMPT])
    print(f"fetching the board through an interactive Claude Code session ({sid[:8]})...", file=sys.stderr)
    transcript, results = None, {}
    deadline = time.time() + timeout
    try:
        while time.time() < deadline:
            ready, _, _ = select.select([fd], [], [], 0.5)
            if ready:
                try:
                    os.read(fd, 65536)  # keep draining the terminal, or claude blocks on output
                except OSError:
                    break
            if transcript is None:
                found = glob.glob(os.path.join(projects, "*", sid + ".jsonl"))
                transcript = found[0] if found else None
            if transcript:
                results = _tool_results(transcript)
                if DB_LIST in results and DB_GET in results:
                    break
    finally:
        _stop(pid, fd)
        for path in glob.glob(os.path.join(projects, "*", sid + ".jsonl")) + glob.glob(os.path.join(projects, "*", sid)):
            shutil.rmtree(path, ignore_errors=True) if os.path.isdir(path) else os.remove(path)
    if DB_LIST not in results or DB_GET not in results:
        raise SystemExit("timed out reading the board through Claude Code "
                         "(is `claude` signed in to claude.ai?); use --from-json <snapshot>")
    meta = next((d for d in _docs(results[DB_GET]) if "order" in d), {})
    elements = [{"id": d["id"], "data": d["data"]} for d in _docs(results[DB_LIST]) if "id" in d and "data" in d]
    if not elements:
        raise SystemExit("the board came back empty")
    return {"meta": meta, "elements": elements}


def _stop(pid, fd):
    for sig, wait in ((signal.SIGTERM, 5), (signal.SIGKILL, 5)):
        try:
            os.killpg(pid, sig)
        except ProcessLookupError:
            pass
        end = time.time() + wait
        while time.time() < end:
            try:
                if select.select([fd], [], [], 0.2)[0]:
                    os.read(fd, 65536)
            except OSError:
                pass
            if os.waitpid(pid, os.WNOHANG)[0]:
                os.close(fd)
                return
    os.close(fd)


# ---------------------------------------------------------------- convert

FILL = {  # named board colours -> (fill, stroke) in a light draw.io look
    "yellow": ("#fef9c3", "#a16207"), "orange": ("#ffedd5", "#c2410c"), "pink": ("#fce7f3", "#be185d"),
    "green": ("#dcfce7", "#15803d"), "blue": ("#dbeafe", "#1d4ed8"), "purple": ("#ede9fe", "#6d28d9"),
    "gray": ("#e5e7eb", "#4b5563"), "grey": ("#e5e7eb", "#4b5563"), "red": ("#fee2e2", "#b91c1c"),
    "terracotta": ("#fde4d8", "#c2410c"), "ink": ("#f3f4f6", "#1f2937"), "white": ("#ffffff", "#1f2937"),
}
INK = {"ink": "#1f2937", "blue": "#1d4ed8", "terracotta": "#c2410c", "red": "#b91c1c", "orange": "#c2410c",
       "green": "#15803d", "gray": "#4b5563", "grey": "#4b5563", "purple": "#6d28d9", "pink": "#be185d",
       "yellow": "#a16207"}
SIZE = {"small": 14, "body": 16, "large": 28, "title": 48}


def ink(c, default="#1f2937"):
    if not c:
        return default
    return c if str(c).startswith("#") else INK.get(c, FILL.get(c, (None, default))[1])


def font_size(s, default=15):
    if s is None:
        return default
    return SIZE.get(s, s) if isinstance(s, str) else s


def label(text):
    """Board markup -> draw.io HTML label: **bold**, '- ' bullets, line breaks."""
    out = []
    for line in (text or "").split("\n"):
        bullet = line.startswith("- ")
        line = html.escape(line[2:] if bullet else line)
        line = re.sub(r"\*\*(.+?)\*\*", r"<b>\1</b>", line)
        out.append(("• " if bullet else "") + line)
    return "<br>".join(out)


def text_box(text, size, wrap=None):
    lines = (text or "").replace("**", "").split("\n")
    if wrap:
        chars_per_line = max(1, int(wrap / (0.52 * size)))
        n = sum(max(1, -(-len(l) // chars_per_line)) for l in lines)
        return wrap, n * 1.35 * size + 4
    return max(len(l) for l in lines) * 0.6 * size + 10, len(lines) * 1.35 * size + 4


def style(d):
    return ";".join(f"{k}={v}" for k, v in d.items()) + ";"


def bounds(el):
    d = el["data"]
    if "w" in d:
        return d["x"], d["y"], d["w"], d["h"]
    size = max(font_size(d.get("size")), 10)
    w, h = text_box(d.get("text"), size, d.get("wrap"))
    return d["x"], d["y"], w, h


def convert(board):
    els = {e["id"]: e for e in board["elements"]}
    order = [i for i in (board.get("meta") or {}).get("order", []) if i in els]
    order += [i for i in sorted(els) if i not in order]

    model = ET.Element("mxGraphModel", dx="1600", dy="1000", grid="0", gridSize="10", guides="1", tooltips="1",
                       connect="1", arrows="1", fold="1", page="0", pageScale="1", math="0", shadow="0")
    root = ET.SubElement(model, "root")
    ET.SubElement(root, "mxCell", id="0")
    ET.SubElement(root, "mxCell", id="1", parent="0")

    def vertex(cid, value, st, x, y, w, h):
        c = ET.SubElement(root, "mxCell", id=cid, value=value, style=style(st), vertex="1", parent="1")
        ET.SubElement(c, "mxGeometry", x=f"{x:g}", y=f"{y:g}", width=f"{w:g}", height=f"{h:g}", **{"as": "geometry"})

    exits = plan_exits(els)
    for eid in order:
        d = els[eid]["data"]
        kind = d.get("type")
        if kind == "container":
            vertex(eid, label(d.get("text")), {
                "rounded": 1, "arcSize": 3, "absoluteArcSize": 0, "html": 1, "whiteSpace": "wrap",
                "fillColor": "#f9fafb", "strokeColor": "#9ca3af", "fontColor": "#111827", "fontSize": 16,
                "fontStyle": 1, "labelPosition": "center", "verticalLabelPosition": "top", "align": "left",
                "verticalAlign": "bottom", "spacingLeft": 2, "spacingBottom": 2, "container": 0,
            }, d["x"], d["y"], d["w"], d["h"])
        elif kind == "shape":
            vertex(eid, label(d.get("text")), shape_style(d), d["x"], d["y"], d["w"], d["h"])
        elif kind == "text":
            size = max(font_size(d.get("size")), 10)
            x, y, w, h = bounds(els[eid])
            vertex(eid, label(d.get("text")), {
                "text": None, "html": 1, "strokeColor": "none", "fillColor": "none", "align": "left",
                "verticalAlign": "top", "whiteSpace": "wrap" if d.get("wrap") else "nowrap", "fontSize": size,
                "fontColor": "#111827", "spacing": 0, "fontStyle": 1 if d.get("size") in ("title", "large") else 0,
            }, x, y, w, h)
        elif kind == "arrow":
            edge(root, eid, d, els, exits.get(eid))
    for c in root.iter("mxCell"):  # 'text' style token has no value
        if "style" in c.attrib:
            c.set("style", c.get("style").replace("text=None;", "text;"))

    mxfile = ET.Element("mxfile", host="export-diagram.py")
    diagram = ET.SubElement(mxfile, "diagram", id="modulith", name=(board.get("meta") or {}).get("title") or "Board")
    diagram.append(model)
    ET.indent(mxfile)
    return ET.tostring(mxfile, encoding="unicode")


def shape_style(d):
    color = d.get("color")
    if color and str(color).startswith("#"):
        fill, stroke, font = color, color, "#ffffff"
    else:
        fill, stroke = FILL.get(color or "gray", FILL["gray"])
        font = "#111827"
    if d.get("hollow"):
        fill = "none"
    if d.get("stroke"):
        stroke = ink(d["stroke"])
    size = font_size(d.get("size"))
    kind = d.get("kind", "rect")
    st = {"html": 1, "whiteSpace": "wrap", "fillColor": fill, "strokeColor": stroke, "fontColor": font,
          "fontSize": size, "align": d.get("textAlign", "center"), "verticalAlign": "middle"}
    if kind == "pill":
        st.update(rounded=1, arcSize=50, fontSize=min(size, max(9, int(d["h"] * 0.55))), spacing=0,
                  align="center", fontStyle=1)
    elif kind == "rounded":
        st.update(rounded=1, arcSize=8)
    elif kind == "database":
        st.update(shape="cylinder3", boundedLbl=1, backgroundOutline=1, size=12)
    elif kind in ("ellipse", "circle"):
        st.update(ellipse=1)
    elif kind == "diamond":
        st.update(rhombus=1)
    else:
        st.update(rounded=0)
    if st["align"] == "left":
        st.update(spacingLeft=10)
    return st


SIDE = {"top": (0.5, 0), "bottom": (0.5, 1), "left": (0, 0.5), "right": (1, 0.5)}


def center(ref, els):
    if isinstance(ref, list):
        return ref[0], ref[1]
    x, y, w, h = bounds(els[ref])
    return x + w / 2, y + h / 2


def lane(d, els):
    """Y of the horizontal leg for a board route plan ["v", dy] (dy from the source's centre)."""
    b = d.get("bends")
    if isinstance(b, list) and len(b) == 2 and b[0] == "v" and isinstance(b[1], (int, float)):
        return center(d["from"], els)[1] + b[1]
    return None


def plan_exits(els):
    """Spread the routed arrows that leave the same side of one element so they don't overlap,
    nested so their lanes never cross: going left, the nearer lane exits further left."""
    groups = {}
    for eid, e in els.items():
        d = e["data"]
        if d.get("type") != "arrow" or isinstance(d.get("from"), list) or d.get("from") not in els:
            continue
        y = lane(d, els)
        if y is None or d.get("to") not in els:
            continue
        sx, sy = center(d["from"], els)
        side = "top" if y < sy else "bottom"
        tx = center(d["to"], els)[0]
        groups.setdefault((d["from"], side), []).append((eid, tx < sx, abs(y - sy)))
    exits = {}
    for (_, side), arrows in groups.items():
        lefts = sorted([a for a in arrows if a[1]], key=lambda a: a[2])
        rights = sorted([a for a in arrows if not a[1]], key=lambda a: -a[2])
        ordered = lefts + rights
        for i, (eid, _, _) in enumerate(ordered):
            exits[eid] = ((i + 1) / (len(ordered) + 1), 0 if side == "top" else 1)
    return exits


def edge(root, eid, d, els, exit_xy):
    color = ink(d.get("color"))
    heads = d.get("heads") or ["none", "arrow"]
    st = {"html": 1, "rounded": 1, "strokeColor": color, "strokeWidth": 1.5, "fontColor": color, "fontSize": 13,
          "labelBackgroundColor": "#ffffff", "endArrow": "block" if heads[-1] != "none" else "none", "endFill": 1,
          "startArrow": "block" if heads[0] not in ("none", None) else "none", "startFill": 1}
    if d.get("dash"):
        st.update(dashed=1, dashPattern="6 4")
    src, dst = d.get("from"), d.get("to")
    y = lane(d, els)
    points = []
    if y is not None:
        sx, sy = center(src, els)
        if exit_xy and not isinstance(src, list):
            x, yy, w, h = bounds(els[src])
            sx, sy = x + exit_xy[0] * w, yy + exit_xy[1] * h
            st.update(exitX=exit_xy[0], exitY=exit_xy[1], exitDx=0, exitDy=0, exitPerimeter=0)
        tx, ty = center(dst, els)
        if not isinstance(dst, list):
            st.update(entryX=0.5, entryY=0 if y < ty else 1, entryDx=0, entryDy=0, entryPerimeter=0)
        points = [(sx, y), (tx, y)]
    else:
        st["edgeStyle"] = "orthogonalEdgeStyle"
        if d.get("fromSide") in SIDE and not isinstance(src, list):
            st.update(exitX=SIDE[d["fromSide"]][0], exitY=SIDE[d["fromSide"]][1], exitPerimeter=0)
        if d.get("toSide") in SIDE and not isinstance(dst, list):
            st.update(entryX=SIDE[d["toSide"]][0], entryY=SIDE[d["toSide"]][1], entryPerimeter=0)
    attrs = {"id": eid, "value": html.escape(d.get("label") or ""), "style": style(st), "edge": "1", "parent": "1"}
    if not isinstance(src, list) and src in els:
        attrs["source"] = src
    if not isinstance(dst, list) and dst in els:
        attrs["target"] = dst
    c = ET.SubElement(root, "mxCell", **attrs)
    g = ET.SubElement(c, "mxGeometry", relative="1", **{"as": "geometry"})
    if isinstance(src, list):
        ET.SubElement(g, "mxPoint", x=f"{src[0]:g}", y=f"{src[1]:g}", **{"as": "sourcePoint"})
    if isinstance(dst, list):
        ET.SubElement(g, "mxPoint", x=f"{dst[0]:g}", y=f"{dst[1]:g}", **{"as": "targetPoint"})
    if points:
        arr = ET.SubElement(g, "Array", **{"as": "points"})
        for px, py in points:
            ET.SubElement(arr, "mxPoint", x=f"{px:g}", y=f"{py:g}")


# ---------------------------------------------------------------- export

def export_png(src, dst):
    drawio = os.environ.get("DRAWIO_BIN") or shutil.which("drawio") or "/Applications/draw.io.app/Contents/MacOS/draw.io"
    if not os.path.exists(drawio) and not shutil.which(drawio):
        raise SystemExit("draw.io desktop not found (brew install --cask drawio)")
    cmd = [drawio, "--export", "--format", "png", "--embed-diagram", "--border", "24", "--scale", "1.5",
           "--disable-update", "--output", dst, src]
    r = subprocess.run(cmd, capture_output=True, text=True, timeout=180)
    if r.returncode != 0 or not os.path.exists(dst):
        raise SystemExit(f"draw.io export failed ({r.returncode}): {r.stderr or r.stdout}")


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    ap.add_argument("--from-json", metavar="FILE", help="convert this board snapshot instead of fetching it")
    args = ap.parse_args()
    if args.from_json:
        board = json.load(open(args.from_json, encoding="utf-8"))
    else:
        board = fetch_board()
        with open(CACHE, "w", encoding="utf-8") as f:
            json.dump(board, f, ensure_ascii=False, indent=1)
    with open(OUT_DRAWIO, "w", encoding="utf-8") as f:
        f.write(convert(board))
    if os.path.exists(OUT_PNG):
        os.remove(OUT_PNG)
    export_png(OUT_DRAWIO, OUT_PNG)
    print(f"{len(board['elements'])} board elements -> {os.path.relpath(OUT_PNG, os.getcwd())}")


if __name__ == "__main__":
    main()
