"""Optional Pygame vector rendering; not imported during training."""
import math
import numpy as np


class Renderer:
    def __init__(self, mode):
        import pygame
        self.pg = pygame
        pygame.init()
        self.mode = mode
        self.size = 640
        self.screen = pygame.display.set_mode((640, 720)) if mode == "human" else pygame.Surface((640, 720))
        self.font = pygame.font.SysFont("dejavusans", 18)
        self.clock = pygame.time.Clock()

    def draw(self, world, events):
        p = self.pg
        s = self.screen
        s.fill((40, 37, 34))
        p.draw.circle(s, (118, 104, 78), (320, 320), 302)
        p.draw.circle(s, (202, 171, 112), (320, 320), 287)
        def xy(pos):
            return int(320 + pos[0] * 40), int(320 - pos[1] * 40)
        colors = {"swordsman": (194, 63, 54), "spearman": (108, 70, 190), "brute": (86, 69, 62)}
        for enemy in world.enemies:
            center = xy(enemy.pos)
            radius = 16 if enemy.kind != "brute" else 24
            p.draw.circle(s, colors[enemy.kind], center, radius)
            if enemy.kind == "spearman":
                p.draw.line(s, (235, 225, 205), center, (center[0] + 20, center[1] - 17), 3)
            if enemy.state == "windup":
                p.draw.circle(s, (255, 220, 74), center, radius + 6, 3)
            if enemy.state == "slam_windup":
                p.draw.circle(s, (235, 65, 54), center,
                              round(world.cfg["enemies"]["brute"]["slam_radius"] * 40), 3)
            if enemy.state == "combo_pause":
                p.draw.circle(s, (235, 65, 54), center, radius + 9, 3)
            if enemy.state == "stunned":
                p.draw.circle(s, (82, 218, 244), center, radius + 6, 3)
            p.draw.rect(s, (120, 25, 25), (center[0] - 18, center[1] - radius - 11, 36, 4))
            hp_frac = max(0, enemy.hp / world.cfg["enemies"][enemy.kind]["hp"])
            p.draw.rect(s, (92, 220, 75), (center[0] - 18, center[1] - radius - 11, int(36 * hp_frac), 4))
        center = xy(world.pos)
        p.draw.circle(s, (53, 112, 185), center, 18)
        tip = (int(center[0] + 30 * math.cos(world.facing)), int(center[1] - 30 * math.sin(world.facing)))
        p.draw.line(s, (225, 221, 188), center, tip, 5)
        if world.shield:
            p.draw.circle(s, (70, 200, 230), center, 24, 4)
        p.draw.rect(s, (88, 25, 25), (16, 640, 180, 13))
        p.draw.rect(s, (220, 69, 60), (16, 640, int(180 * max(world.hp / world.cfg["player"]["hp"], 0)), 13))
        p.draw.rect(s, (25, 43, 85), (16, 659, 180, 10))
        p.draw.rect(s, (82, 144, 219), (16, 659, int(180 * world.stamina), 10))
        hud = f"HP {world.hp:.1f}  Kills {world.kills}  Wave {world.wave}  Time {world.steps * world.cfg['dt']:.1f}s  Reward {world.reward_total:.2f}"
        s.blit(self.font.render(hud, True, (242, 232, 213)), (210, 640))
        reward_text = "   ".join(
            f"{name}:{world.cfg['reward'][name] * value:+.2f}"
            for name, value in events.items() if name != "survival_per_second")
        s.blit(self.font.render(reward_text[:90], True, (241, 220, 96)), (16, 687))
        if self.mode == "human":
            p.event.pump()
            p.display.flip()
            self.clock.tick(20)
            return None
        return np.transpose(p.surfarray.array3d(s), (1, 0, 2))

    def close(self):
        self.pg.quit()
