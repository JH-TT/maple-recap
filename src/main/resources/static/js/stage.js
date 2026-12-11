import * as THREE from 'three';
import {
  texture, standee, label, look, dollFallback, iconFallback, starArt, cubeArt, leafArt, backdropArt,
} from './art.js';

// 2D 그림(캐릭터, 장비, 심볼)을 종이 인형처럼 3D 무대 위에 세운다.
// 장면마다 무대를 x축으로 나란히 두고, 카메라가 현재 장면으로 미끄러지듯 이동한다.
const SPACING = 34;
const GOLD = 0xffd166;

export class Stage {
  constructor(canvas) {
    this.renderer = new THREE.WebGLRenderer({ canvas, antialias: true, preserveDrawingBuffer: true });
    this.renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    this.scene = new THREE.Scene();
    this.scene.background = new THREE.Color(0x0e1630);
    this.scene.fog = new THREE.Fog(0x0e1630, 40, 110);
    this.camera = new THREE.PerspectiveCamera(45, 1, 0.1, 400);

    this.scene.add(new THREE.HemisphereLight(0xdfe9ff, 0x3a2a1a, 1.6));
    const sun = new THREE.DirectionalLight(0xfff1d6, 2);
    sun.position.set(8, 20, 12);
    this.scene.add(sun);

    this.groups = [];
    this.focus = 0;
    this.cameraX = 0;
    this.offset = 0;       // 카드가 가리지 않도록 무대를 옆으로 미는 양
    this.offsetNow = 0;
    this.clock = new THREE.Clock();
    this.reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    this.#makeBackdrop();
    this.leaves = this.#makeLeaves();
    this.idle = new THREE.Group();
    const idleDoll = standee(texture(null, dollFallback(0)), 4, { anchorY: 0.08 });
    idleDoll.position.y = 0.4;
    this.idle.add(platform(6), idleDoll);
    this.scene.add(this.idle);

    window.addEventListener('resize', () => this.#resize());
    this.#resize();
    this.renderer.setAnimationLoop(() => this.#tick());
  }

  build(chapters) {
    for (const g of this.groups) this.scene.remove(g);
    this.groups = chapters.map((ch, i) => {
      const group = new THREE.Group();
      group.position.x = i * SPACING;
      (BUILDERS[ch.kind] ?? BUILDERS.intro)(group, ch);
      group.scale.setScalar(0.001);
      this.scene.add(group);
      return group;
    });
    this.idle.visible = false;
  }

  clear() {
    for (const g of this.groups) this.scene.remove(g);
    this.groups = [];
    this.focus = 0;
    this.idle.visible = true;
  }

  setFocus(value) {
    this.focus = value;
  }

  /** 음수면 무대가 화면 오른쪽으로, 양수면 왼쪽으로 간다. */
  setOffset(value) {
    this.offset = value;
  }

  #resize() {
    const w = window.innerWidth;
    const h = window.innerHeight;
    this.renderer.setSize(w, h, false);
    this.camera.aspect = w / h;
    this.camera.userData.distance = w < h ? 30 : 20;
    this.camera.updateProjectionMatrix();
  }

  #tick() {
    const dt = Math.min(this.clock.getDelta(), 0.05);
    const t = this.clock.elapsedTime;
    const ease = this.reducedMotion ? 1 : 1 - Math.pow(0.0015, dt);

    this.cameraX += (this.focus * SPACING - this.cameraX) * ease;
    this.offsetNow += (this.offset - this.offsetNow) * ease;
    const dist = this.camera.userData.distance ?? 20;
    const cx = this.cameraX + this.offsetNow;
    this.camera.position.set(cx + Math.sin(t * 0.25) * 2, 6.5, dist);
    this.camera.lookAt(cx, 4, 0);

    this.groups.forEach((g, i) => {
      const near = Math.abs(i - this.focus) < 0.75;
      const s = g.scale.x + ((near ? 1 : 0.001) - g.scale.x) * ease;
      g.scale.setScalar(s);
      if (!this.reducedMotion && near) g.userData.animate?.(t, dt);
    });

    // 배경은 카메라보다 느리게 움직여 깊이감을 준다
    this.far.position.x = this.cameraX * 0.85;
    this.mid.position.x = this.cameraX * 0.6;

    const pos = this.leaves.geometry.attributes.position;
    for (let i = 0; i < pos.count; i++) {
      let y = pos.getY(i) - dt * (0.8 + (i % 5) * 0.2);
      if (y < -3) y = 24;
      pos.setY(i, y);
      pos.setX(i, pos.getX(i) + Math.sin(t + i) * dt * 0.3);
    }
    pos.needsUpdate = true;
    this.leaves.position.x = this.cameraX;

    this.renderer.render(this.scene, this.camera);
  }

