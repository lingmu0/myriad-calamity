"""Capture Blockbench previews and animated kick GIF for Dr. Zomboss GeckoLib models."""
from pathlib import Path
import base64
import io
import json
from PIL import Image, ImageDraw, ImageFont
from blockbench_mcp import request

ROOT = Path(__file__).resolve().parents[1]
PREVIEWS = ROOT / "modeling/previews"
PREVIEWS.mkdir(parents=True, exist_ok=True)


def init_session():
    state = ROOT / ".work/bb-session.json"
    if state.exists():
        state.unlink()
    request("initialize", {
        "protocolVersion": "2024-11-05",
        "capabilities": {},
        "clientInfo": {"name": "ZombossPreview", "version": "1.0"}
    })
    request("notifications/initialized", notification=True)


def call(name, args):
    res = request("tools/call", {"name": name, "arguments": args})
    if res.get("isError"):
        raise RuntimeError(res)
    return res


def eval_js(code):
    return call("risky_eval", {"code": code})


def snap(bg="#11161f"):
    res = call("capture_screenshot", {})
    img_item = next(c for c in res["content"] if c["type"] == "image")
    im = Image.open(io.BytesIO(base64.b64decode(img_item["data"]))).convert("RGBA")
    bg_im = Image.new("RGBA", im.size, bg)
    return Image.alpha_composite(bg_im, im).convert("RGB")


def select_project(identifier):
    eval_js(
        f"(() => {{ const p = ModelProject.all.find(x => x.model_identifier === {json.dumps(identifier)}); "
        f"if (!p) throw new Error('Missing project ' + {json.dumps(identifier)}); "
        f"p.select(); Canvas.updateAll(); return p.name; }})()"
    )


def set_camera(pos, target):
    eval_js(
        f"(() => {{ unselectAll(); const p = Preview.selected; p.setProjectionMode(false); "
        f"p.camera.position.set({pos[0]}, {pos[1]}, {pos[2]}); "
        f"p.controls.target.set({target[0]}, {target[1]}, {target[2]}); "
        f"p.camera.lookAt(p.controls.target); p.controls.update(); p.render(); return true; }})()"
    )


def set_anim(name, t):
    eval_js(
        f"(() => {{ Modes.options.animate.select(); Animation.all.forEach(a => a.playing = false); "
        f"const a = Animation.all.find(x => x.name === {json.dumps(name)}); "
        f"a.select(); a.playing = true; Timeline.setTime({t}); Animator.preview(); unselectAll(); Preview.selected.render(); return true; }})()"
    )


