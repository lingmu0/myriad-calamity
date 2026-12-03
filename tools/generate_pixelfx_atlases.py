"""Render the PixelFX strips and their 2x audit sheet. Requires Pillow."""

from math import atan2, cos, hypot, pi, sin, tau
from pathlib import Path
from random import Random

from PIL import Image, ImageColor, ImageDraw, ImageFont


def palette(*hex_colors):
    return tuple(ImageColor.getcolor('#' + color, 'RGBA') for color in hex_colors)


EXPLOSION = palette('FFFEE0', 'FFD844', 'FF7A1C', 'B82622', '382028')
SHOCK = palette('FFFFFF', 'EAECE8', 'BCC2C8', '78808C')
WARNING = palette('FFFFFF', 'DCE0E4', '9EA6B0')
FIRE = palette('FFFCE2', 'FFD942', 'FF7A18', 'C8281C', '54141A')
ICE = palette('FFFFFF', 'CCF6FF', '6ED8FF', '2B92E8', '184C8C')
STEAM = palette('FFFFFF', 'B8F4FF', 'E6EEF4', 'A8BAC8', '6E8090')
ELECTRIC = palette('FFFFFF', 'CCF8FF', '66E8FF', 'FFE866')
RIFT = palette('160B28', '8CF844', '38B828', '9842F5', 'E0B8FF')
SMOKE = palette('F4F6F8', 'CCD2D8', '969FA8', '646C76')
RUNE = palette('FFFFFF', 'DCE4EC', '96A4B4')
WIND = palette('195E5B', '2F8E88', '7CE4D8', 'C4FAF2', 'F4FFFD', 'FFB6D0', 'FFE4EE')
GOLD = palette('FFFEE8', 'FFE678', 'FFAA24', 'D45E10')

BAYER = ((0, 8, 2, 10), (12, 4, 14, 6), (3, 11, 1, 9), (15, 7, 13, 5))


def dither(x, y, coverage):
    return BAYER[y % 4][x % 4] < coverage


def polar(angle, radius, x, y):
    return round(x + cos(angle) * radius), round(y + sin(angle) * radius)


def diamond(draw, x, y, width, height, color):
    draw.polygon(((x - width, y), (x, y - height), (x + width, y), (x, y + height)), color)