  #makeBackdrop() {
    const plane = (art, w, h, y, z, repeat) => {
      const tex = texture(null, art);
      tex.wrapS = THREE.RepeatWrapping;
      tex.repeat.x = repeat;
      const m = new THREE.Mesh(new THREE.PlaneGeometry(w, h), new THREE.MeshBasicMaterial({ map: tex, transparent: true, depthWrite: false, fog: false }));
      m.position.set(0, y, z);
      return m;
    };
    this.far = plane(backdropArt('stars'), 600, 80, 22, -70, 7.5);
    this.mid = plane(backdropArt('hills'), 600, 70, 2, -45, 6);
    this.scene.add(this.far, this.mid);
  }

  #makeLeaves() {
    const count = 160;
    const positions = new Float32Array(count * 3);
    for (let i = 0; i < count; i++) {
      positions[i * 3] = (Math.random() - 0.5) * 80;
      positions[i * 3 + 1] = Math.random() * 27 - 3;
      positions[i * 3 + 2] = (Math.random() - 0.5) * 30 - 6;
    }
    const geo = new THREE.BufferGeometry();
    geo.setAttribute('position', new THREE.BufferAttribute(positions, 3));
    const pts = new THREE.Points(geo, new THREE.PointsMaterial({
      map: texture(null, leafArt()), size: 0.9, transparent: true, alphaTest: 0.2, depthWrite: false,
    }));
    this.scene.add(pts);
    return pts;
  }
}

// --- 무대 도우미 ---

/** 발판: 흙 상자 위에 풀 띠를 얹은 납작한 블록 */
function platform(width, depth = 3) {
  const g = new THREE.Group();
  const dirt = new THREE.Mesh(new THREE.BoxGeometry(width, 0.8, depth), new THREE.MeshStandardMaterial({ color: 0x8a5a3c, roughness: 0.9 }));
  dirt.position.y = -0.4;
  const grass = new THREE.Mesh(new THREE.BoxGeometry(width + 0.2, 0.25, depth + 0.2), new THREE.MeshStandardMaterial({ color: 0x5fbf4a, roughness: 0.8 }));
  grass.position.y = 0.02;
  g.add(dirt, grass);
  return g;
}

/**
 * 캐릭터 2D 그림. 넥슨 캐릭터 이미지는 300px 정사각형 안에 캐릭터가 작게 들어 있어서 크게 키우고,
 * 발 위치(아래에서 약 36%)를 기준점으로 둔다.
 */
function character(url, height, { seed = 0, action = 'A00', emotion = 'E00', opacity = 1 } = {}) {
  const pose = action === 'A06' ? 'jump' : 'stand';
  const s = url
    ? standee(texture(look(url, action, emotion), dollFallback(seed, pose)), height * 3.6, { anchorY: 0.35, opacity })
    : standee(texture(null, dollFallback(seed, pose)), height * 1.25, { anchorY: 0.08, opacity });
  s.renderOrder = 5;
  return s;
}

/** 캐릭터는 발판 앞쪽 가장자리에 세워 발이 가려지지 않게 한다 */
const FRONT = 1.1;

function icon(url, name, size, seed = 0) {
  return standee(texture(url, iconFallback(name, seed)), size, { anchorY: 0.5 });
}

function bob(group, sprites, amp = 0.15) {
  const base = sprites.map((s) => s.position.y);
  const prev = group.userData.animate;
  group.userData.animate = (t, dt) => {
    prev?.(t, dt);
    sprites.forEach((s, i) => { s.position.y = base[i] + Math.sin(t * 2 + i) * amp; });
  };
}

