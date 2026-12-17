"""Pixel fighters viewed from directly above, with a fixed world pivot."""
from __future__ import annotations

import math
from functools import lru_cache

import pygame

FRAMES = 12
INK = (29, 29, 37)
STEEL = (189, 202, 200)
LIGHT = (247, 235, 192)
LEATHER = (117, 76, 52)
COLORS = {
    "gladiator": ((25, 82, 87), (67, 176, 159), (241, 181, 76)),
    "swordsman": ((109, 43, 49), (204, 77, 65), (246, 155, 92)),
    "spearman": ((66, 47, 109), (142, 105, 187), (205, 178, 229)),
    "brute": ((98, 55, 37), (172, 102, 54), (230, 156, 65)),
}

# Contact and follow-through. Kick extension starts immediately to match
# the simulation, which resolves contact when the action is accepted.
THRUST = (11, 13, 13, 10, 8, 6, 3, 1, 0, -1, 0, 0)
KICK = (15, 20, 20, 17, 13, 9, 5, 1, -2, -2, 0, 0)


def point(p):
    return tuple(map(round, p))


def line(surface, color, a, b, width):
    pygame.draw.line(surface, color, point(a), point(b), width)


def poly(surface, color, *vertices):
    pygame.draw.polygon(surface, color, [point(vertex) for vertex in vertices])


def disk(surface, color, p, radius):
    pygame.draw.circle(surface, color, point(p), radius)