def main():
    init_session()
    try:
        font = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 20)
        small = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 16)
    except Exception:
        font = ImageFont.load_default()
        small = font

    # 1. Capture crisp Fury tombstone preview
    select_project("zomboss_tombstone_fury")
    eval_js("(() => { Modes.options.edit.select(); return true; })()")
    set_camera([34, 26, -42], [0, 15, 0])
    fury_img = snap("#141923")
    fury_img.save(PREVIEWS / "zomboss_tombstone_fury.png")

    # 2. Capture biomechanical kick 4-phase contact sheet + animated GIF on Zomboss Leg
    select_project("zomboss_leg")
    set_camera([345, 132, -45], [0, 108, -28])

    phases = [
        ("1. 屈膝后摆蓄力 (0.68s)", 0.68),
        ("2. 大腿先甩 · 小腿滞后 (0.94s)", 0.94),
        ("3. 膝盖爆发甩踢命中 (1.18s)", 1.18),
        ("4. 重力收腿缓冲落地 (1.62s)", 1.62),
    ]
    phase_imgs = []
    for label, t in phases:
        set_anim("kick", t)
        im = snap("#121721")
        if abs(t - 0.68) < 0.01:
            im.save(PREVIEWS / "zomboss_leg_kick_windup.png")
        if abs(t - 1.18) < 0.01:
            im.save(PREVIEWS / "zomboss_leg_kick_strike.png")
        im.thumbnail((480, 360))
        tile = Image.new("RGB", (480, 400), "#121721")
        tile.paste(im, ((480 - im.width) // 2, 36 + (360 - im.height) // 2))
        d = ImageDraw.Draw(tile)
        d.text((16, 8), label, fill="#f0d89e", font=small)
        phase_imgs.append(tile)
    strip = Image.new("RGB", (960, 800), "#0b0f16")
    for idx, tile in enumerate(phase_imgs):
        strip.paste(tile, ((idx % 2) * 480, (idx // 2) * 400))
    strip.save(PREVIEWS / "zomboss_leg_kick_phases.png")

    # Animated kick GIF (24 fps across 2.15s = ~44 frames)
    gif_frames = []
    for i in range(44):
        t = min(2.15, i * 0.05)
        set_anim("kick", t)
        im = snap("#10151e")
        im.thumbnail((560, 420))
        frame = Image.new("RGB", (560, 456), "#10151e")
        frame.paste(im, ((560 - im.width) // 2, 36 + (420 - im.height) // 2))
        d = ImageDraw.Draw(frame)
        d.text((16, 8), f"僵王博士 · 机械腿自然前踢  t={t:.2f}s", fill="#f0d89e", font=small)
        gif_frames.append(frame)
    gif_frames[0].save(
        PREVIEWS / "zomboss_leg_kick.gif",
        save_all=True,
        append_images=gif_frames[1:],
        duration=50,
        loop=0,
        optimize=True,
        disposal=2,
    )

    # 3. Assemble 6-model showcase sheet
    def load_tile(path, title):
        im = Image.open(path).convert("RGBA")
        bg = Image.new("RGBA", im.size, "#121721")
        im = Image.alpha_composite(bg, im).convert("RGB")
        im.thumbnail((420, 310))
        tile = Image.new("RGB", (440, 355), "#121721")
        tile.paste(im, ((440 - im.width) // 2, 38 + (310 - im.height) // 2))
        d = ImageDraw.Draw(tile)
        d.text((16, 8), title, fill="#eef3fa", font=small)
        return tile

    cards = [
        (PREVIEWS / "zomboss_head_rest.png", "僵王博士 · 机甲头部（常态）"),
        (PREVIEWS / "zomboss_head_spit.png", "僵王博士 · 头部张嘴吐球"),
        (PREVIEWS / "zomboss_leg_rest.png", "僵王博士 · 贯通天花板机械腿"),
        (PREVIEWS / "zomboss_rv.png", "僵王博士 · 投掷露营房车"),
        (PREVIEWS / "zomboss_tombstone_warding.png", "护佑墓碑（蓝 · 减伤）"),
        (PREVIEWS / "zomboss_tombstone_healing.png", "愈合墓碑（绿 · 回血）"),
    ]
    sheet = Image.new("RGB", (1340, 1110), "#0a0e15")
    d = ImageDraw.Draw(sheet)
    d.text((24, 14), "万象灾厄 · 僵王博士 GeckoLib 全套精细建模预览 (Blockbench)", fill="#f3d46a", font=font)
    for idx, (p, title) in enumerate(cards):
        sheet.paste(load_tile(p, title), (10 + (idx % 3) * 440, 52 + (idx // 3) * 355))
    # Bottom row: Fury tombstone + Kick strike highlight (preserve aspect ratio!)
    sheet.paste(load_tile(PREVIEWS / "zomboss_tombstone_fury.png", "狂怒墓碑（红 · 增伤）"), (10, 52 + 710))
    kick_hi = snap_kick_banner if 'snap_kick_banner' in locals() else None
    sheet.paste(load_tile(PREVIEWS / "zomboss_leg_kick_strike.png", "僵王博士 · 机械腿爆发前踢 (1.18s)"), (450, 52 + 710))
    sheet.paste(load_tile(PREVIEWS / "zomboss_leg_kick_windup.png", "僵王博士 · 屈膝蓄力 (0.68s)"), (890, 52 + 710))
    sheet.save(PREVIEWS / "zomboss_models_sheet.png")

    # Leave Zomboss Leg selected in Animate mode with kick selected so the user can hit Space/Play immediately!
    select_project("zomboss_leg")
    set_anim("kick", 0.0)
    set_camera([345, 132, -45], [0, 108, -28])
    print("Saved all previews and kick GIF cleanly!")


if __name__ == "__main__":
    main()