function orbit(group, sprites, { radius = 5, y = 4, speed = 0.4, wobble = 0.8, cx = 0 } = {}) {
  const prev = group.userData.animate;
  group.userData.animate = (t, dt) => {
    prev?.(t, dt);
    sprites.forEach((s, i) => {
      const a = t * speed + (i / sprites.length) * Math.PI * 2;
      const r = Array.isArray(radius) ? radius[i % radius.length] : radius;
      s.position.set(cx + Math.cos(a) * r, y + Math.sin(a * 2 + i) * wobble, Math.sin(a) * r * 0.6);
    });
  };
}

function mainOf(ch) {
  return ch.recap.main;
}

function findIcon(ch, name) {
  return mainOf(ch).equipment?.find((e) => e.name === name)?.icon ?? null;
}

function stairs(group, ch, best) {
  const monthly = ch.recap.main.monthly ?? [];
  if (!monthly.length) return;
  const progress = monthly.map((p) => p.level + p.expRate / 100);
  const min = Math.min(...progress);
  const span = Math.max(Math.max(...progress) - min, 0.01);
  const n = monthly.length;
  const fallbackUrl = ch.recap.main.imageUrl;
  monthly.forEach((p, i) => {
    const h = 0.6 + ((progress[i] - min) / span) * 7;
    const x = (i - (n - 1) / 2) * 2.3;
    const isBest = best === p.month;
    const step = platform(2, 2);
    step.position.set(x, h, 0);
    group.add(step);
    const pillar = new THREE.Mesh(new THREE.BoxGeometry(1.6, h, 1.6), new THREE.MeshStandardMaterial({ color: 0x5a3c2a }));
    pillar.position.set(x, h / 2 - 0.4, 0);
    group.add(pillar);
    const who = character(p.imageUrl ?? fallbackUrl, isBest ? 2.6 : 1.7, {
      seed: 0,
      action: isBest ? 'A06' : 'A00',
      emotion: isBest ? 'E09' : 'E00',
      opacity: best && !isBest ? 0.55 : 1,
    });
    who.position.set(x, h + 0.15, FRONT);
    const tag = label(`${p.month}월`, { size: 22, bg: isBest ? 'rgba(255,138,61,0.95)' : 'rgba(20,24,48,0.85)' });
    tag.position.set(x, h - 1.1, 1.3);
    group.add(who, tag);
    if (isBest) bob(group, [who], 0.3);
  });
}