def limb(surface, a, b, color, width):
    line(surface, INK, a, b, width + 3)
    disk(surface, INK, b, width // 2 + 2)
    line(surface, color, a, b, width)
    disk(surface, color, b, width // 2)


def gear(surface, kind, hand, pose, frame, gold):
    x, y = hand
    if kind in ("gladiator", "spearman"):
        tip = (x + (1 if pose == "walk" else 0), max(4, y - (23 if kind == "spearman" else 18)))
        butt = (x - 2, y + 14)
        limb(surface, butt, tip, LEATHER, 2)
        tx, ty = tip
        poly(surface, INK, (tx, ty - 5), (tx + 5, ty + 5), (tx, ty + 9), (tx - 5, ty + 5))
        poly(surface, STEEL, (tx, ty - 3), (tx + 3, ty + 5), (tx, ty + 7), (tx - 3, ty + 5))
        line(surface, LIGHT, (tx, ty), (tx, ty + 5), 1)
        if kind == "spearman":
            poly(surface, gold, (tx + 1, ty + 9), (tx + 10, ty + 12), (tx + 1, ty + 17))
        return

    if kind == "swordsman":
        sweep = (-16, -14, -9, -2, 5, 11, 13, 11, 7, 5, 4, 4)
        lateral = sweep[frame] if pose == "attack" else (10 if pose == "windup" else 5)
        tip = (x + lateral, y - 17)
        limb(surface, hand, tip, STEEL, 5)
        line(surface, LIGHT, (x, y - 4), tip, 2)
        line(surface, INK, (x - 5, y), (x + 5, y), 5)
        line(surface, gold, (x - 4, y), (x + 4, y), 2)
        return

    head = (x + 2, max(6, y - 14))
    limb(surface, hand, head, LEATHER, 4)
    hx, hy = head
    poly(surface, INK, (hx-10, hy-6), (hx+7, hy-6), (hx+9, hy+4), (hx+5, hy+8), (hx-9, hy+6))
    poly(surface, (110, 120, 123), (hx-8, hy-4), (hx+5, hy-4), (hx+7, hy+3), (hx+4, hy+6), (hx-7, hy+4))
    line(surface, STEEL, (hx-6, hy-3), (hx+5, hy-3), 2)
    line(surface, gold, (hx+4, hy-3), (hx+5, hy+4), 2)


@lru_cache(maxsize=512)
def build_sprite(kind: str, pose: str, frame: int) -> pygame.Surface:
    """Draw a 128px sprite on a 64px pixel grid with a stable center pivot."""
    shade, cloth, gold = COLORS[kind]
    surface = pygame.Surface((64, 64), pygame.SRCALPHA)
    frame %= FRAMES
    phase = frame * math.tau / FRAMES
    stride = round(math.sin(phase) * 7) if pose == "walk" else 0
    breath = round(math.sin(phase)) if pose == "idle" else 0
    thrust = THRUST[frame] if pose in ("spear", "attack") else 0
    kick = KICK[frame] if pose == "kick" else 0
    recoil = pose in ("knockback", "stunned")
    hit = (2, 4, 5, 5, 4, 4, 3, 2, 2, 1, 0, 0)[frame] if pose == "hit" else 0
    charge = frame * 0.4 if pose == "windup" else 0
    if pose == "windup" and kind == "brute":
        charge *= 1.45
    wide = {"gladiator": 11, "swordsman": 10, "spearman": 8, "brute": 14}[kind]
    x = 32 + (round(math.sin(phase) * 2) if recoil or pose == "walk" else 0)
    y = 33 + breath + round(charge - thrust * .33 - max(kick, 0) * .16) + (4 if recoil else 0) + hit

    spread = 5 if recoil else hit // 2
    left_foot = (x - 8 - spread, 46 - stride + spread)
    # Draw the planted leg first. The raised boot passes over the chest at contact.
    right_foot = (x + 7 + spread, 46 + stride - kick + spread)
    limb(surface, (x - 5, y + 4), left_foot, LEATHER, 6 if kind == "brute" else 4)
    line(surface, gold, (left_foot[0] - 2, left_foot[1]), (left_foot[0] + 2, left_foot[1]), 2)
    if kick < 6:
        limb(surface, (x + 5, y + 4), right_foot, LEATHER, 6 if kind == "brute" else 4)

    hem = x + round(math.sin(phase) * (3 if stride else 1))
    if kind == "swordsman":
        poly(surface, INK, (x-9,y-4), (x+7,y-2), (hem+13,y+15), (hem-11,y+17))
        poly(surface, cloth, (x-7,y), (x+5,y), (hem+9,y+13), (hem-8,y+15))
        line(surface, gold, (hem-8,y+14), (hem+8,y+12), 2)
    elif kind == "spearman":
        poly(surface, INK, (x-4,y), (x+7,y), (hem+6,y+19), (hem-4,y+16))
        poly(surface, cloth, (x-2,y+1), (x+5,y+2), (hem+4,y+16), (hem-2,y+14))

    guard = pose == "shield"
    guard_shift = round(math.sin(phase) * 1.5) if guard else 0
    left = (x - wide - (0 if guard else 5), y - (12 + guard_shift if guard else 1) + stride * .4)
    right = (x + wide + (6 if recoil else 3), max(14, y - thrust * .6 + charge - stride * .45))
    if kind == "swordsman" and pose == "attack":
        right = (right[0] - frame * 1.4, right[1])
    for side, hand in ((-1, left), (1, right)):
        shoulder = (x + side * wide, y - 4)
        limb(surface, shoulder, hand, LEATHER, 6 if kind == "brute" else 4)
        disk(surface, cloth, shoulder, 6 if kind == "brute" else 4)
        line(surface, gold if kind == "brute" else shade,
             (shoulder[0] - 3, shoulder[1] + 1), (shoulder[0] + 3, shoulder[1] + 1), 2)

    poly(surface, INK, (x-wide,y-6), (x+wide,y-6), (x+wide-2,y+6),
         (x+6,y+11), (x-6,y+11), (x-wide+2,y+6))
    poly(surface, shade, (x-wide+2,y-5), (x+wide-2,y-5), (x+wide-4,y+5),
         (x+5,y+8), (x-5,y+8), (x-wide+4,y+5))
    line(surface, gold, (x-5,y+6), (x+5,y+6), 2)
    if kind == "brute":
        line(surface, gold, (x-8,y-3), (x-5,y+4), 3)
        line(surface, gold, (x+8,y-3), (x+5,y+4), 3)

    # Helmet crowns read as different shapes even at combat zoom.
    hx, hy = x, y - 9
    hw = 10 if kind == "brute" else 7
    poly(surface, INK, (hx-hw-2,hy-2), (hx-hw+1,hy-8), (hx+hw-1,hy-8),
         (hx+hw+2,hy-2), (hx+hw,hy+5), (hx-hw,hy+5))
    color = STEEL if kind in ("gladiator", "brute") else cloth
    poly(surface, color, (hx-hw,hy-2), (hx-hw+2,hy-6), (hx+hw-2,hy-6),
         (hx+hw,hy-2), (hx+hw-2,hy+3), (hx-hw+2,hy+3))
    line(surface, LIGHT if kind == "gladiator" else gold, (hx-4,hy-4), (hx+4,hy-4), 2)
    if kind == "swordsman":
        poly(surface, INK, (hx-3,hy+4), (hx-3,hy-9), (hx+2,hy-11), (hx+3,hy+3))
        line(surface, gold, (hx,hy-9), (hx,hy+2), 3)
    elif kind == "spearman":
        poly(surface, gold, (hx-3,hy-5), (hx+3,hy-5), (hx,hy+2))
    elif kind == "brute":
        line(surface, LIGHT, (hx-hw,hy), (hx-hw-3,hy-3), 3)
        line(surface, LIGHT, (hx+hw,hy), (hx+hw+3,hy-3), 3)

    gear(surface, kind, right, pose, frame, gold)
    if kind == "gladiator":
        sx, sy = left if not guard else (x-5+guard_shift, left[1]-3)
        disk(surface, INK, (sx, sy), 10 if guard else 9)
        disk(surface, gold, (sx, sy), 8 if guard else 7)
        disk(surface, shade, (sx, sy), 6 if guard else 5)
        line(surface, cloth, (sx-3,sy+3), (sx+3,sy-3), 3)
        disk(surface, LIGHT, (sx, sy), 2)
    if kick >= 6:
        knee = (x+9, y+1)
        foot = (x+8, min(right_foot[1], y+6-kick))
        limb(surface, (x+5,y+4), knee, cloth, 5)
        limb(surface, knee, foot, gold, 6)
        line(surface, LIGHT, (foot[0]-2,foot[1]-1), (foot[0]+2,foot[1]-1), 2)

    if pose == "fall":
        progress = frame / (FRAMES - 1)
        fallen = pygame.transform.rotate(surface, 74 * progress)
        fallen = pygame.transform.scale(fallen, (fallen.get_width(), round(fallen.get_height() * (1 - .25 * progress))))
        surface.fill((0, 0, 0, 0))
        surface.blit(fallen, fallen.get_rect(center=(32, 32)))
    return pygame.transform.scale2x(surface)