def flare(draw, x, y, width, height, rim, core):
    # The narrow rays end in single pixels, with stepped shoulders around the core.
    diamond(draw, x, y, max(1, width // 2), max(1, height // 2), rim)
    draw.line(((x - width, y), (x + width, y)), rim)
    draw.line(((x, y - height), (x, y + height)), rim)
    diamond(draw, x, y, max(1, width // 3), max(1, height // 3), core)


def puff(image, cx, cy, rx, ry, twist, colors, coverage=16):
    pixels = image.load()
    for y in range(max(0, int(cy - ry - 2)), min(image.height, int(cy + ry + 3))):
        for x in range(max(0, int(cx - rx - 2)), min(image.width, int(cx + rx + 3))):
            u, v = (x - cx) / rx, (y - cy) / ry
            angle = atan2(v, u)
            distance = (abs(u) ** 2.7 + abs(v) ** 2.7) ** (1 / 2.7)
            edge = 1 + 0.09 * sin(5 * angle + twist) + 0.06 * cos(8 * angle - twist)
            if distance > edge + 0.14:
                continue
            if not dither(x, y, coverage - (7 if distance > edge - 0.03 else 0)):
                continue

            shade = hypot(u + 0.23, v + 0.33) + 0.08 * sin(3 * angle + twist)
            band = (shade > 0.43) + (shade > 0.79) + (distance > edge or shade > 1.06)
            pixels[x, y] = colors[band]


def explosion(frame):
    image = Image.new('RGBA', (48, 48))
    draw = ImageDraw.Draw(image)
    white, gold, orange, red, soot = EXPLOSION
    center = 23.5

    if frame == 0:
        flare(draw, 23, 24, 11, 13, orange, white)
        diamond(draw, 23, 24, 5, 6, gold)
        diamond(draw, 23, 24, 3, 4, white)
        for direction in (0.68, 2.25, 3.82, 5.35):
            draw.line((polar(direction, 5, 23, 24), polar(direction, 9, 23, 24)), gold)
            draw.point(polar(direction, 12, 23, 24), orange)
        return image

    if frame <= 3:
        radius = (0, 9.4, 13.1, 16.2)[frame]
        pixels = image.load()
        for y in range(48):
            for x in range(48):
                dx, dy = x - center, y - center
                angle = atan2(dy, dx)
                edge = (radius + 1.9 * sin(5 * angle + 0.44 * frame)
                        + 1.15 * cos(8 * angle - 0.7) + 0.7 * sin(17 * angle))
                distance = hypot(dx, dy)
                if distance > edge + 1.0:
                    continue
                if distance > edge:
                    if dither(x, y, 6):
                        pixels[x, y] = soot
                    continue
                core = hypot(dx + 1.5, dy + 2.3) + 1.9 * cos(4 * angle + frame * 0.55)
                if core < (0.64 - frame * 0.068) * edge:
                    color = white
                elif core < edge * 0.72:
                    color = gold
                elif distance < edge - 1.8 + 1.1 * sin(7 * angle - frame):
                    color = orange
                else:
                    color = red
                pixels[x, y] = color
    else:
        rng = Random(441)
        for index in range(11):
            angle = tau * index / 11 + rng.uniform(-0.13, 0.13)
            drift = rng.uniform(-1.1, 1.1)
            size = rng.uniform(4.1, 6.7)
            lifetime = rng.randint(8, 12)
            if frame > lifetime:
                continue
            radius = min(20.5, 10.3 + 1.18 * frame) + drift
            x = center + cos(angle) * radius
            y = center + sin(angle) * radius - (frame - 4) * 0.24
            size *= 1 - max(0, frame - 5) * 0.095
            if frame < 6:
                colors = (gold, orange, red, soot) if index % 3 else (orange, red, soot, soot)
            elif frame < 8 and index % 3 != 1:
                colors = (orange, red, soot, soot)
            else:
                colors = (red, soot, soot, soot)
            puff(image, x, y, size, size * 0.9, index + frame * 0.52, colors,
                 max(4, 16 - (frame - 6) * 2) if frame >= 7 else 16)

    sparks = Image.new('RGBA', image.size)
    draw = ImageDraw.Draw(sparks)
    rng = Random(389)
    for index in range(29):
        angle = rng.uniform(0, tau)
        speed = rng.uniform(0.8, 2.1)
        start = rng.uniform(2, 10)
        lifetime = rng.randint(4, 12)
        if frame > lifetime:
            continue
        radius = start + frame * speed + (3 if frame <= 3 else 0)
        spark_y = center - max(0, frame - 3) * 0.45
        x, y = polar(angle, radius, center, spark_y)
        if frame < 7 or index % 4 == frame % 4:
            tail = polar(angle, radius - (3 if frame < 5 else 1), center, spark_y)
            draw.line((tail, (x, y)), red if frame > 7 else orange)
            draw.point((x, y), orange if frame > 6 else gold if index % 3 else white)
    if frame <= 3:
        return Image.alpha_composite(sparks, image)
    return Image.alpha_composite(image, sparks)


def shockwave(frame, colors, gilded=False):
    image = Image.new('RGBA', (64, 64))
    pixels = image.load()
    draw = ImageDraw.Draw(image)
    center = 31.5
    radius = (7.8, 11.5, 15.0, 18.1, 21.0, 23.4, 25.5, 27.1, 28.3, 29.0)[frame]
    thickness = (3.1, 4.3, 4.6, 4.1, 3.6, 3.2, 2.7, 2.2, 1.8, 1.5)[frame]
    for y in range(64):
        for x in range(64):
            dx, dy = x - center, y - center
            angle = atan2(dy, dx)
            tooth = max(0, 1 - abs((angle * (15 if gilded else 19) / tau + 0.08 * frame) % 1
                                   - 0.42) * 5)
            edge = (radius + 0.95 * sin(7 * angle + frame * 0.31)
                    + 0.60 * cos(13 * angle - 0.3) + (2.8 if gilded else 1.8) * tooth)
            depth = edge - hypot(dx, dy)
            if depth < 0 or depth > thickness + 2.6:
                continue

            gap = sin(9 * angle + 0.28 * frame) + 0.42 * cos(17 * angle - 0.39 * frame)
            if frame >= 6 and gap > 1.09 - 0.19 * (frame - 6):
                if depth < thickness or not dither(x, y, 3):
                    continue
            if depth < thickness * 0.46:
                band = 0 if frame < 8 or gap < 0.15 else 1
            elif depth < thickness * 0.81:
                band = 1
            elif depth < thickness and dither(x, y, 16 if frame < 6 else 10):
                band = 2
            elif depth >= thickness and dither(x, y, 9 - frame * 0.64):
                band = 3
            else:
                continue
            pixels[x, y] = colors[band]

    rng = Random(1753 if gilded else 63)
    ray_count = 18 if gilded else 24
    for index in range(ray_count):
        angle = tau * index / ray_count + rng.uniform(-0.08, 0.08)
        reach = rng.uniform(2.0, 7.5)
        lifetime = rng.randint(6, 10)
        if frame > lifetime:
            continue
        if gilded and frame < 6 and index % 2 == 0:
            points = [polar(angle, radius - 2, center, center),
                      polar(angle - 0.048, radius + 1.3, center, center),
                      polar(angle + 0.055, radius + 2.6, center, center),
                      polar(angle + 0.017, radius + reach, center, center)]
            draw.line(points, colors[1 if index % 3 else 0])
        offset = radius + reach + 1.4 if frame < 5 else radius - reach - 1
        tip = polar(angle + 0.011 * frame, offset, center, center)
        if frame <= 5 and index % 3 != 2:
            draw.line((polar(angle, offset - 2.0, center, center), tip), colors[2])
        draw.point(tip, colors[1 if gilded and frame < 7 else 2 if frame < 7 else 3])
    return image


def warning_ring(frame):
    image = Image.new('RGBA', (64, 64))
    pixels = image.load()
    draw = ImageDraw.Draw(image)
    white, silver, gray = WARNING
    phase = tau * frame / 8
    for y in range(64):
        for x in range(64):
            dx, dy = x - 31.5, y - 31.5
            r = hypot(dx, dy)
            angle = atan2(dy, dx)
            slot = (angle * 12 / tau - frame / 8) % 1
            if 26.8 <= r <= 29.0 and 0.09 <= slot < 0.71:
                pixels[x, y] = white if r > 27.7 and slot < 0.58 else silver
            elif 28.2 <= r <= 29.7 and 0.76 <= slot < 0.87:
                pixels[x, y] = gray
            elif 20.0 + 0.55 * cos(phase) <= r < 21.4 + 0.55 * cos(phase):
                if dither(x, y, 7) and (angle * 8 / tau + frame / 8) % 1 < 0.78:
                    pixels[x, y] = gray

    reach = round(20.5 - 2.5 * cos(phase))
    for angle in (0, pi / 2, pi, 3 * pi / 2):
        forward = (round(cos(angle)), round(sin(angle)))
        across = (-forward[1], forward[0])
        cx, cy = polar(angle, reach, 31.5, 31.5)

        def point(depth, side):
            return (cx + forward[0] * depth + across[0] * side,
                    cy + forward[1] * depth + across[1] * side)

        draw.polygon([point(5, -5), point(0, 0), point(5, 5), point(7, 5),
                      point(2, 0), point(7, -5)], white)
        draw.line((point(5, -5), point(7, -5)), silver)
        draw.line((point(5, 5), point(7, 5)), silver)
        draw.line((point(11 - reach, 0), point(13 - reach, 0)), gray)
    return image


def fire_burst(frame):
    image = Image.new('RGBA', (32, 32))
    draw = ImageDraw.Draw(image)
    white, gold, orange, red, coal = FIRE
    scale = (0.39, 0.73, 0.98, 1.07, 0.95, 0.78, 0.56, 0.35)[frame]
    lift = (0, 0, 1, 1, 2, 3, 5, 8)[frame]
    # Each tongue has a bent tip, a shoulder, and a narrower root.
    tongues = (
        (-7, 1, -12, -7, -11, -13, -4, -8, 0, -2),
        (3, 3, 11, -5, 13, -13, 6, -9, 0, -3),
        (-4, 3, -8, -10, -2, -20, -1, -11, 3, -4),
        (1, 4, 6, -8, 9, -17, 2, -14, -1, -6),
    )
    for index, points in enumerate(tongues):
        if frame >= 6 and index % 2 != frame % 2:
            continue
        for shrink, offset, color in ((1, 0, coal if frame > 4 else red),
                                      (0.83, 1, red if frame > 4 else orange),
                                      (0.61, 2, orange if frame > 4 else gold),
                                      (0.34, 3, gold if frame > 3 else white)):
            if frame >= 6 and shrink < 0.6:
                continue
            flame = [(round(15 + (x * shrink + sin(frame * 1.25 + index + y * 0.12)
                                  * max(0, -y) * 0.13) * scale + (index - 1.5) * max(0, frame - 4)),
                      round(24 - lift + (y * shrink + offset) * scale))
                     for x, y in zip(points[::2], points[1::2])]
            draw.polygon(flame, color)

    if frame < 5:
        flare(draw, 15, 23 - lift, 2 + frame // 2, 3 + frame // 2, gold, white)

    rng = Random(603)
    for index in range(19):
        x = rng.uniform(5, 26)
        y = rng.uniform(12, 23)
        speed = rng.uniform(0.8, 2.5)
        launch = rng.randint(0, 4)
        age = frame - launch
        if not 0 <= age <= 5:
            continue
        x = round(15 + (x - 15) * (0.38 + age * 0.15) + 1.7 * sin(age * 0.67 + index))
        y = round(y - age * speed)
        if age < 3 and index % 3 == 0:
            draw.line(((x - 1, y + 2), (x, y)), orange)
        draw.point((x, y), gold if age < 4 else red)
    return image


def snowflake(draw, x, y, size, angle):
    white, frost, cyan, _, _ = ICE
    for arm in range(6):
        direction = angle + arm * tau / 6
        tip = polar(direction, size, x, y)
        joint = polar(direction, size - 1.7, x, y)
        draw.line(((x, y), tip), frost)
        for side in (-1, 1):
            draw.line((joint, polar(direction + side * 1.25, 2, *joint)), cyan)
        draw.point(tip, white)
    diamond(draw, x, y, 1, 1, white)


def ice_shatter(frame):
    image = Image.new('RGBA', (32, 32))
    draw = ImageDraw.Draw(image)
    white, frost, cyan, blue, indigo = ICE
    rng = Random(880)
    for index in range(12):
        direction = tau * index / 12 + rng.uniform(-0.19, 0.19)
        speed = rng.uniform(0.69, 1.63)
        length = rng.uniform(3.4, 7.5)
        lifetime = rng.randint(4, 8)
        if frame > lifetime:
            continue
        reach = 1.7 + frame * speed + length * 0.45
        fall = max(0, frame - 3) * 0.48
        if frame <= 4:
            half_length = length * (0.49 + frame * 0.055)
            shoulder = 1.4 if index % 3 else 2.4
        else:
            half_length = max(0.85, length * (0.91 - frame * 0.104))
            shoulder = 0.85 if frame > 5 else 1.2
        x, y = polar(direction, reach, 15.5, 15.5 + fall)
        if frame >= 3 and index in (1, 6, 9) and frame <= 6:
            snowflake(draw, x, y, 4 if frame < 5 else 3.2, direction + frame * 0.17)
            continue
        tilt = direction + 0.18 * frame * (-1 if index % 2 else 1)
        tip = polar(tilt, half_length + 1, x, y)
        tail = polar(tilt + pi, half_length, x, y)
        left = polar(tilt - pi / 2, shoulder, x, y)
        right = polar(tilt + pi / 2, shoulder, x, y)
        draw.polygon((tip, left, tail, right), indigo if frame < 5 else blue)
        draw.polygon((tip, left, (x, y), tail), cyan if index % 3 else frost)
        draw.line((tip, (x, y)), white if frame < 5 else frost)
        draw.point(polar(direction, reach + 3, 15.5, 15.5 + fall), cyan)

    if frame <= 2:
        flare(draw, 15, 16, 4 + frame, 5 + frame, cyan, white)
        if frame == 2:
            snowflake(draw, 16, 15, 5.4, -pi / 2)
    return image


def steam_clash(frame):
    image = Image.new('RGBA', (32, 32))
    draw = ImageDraw.Draw(image)
    white, cyan, light, mid, shadow = STEAM
    for index, (angle, offset) in enumerate(((2.76, 1), (0.20, 0), (3.78, 2), (5.29, 1), (4.63, 0))):
        age = frame - offset
        if age < 0 or age == 0 and index > 1:
            continue
        reach = 3.0 + 1.45 * age + (index % 2) * 2
        x, y = polar(angle, reach, 15.5, 16.0 - max(0, age - 2) * 0.55)
        size = (2.8, 4.0, 4.8, 5.4, 5.1, 4.6, 3.7, 2.6)[age]
        puff(image, x, y, size, size * 0.85, angle + frame * 0.52,
             (light if age < 5 else mid, light, mid, shadow), max(5, 16 - max(0, frame - 4) * 3))
    if frame < 5:
        sx = (3, 12, 11, 7, 3)[frame]
        sy = (4, 13, 10, 6, 3)[frame]
        flare(draw, 15, 16, sx, sy, cyan, white)
        if frame in (1, 2):
            for angle in (0.68, 2.52, 3.95, 5.46):
                draw.line((polar(angle, 3, 15, 16), polar(angle, 9, 15, 16)), cyan)
    rng = Random(148)
    for index in range(17):
        angle = rng.uniform(0, tau)
        start = rng.uniform(3, 7)
        speed = rng.uniform(0.8, 2.4)
        lifetime = rng.randint(4, 8)
        if frame > lifetime:
            continue
        tip = polar(angle, start + frame * speed, 15.5, 15.5 - frame * 0.35)
        if frame < 5 and index % 5 == 0:
            flare(draw, *tip, 2, 2, cyan, white)
        else:
            draw.point(tip, cyan if frame < 6 else mid)
    return image


def electric_spark(frame):
    image = Image.new('RGBA', (32, 32))
    draw = ImageDraw.Draw(image)
    white, frost, cyan, yellow = ELECTRIC
    rng = Random(220)
    center = (15, 15)
    for index in range(7):
        angle = (index * tau / 7 + rng.uniform(-0.24, 0.24))
        reach = (0.38, 0.74, 1, 1.04, 0.97, 0.93, 0.83, 0.75)[frame] * rng.uniform(10, 16)
        jitter = rng.uniform(1.65, 2.8)
        if frame >= 4 and (index + frame) % 4 == 0:
            continue
        stops = [center]
        for step in range(1, 5):
            px, py = polar(angle, reach * step / 4, *center)
            offset = sin(frame * 1.7 + index + step * 2.6) * jitter
            stops.append(polar(angle + pi / 2, offset, px, py))
        first = (0, 0, 0, 0, 1, 2, 2, 3)[frame]
        draw.line(stops[first:], cyan, width=2 if frame in (1, 2, 3) and index % 2 == 0 else 1)
        draw.line(stops[first:4], white if frame < 4 else frost)
        if 1 <= frame <= 5:
            fork_angle = angle + (1.1 if index % 2 else -0.94)
            elbow = polar(fork_angle, 3 + index % 2, *stops[2])
            tip = polar(angle + (0.45 if index % 2 else -0.55), 2, *elbow)
            draw.line((stops[2], elbow, tip), frost if index % 3 == 0 else cyan)
        if (frame + index) % 3 == 1:
            flare(draw, *stops[4], 1 + (index % 2), 2, yellow, white)
        else:
            draw.point(polar(angle, 2, *stops[4]), yellow if index % 2 else cyan)
    if frame < 5:
        flare(draw, *center, (2, 4, 5, 4, 2)[frame], (3, 5, 6, 4, 2)[frame], cyan, white)
    return image


def portal_rift(frame):
    image = Image.new('RGBA', (48, 48))
    pixels = image.load()
    draw = ImageDraw.Draw(image)
    void, lime, green, violet, lilac = RIFT
    phase = tau * frame / 10
    radius = (10.4, 12.8, 15.0, 17.0, 18.0, 18.4, 17.8, 16.6, 14.3, 11.8)[frame]
    curl_limit = 4.4 + radius * 0.34
    for y in range(48):
        for x in range(48):
            dx, dy = x - 23.5, y - 23.5
            u = 0.94 * dx - 0.342 * dy
            v = (0.342 * dx + 0.94 * dy) / 0.76
            distance = hypot(u, v)
            angle = atan2(v, u)
            edge = radius + 1.8 * sin(4 * angle + phase) + 1.15 * sin(9 * angle - phase)
            depth = edge - distance
            band = sin(3 * angle - 1.3 * phase + 0.84 * depth)
            sliver = sin(7 * angle + phase - depth * 0.55)
            if depth < -2.1:
                continue
            if depth < 0:
                if sliver > 0.15 and dither(x, y, 6 + depth * 2.2):
                    pixels[x, y] = green if band > 0 else violet
            elif depth < 1.8:
                pixels[x, y] = lime if band > 0.23 else lilac if sliver > 0.2 else violet
            elif depth < 4.4 + 0.8 * cos(5 * angle - phase):
                pixels[x, y] = green if band > 0 else violet if sliver > -0.5 else void
            else:
                # Two tapered ribbons curl away from the rim and into the dark throat.
                sweep = angle - phase - 0.29 * (depth - 4.4)
                curl = abs((sweep + pi / 2) % pi - pi / 2)
                curl_width = 0.04 + 0.25 * (curl_limit - depth) / (curl_limit - 4.4)
                color = void
                if curl < curl_width:
                    if depth < 5.7 and curl < curl_width * 0.5:
                        color = lime if cos(sweep) > 0 else lilac
                    else:
                        color = green if cos(sweep) > 0 else violet
                pixels[x, y] = color

    rng = Random(711)
    for index in range(15):
        angle = tau * index / 15 + phase * 0.38 + rng.uniform(-0.22, 0.22)
        reach = rng.uniform(2, 7)
        color = lime if index % 2 else lilac
        x, y = polar(angle, radius + reach, 23.5, 23.5)
        if (frame + index) % 5 == 0:
            elbow = polar(angle + 1.9, 2.6, x, y)
            draw.line((polar(angle, radius - 1, 23.5, 23.5), elbow, (x, y)), color)
            draw.point(polar(angle, 2.8, x, y), color)
        elif (frame + index) % 3:
            draw.point((x, y), green if index % 2 else violet)
    return image


def smoke_puff(frame):
    image = Image.new('RGBA', (32, 32))
    light, silver, mid, shadow = SMOKE
    lobes = ((0.33, 0.5, 0.86), (4.74, 0.2, 1.06), (2.98, 0.8, 0.89), (5.99, 0.8, 0.74))
    radius = (3.1, 4.7, 6.0, 6.9, 7.2, 6.4, 4.2, 2.6)[frame]
    for index, (angle, offset, size) in enumerate(lobes):
        distance = 1.0 + frame * (0.75 + offset)
        x, y = polar(angle, distance, 15, 19 - frame * 0.75)
        colors = (light, silver, mid, shadow) if frame < 6 else (silver, mid, shadow, shadow)
        puff(image, x, y, radius * size, radius * size * 0.82, index * 1.76 + frame * 0.48,
             colors, (16, 16, 16, 16, 16, 12, 8, 4)[frame])

    rng = Random(192)
    draw = ImageDraw.Draw(image)
    for index in range(11):
        angle = rng.uniform(0, tau)
        speed = rng.uniform(0.9, 2.04)
        start = rng.uniform(3, 7)
        if frame >= 3 and (frame + index) % 4:
            point = polar(angle, start + frame * speed, 15, 18 - frame * 0.7)
            draw.point(point, mid if frame < 6 else shadow)
    return image


GLYPHS = (
    ('..#..', '.#.#.', '#...#', '.#.#.', '..#..', '.###.', '..#..'),
    ('#...#', '.#.#.', '..#..', '..#..', '.###.', '#.#.#', '..#..'),
    ('..#..', '.###.', '#.#.#', '..#..', '..#..', '.#.#.', '#...#'),
)


def tombstone_rune(frame):
    image = Image.new('RGBA', (32, 32))
    pixels = image.load()
    draw = ImageDraw.Draw(image)
    white, silver, gray = RUNE
    phase = tau * frame / 8
    for y in range(24, 31):
        for x in range(4, 28):
            edge = abs(x - 15.5) / (9 + 1.2 * sin(phase)) + abs(y - 27) / 3.0
            if edge <= 1 and dither(x, y, 13 - 7 * edge):
                pixels[x, y] = gray
    flare(draw, 15, 27, 7 + round(1.3 * sin(phase)), 2, silver, white)

    for index, glyph in enumerate(GLYPHS):
        age = (frame + (0, 3, 6)[index]) % 8
        x = (13, 6, 21)[index] + round(sin(phase + index * 2.0))
        y = 20 - age * 3
        for dy, row in enumerate(glyph):
            for dx, cell in enumerate(row):
                if cell == '#' and 0 <= y + dy < 32:
                    if age < 6 or dither(x + dx, y + dy, 8 if age == 6 else 4):
                        pixels[x + dx, y + dy] = gray if age >= 6 else silver if age == 0 else white
        if 1 <= age <= 5:
            draw.point((x + 5, y + 4), gray)

    for index, x in enumerate((4, 11, 19, 27, 29)):
        age = (frame + 3 * index) % 8
        y = 26 - age * 3
        if age in (2, 3, 5):
            diamond(draw, x, y, 1, 1, silver)
            draw.point((x, y), white)
        else:
            draw.point((x, y), gray)
    return image


def wrapped_line(draw, points, color):
    # Draw neighboring copies so a stroke crosses either edge as one continuous line.
    for shift in (-64, 0, 64):
        draw.line([(x + shift, y) for x, y in points], color)


def wind_center(x, phase, layer):
    base, amplitude, _, offset = layer
    angle = tau * (x % 64) / 64 - phase + offset
    return base + amplitude * sin(angle) + 2.8 * sin(2 * angle + 0.8) + 1.1 * cos(3 * angle - 1.6)


def tornado_band(frame):
    image = Image.new('RGBA', (64, 64))
    pixels = image.load()
    draw = ImageDraw.Draw(image)
    deep, teal, jade, seafoam, white, pink, blush = WIND
    phase = tau * frame / 8
    layers = ((14, 6.8, 4.5, 0.9), (34, 8.7, 7.3, -0.25), (49, 5.6, 4.0, -1.27))

    for index, layer in enumerate(layers):
        for x in range(64):
            angle = tau * x / 64 - phase
            center = wind_center(x, phase, layer)
            width = layer[2] + 1.7 * sin(2 * angle + index) + 1.2 * cos(3 * angle - index)
            for y in range(max(2, round(center - width - 2)), min(62, round(center + width + 3))):
                edge = width - abs(y - center) + 0.65 * sin(7 * angle + y * 0.49)
                if edge < -1.8:
                    continue
                if edge < 1.3 and not dither(x, y, 9 + 4 * edge):
                    continue
                if not dither(x, y, min(y - 1, 62 - y) * 2):
                    continue
                lanes = y - center + 1.2 * sin(5 * angle + index)
                if lanes > width * 0.45:
                    color = deep
                elif lanes > -0.3 * width:
                    color = teal
                elif edge > 1.15 and sin(3 * angle + 0.35 * y) > -0.42:
                    color = seafoam if index == 1 and lanes < -0.37 * width else jade
                else:
                    color = teal
                pixels[x, y] = color

    rng = Random(932)
    for index in range(14):
        anchor = rng.randrange(64)
        reach = rng.randint(4, 13)
        offset = rng.randint(-5, 5)
        x = (anchor + frame * (8 if index % 3 else 16)) % 64
        y = round(wind_center(x, phase, layers[index % 3]) + offset)
        rise = max(1, reach // 4)
        points = ((x - 1, y + 1), (x + reach // 3, y), (x + 2 * reach // 3, y - rise),
                  (x + reach, y - rise - 1))
        wrapped_line(draw, points, seafoam if index % 3 == 0 else white)
        if index % 3 != 0:
            wrapped_line(draw, ((x + 1, y + 2), (x + reach // 2, y + 1),
                                (x + reach - 2, y - rise)), jade)
        tip_y = y - rise - 1
        if 0 <= tip_y < 64:
            pixels[(x + reach + 2) % 64, tip_y] = seafoam

    for index in range(20):
        x = (rng.randrange(64) + frame * (8 if index % 2 else 16)) % 64
        altitude = rng.randrange(7, 58)
        y = round(altitude + 4.8 * sin(phase + index * 1.19))
        if index % 4 == 0:
            direction = 1 if (frame + index) % 4 < 2 else -1
            wrapped_line(draw, ((x, y), (x + 1, y + direction), (x + 2, y + direction)), pink)
            pixels[(x + 1) % 64, y] = blush
        else:
            pixels[x, y] = seafoam if index % 3 == 0 else jade
    return image


def flame_tip(x, anchor, reach, left, right):
    offset = (x - anchor + 32) % 64 - 32
    slope = max(-offset / left, offset / right)
    return reach * max(0, 1 - slope)


def gold_wave_wall(frame):
    image = Image.new('RGBA', (64, 32))
    pixels = image.load()
    draw = ImageDraw.Draw(image)
    white, gold, amber, bronze = GOLD
    phase = tau * frame / 8
    tips = ((2, 5.2, 2, 4), (11, 8.0, 3, 6), (19, 4.8, 2, 4), (29, 8.3, 2, 7),
            (37, 5.4, 3, 4), (45, 6.3, 2, 7), (56, 7.5, 3, 5), (61, 4.4, 2, 4))
    for x in range(64):
        slide = (x - frame * 8) % 64
        angle = tau * slide / 64
        ridge = 9.9 + 1.15 * sin(3 * angle) + 0.8 * cos(5 * angle + phase)
        height = max(flame_tip(slide, *tip) for tip in tips)
        top = max(1, round(ridge - height))
        for y in range(top, 32):
            if y < 9 and y == top and (slide + y) % 4 == 0 and height < 3.0:
                continue
            # Diagonal folded planes continue into the lower wall below the bright ridge.
            striation = (x - frame * 8 + (y - 10) * 2) % 16
            roll = 1.3 * sin(6 * angle + 0.34 * y) + 1.1 * sin(3 * angle - phase)
            if y < ridge + 2.9 and (y > top or height > 3.1):
                color = white if striation < 11 or height > 3.4 else gold
            elif y < 16.0 + roll + (2.0 if striation < 5 else 0):
                color = gold if striation < 13 else amber
            elif y < 22.5 + roll * 1.5 + (3.5 if striation < 6 else 0):
                color = amber
            else:
                color = bronze
            coverage = 16 - max(0, y - 24) * 2.15 + roll + (2 if striation < 6 else -1)
            if y < 24 or dither(x, y, coverage):
                pixels[x, y] = color

    rng = Random(532)
    for index in range(8):
        x = (index * 8 + rng.randrange(5) + frame * 8) % 64
        y = 12 + rng.randrange(4)
        if index % 2 == 0:
            wrapped_line(draw, ((x - 1, y - 4), (x + 3, y - 2), (x, y + 2)), white)
            wrapped_line(draw, ((x + 3, y - 3), (x + 5, y - 2), (x + 3, y)), gold)
        spark_y = 1 + (index + frame * 2) % 7
        spark_x = (x + 4) % 64
        if pixels[spark_x, spark_y][3] == 0:
            pixels[spark_x, spark_y] = white if index % 3 == 0 else gold
            if index % 2 == 0 and spark_y > 2:
                wrapped_line(draw, ((spark_x - 2, spark_y + 2), (spark_x, spark_y)), amber)
    return image


ATLASES = (
    ('px_explosion.png', 48, 48, 12, explosion),
    ('px_shockwave_ring.png', 64, 64, 10, lambda frame: shockwave(frame, SHOCK)),
    ('px_warning_ring.png', 64, 64, 8, warning_ring),
    ('px_fire_burst.png', 32, 32, 8, fire_burst),
    ('px_ice_shatter.png', 32, 32, 8, ice_shatter),
    ('px_steam_clash.png', 32, 32, 8, steam_clash),
    ('px_electric_spark.png', 32, 32, 8, electric_spark),
    ('px_portal_rift.png', 48, 48, 10, portal_rift),
    ('px_smoke_puff.png', 32, 32, 8, smoke_puff),
    ('px_tombstone_rune.png', 32, 32, 8, tombstone_rune),
    ('px_tornado_band.png', 64, 64, 8, tornado_band),
    ('px_gold_shockwave.png', 64, 64, 10, lambda frame: shockwave(frame, GOLD, gilded=True)),
    ('px_gold_wave_wall.png', 64, 32, 8, gold_wave_wall),
)


def make_strip(frame_width, frame_height, count, render):
    strip = Image.new('RGBA', (frame_width * count, frame_height))
    for index in range(count):
        frame = render(index)
        if frame.mode != 'RGBA' or frame.size != (frame_width, frame_height):
            raise ValueError(f'Unexpected frame format from {render.__name__} at index {index}')
        strip.paste(frame, (index * frame_width, 0))
    return strip


def make_contact_sheet(strips):
    label_width = 146
    gutter = 8
    width = label_width + max(strip.width for strip in strips) + gutter
    height = gutter + sum(strip.height + gutter for strip in strips)
    sheet = Image.new('RGB', (width, height), '#161A22')
    draw = ImageDraw.Draw(sheet)
    font = ImageFont.load_default()
    for y in range(0, height, 4):
        for x in range(0, width, 4):
            if (x // 4 + y // 4) % 2:
                draw.rectangle((x, y, x + 3, y + 3), '#1E2430')
    y = gutter
    for (name, frame_width, frame_height, count, _), strip in zip(ATLASES, strips):
        draw.rectangle((5, y, label_width - 6, y + frame_height - 1), '#161A22')
        draw.text((10, y + frame_height // 2 - 11), name, '#F4F6FA', font=font)
        draw.text((10, y + frame_height // 2 + 1), f'{frame_width}x{frame_height}  /  {count} frames',
                  '#B1BED0', font=font)
        sheet.paste(strip, (label_width, y), strip.getchannel('A'))
        for index in range(count + 1):
            x = label_width + index * frame_width
            draw.line(((x, y + frame_height + 1), (x, y + frame_height + 3)), '#596779')
        y += frame_height + gutter
    return sheet.resize((width * 2, height * 2), Image.Resampling.NEAREST)


def verify_strip(path, expected, frame_width, frame_height, count):
    with Image.open(path) as strip:
        if strip.format != 'PNG' or strip.mode != 'RGBA' or strip.size != (frame_width * count, frame_height):
            raise ValueError(f'Unexpected strip format or dimensions in {path}')
        if strip.tobytes() != expected.tobytes():
            raise ValueError(f'Saved pixels differ from generated pixels in {path}')
        seen_frames = set()
        for index in range(count):
            x = index * frame_width
            frame = strip.crop((x, 0, x + frame_width, frame_height))
            alpha = set(frame.getchannel('A').getdata())
            if alpha != {0, 255}:
                raise ValueError(f'Frame {index} in {path} needs both transparent and opaque pixels only')
            seen_frames.add(frame.tobytes())
        if len(seen_frames) != count:
            raise ValueError(f'Duplicate frames in {path}')


def main():
    root = Path(__file__).resolve().parents[1]
    sibling = root.with_name('myriad_calamity-1201')
    asset_path = Path('src/main/resources/assets/myriad_calamity/textures/effect/pixelfx')
    if not (sibling / 'src/main/resources').is_dir():
        raise FileNotFoundError(f'Expected the 1.20.1 repository at {sibling}')

    strips = [make_strip(width, height, count, render) for _, width, height, count, render in ATLASES]
    for output in (root / asset_path, sibling / asset_path):
        output.mkdir(parents=True, exist_ok=True)
        for (name, width, height, count, _), strip in zip(ATLASES, strips):
            path = output / name
            strip.save(path)
            verify_strip(path, strip, width, height, count)
        print(f'Verified {len(strips)} RGBA strips in {output}')

    preview = root / 'modeling/previews/pixelfx_sheet.png'
    preview.parent.mkdir(parents=True, exist_ok=True)
    make_contact_sheet(strips).save(preview)
    print(f'Saved labeled 2x contact sheet to {preview}')


if __name__ == '__main__':
    main()