const BUILDERS = {
  intro(group, ch) {
    const m = mainOf(ch);
    group.add(platform(10));
    const hero = character(m.imageUrl, 4.2, { emotion: 'E02' });
    hero.position.set(0, 0.15, FRONT);
    const tag = label(m.name, { size: 30 });
    tag.position.set(0, -1.3, 1.6);
    group.add(hero, tag);
    bob(group, [hero], 0.08);
  },

  growth(group, ch) {
    stairs(group, ch, null);
  },

  best(group, ch) {
    stairs(group, ch, ch.best);
  },

  power(group, ch) {
    const m = mainOf(ch);
    const first = m.monthly?.[0]?.imageUrl ?? m.imageUrl;
    const ratio = Math.min(Math.max(ch.ratio, 1.1), 3);
    const lowH = 1.5;
    const highH = lowH * ratio * 1.6;
    [[-4, lowH, first, 'E00', '연초'], [4, highH, m.imageUrl, 'E09', '지금']].forEach(([x, h, url, emo, text]) => {
      const p = platform(4);
      p.position.set(x, h, 0);
      const col = new THREE.Mesh(new THREE.BoxGeometry(3.2, h, 2.4), new THREE.MeshStandardMaterial({ color: x > 0 ? 0xc46a2b : 0x4a6fa5 }));
      col.position.set(x, h / 2 - 0.4, 0);
      const who = character(url, x > 0 ? 3 : 2.2, { emotion: emo, action: x > 0 ? 'A06' : 'A00' });
      who.position.set(x, h + 0.15, FRONT);
      const tag = label(text, { size: 22 });
      tag.position.set(x, h - 1.3, 1.5);
      group.add(col, p, who, tag);
      if (x > 0) bob(group, [who], 0.25);
    });
  },

  equipment(group, ch) {
    const m = mainOf(ch);
    group.add(platform(8));
    const hero = character(m.imageUrl, 3.2);
    hero.position.set(0, 0.15, FRONT);
    group.add(hero);
    const items = (m.newItems?.length ? m.newItems : (m.equipment ?? []).slice(0, 8));
    const icons = items.slice(0, 12).map((it, i) => {
      const card = new THREE.Group();
      card.add(icon(it.icon, it.name, 1.6, i));
      if (it.starforce > 0) {
        const star = label(`★${it.starforce}`, { size: 18, color: '#ffd166' });
        star.position.y = -1.25;
        card.add(star);
      }
      return card;
    });
    icons.forEach((s) => group.add(s));
    if (!icons.length) return;
    orbit(group, icons, { radius: 5.5, y: 3.5, speed: 0.35, wobble: 0.6 });
  },

  symbols(group, ch) {
    const m = mainOf(ch);
    group.add(platform(8));
    const hero = character(m.imageUrl, 3.2, { emotion: 'E02' });
    hero.position.set(0, 0.15, FRONT);
    group.add(hero);
    const symbols = m.symbols ?? [];
    const icons = (symbols.length ? symbols : Array.from({ length: 6 }, (_, i) => ({ name: '심볼', icon: null, level: i })))
      .map((s, i) => icon(s.icon, s.name, 1.3, i));
    icons.forEach((s) => group.add(s));
    orbit(group, icons, { radius: [4.5, 6], y: 3.2, speed: 0.5, wobble: 1 });
  },

  union(group, ch) {
    // 유니온 공격대 판: 타일 위에 본캐와 부캐가 서 있다
    const board = new THREE.Group();
    for (let i = 0; i < 49; i++) {
      const x = (i % 7) - 3;
      const z = Math.floor(i / 7) - 3;
      const tile = new THREE.Mesh(new THREE.BoxGeometry(1.9, 0.3, 1.9), new THREE.MeshStandardMaterial({ color: (x + z) % 2 ? 0x2c3a6b : 0x3c4f8f }));
      tile.position.set(x * 2, -0.15, z * 2);
      board.add(tile);
    }
    board.position.z = -3;
    group.add(board);
    const cast = [ch.recap.main, ...(ch.recap.champions ?? [])].slice(0, 7);
    cast.forEach((c, i) => {
      const a = (i / cast.length) * Math.PI * 2;
      const who = character(c.imageUrl, i === 0 ? 2.8 : 2.1, { seed: i });
      who.position.set(i === 0 ? 0 : Math.cos(a) * 5, 0, i === 0 ? -1 : Math.sin(a) * 3 - 3);
      group.add(who);
    });
  },

  champions(group, ch) {
    const list = ch.champions.slice(0, 6);
    list.forEach((c, i) => {
      const x = (i - (list.length - 1) / 2) * 4.4;
      const h = 0.8 + Math.max(0, (c.end?.level ?? 200) - 200) / 25;
      const p = platform(3.4);
      p.position.set(x, h, 0);
      const col = new THREE.Mesh(new THREE.BoxGeometry(2.8, h, 2.2), new THREE.MeshStandardMaterial({ color: 0x5a3c2a }));
      col.position.set(x, h / 2 - 0.4, 0);
      const who = character(c.imageUrl, 2.4, { seed: i + 1, emotion: 'E02' });
      who.position.set(x, h + 0.15, FRONT);
      const tag = label(`${c.name} ${c.championGrade ?? ''}`.trim(), { size: 20 });
      tag.position.set(x, h - 1.2, 1.4);
      group.add(col, p, who, tag);
    });
  },

  dojang(group, ch) {
    // 지그재그로 쌓인 발판 꼭대기에 캐릭터
    const floors = 7;
    let top = 0;
    for (let i = 0; i < floors; i++) {
      const p = platform(3.6 - i * 0.2, 2.4);
      top = 0.2 + i * 1.15;
      p.position.set((i % 2 ? 2 : -2), top, 0);
      group.add(p);
    }
    const who = character(mainOf(ch).imageUrl, 2.6, { action: 'A06', emotion: 'E09' });
    who.position.set((floors - 1) % 2 ? 2 : -2, top + 0.15, FRONT - 0.3);
    const tag = label(`${ch.value}층`, { size: 26, bg: 'rgba(255,138,61,0.95)' });
    tag.position.set(who.position.x, top - 1.4, 1.5);
    group.add(who, tag);
    bob(group, [who], 0.25);
  },

  ranking(group, ch) {
    [[0, 3.2, 0xffd166], [-4, 2, 0x9fb4d9], [4, 1.2, 0xc98a54]].forEach(([x, h, c]) => {
      const b = new THREE.Mesh(new THREE.BoxGeometry(3.6, h, 3), new THREE.MeshStandardMaterial({ color: c, roughness: 0.5 }));
      b.position.set(x, h / 2, 0);
      group.add(b);
    });
    const who = character(mainOf(ch).imageUrl, 3, { action: 'A06', emotion: 'E09' });
    who.position.set(0, 3.25, FRONT);
    group.add(who);
    bob(group, [who], 0.3);
  },

  starforce(group, ch) {
    const s = ch.history.starforce;
    const name = s.highestStarItem ?? s.mostTriedItem;
    group.add(platform(8));
    const hero = character(mainOf(ch).imageUrl, 2.6);
    hero.position.set(-3, 0.15, FRONT);
    const item = icon(findIcon(ch, name), name ?? '★', 3);
    item.position.set(2, 4.5, 0);
    group.add(hero, item);
    bob(group, [item], 0.35);
    const n = 40;
    const destroyedShare = s.attempts ? s.destroyed / s.attempts : 0;
    const stars = Array.from({ length: n }, (_, i) =>
      standee(texture(null, starArt(i / n < destroyedShare ? '#ff5a5a' : '#ffd166')), 0.8, { anchorY: 0.5 }));
    stars.forEach((st) => group.add(st));
    const prev = group.userData.animate;
    group.userData.animate = (t, dt) => {
      prev?.(t, dt);
      stars.forEach((st, i) => {
        const a = t * 0.8 + i * 0.5;
        const r = 1.6 + (i % 4) * 0.5;
        st.position.set(2 + Math.cos(a) * r, 1 + ((i * 0.23 + t * 0.6) % 8), Math.sin(a) * r * 0.5);
      });
    };
  },

  cube(group, ch) {
    const p = ch.history.potential;
    const name = p.legendaryReached?.[0];
    group.add(platform(8));
    const hero = character(mainOf(ch).imageUrl, 2.6, { emotion: 'E05' });
    hero.position.set(-3, 0.15, FRONT);
    const item = icon(findIcon(ch, name), name ?? '?', 2.8);
    item.position.set(2, 4.5, 0);
    group.add(hero, item);
    const colors = ['#b388ff', '#7cc6ff', '#ff8a3d', '#6ee7b7'];
    const cubes = Array.from({ length: 24 }, (_, i) => standee(texture(null, cubeArt(colors[i % 4])), 1, { anchorY: 0.5 }));
    cubes.forEach((c) => group.add(c));
    orbit(group, cubes, { radius: [3, 4.2, 5.4], y: 4, speed: 0.9, wobble: 1.6, cx: 2 });
  },

  busiest(group, ch) {
    for (let i = 0; i < 35; i++) {
      const hot = i === 17;
      const tile = new THREE.Mesh(new THREE.BoxGeometry(1.7, hot ? 1.2 : 0.3, 1.7),
        new THREE.MeshStandardMaterial({ color: hot ? GOLD : 0x2b3157, emissive: hot ? GOLD : 0x000000, emissiveIntensity: hot ? 0.4 : 0 }));
      tile.position.set((i % 7 - 3) * 2, (hot ? 1.2 : 0.3) / 2, (Math.floor(i / 7) - 2) * 2 - 2);
      group.add(tile);
    }
    const who = character(mainOf(ch).imageUrl, 2.6, { action: 'A06', emotion: 'E07' });
    who.position.set(0, 1.2, -2 + 0.3);
    group.add(who);
    bob(group, [who], 0.3);
  },

  outro(group, ch) {
    // 단체 사진: 본캐 가운데, 부캐 양옆
    group.add(platform(18, 4));
    const cast = [ch.recap.main, ...(ch.recap.champions ?? [])].slice(0, 7);
    const order = cast.map((_, i) => (i === 0 ? 0 : (i % 2 ? 1 : -1) * Math.ceil(i / 2)));
    cast.forEach((c, i) => {
      const who = character(c.imageUrl, i === 0 ? 3.2 : 2.4, { seed: i, emotion: 'E02', action: i === 0 ? 'A06' : 'A00' });
      who.position.set(order[i] * 2.6, 0.15, i === 0 ? FRONT + 0.3 : FRONT - 0.4);
      group.add(who);
      if (i === 0) bob(group, [who], 0.2);
    });
  },
};
