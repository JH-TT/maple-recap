import * as THREE from 'three';

// 장면마다 3D 오브젝트 묶음을 x축으로 나란히 두고, 카메라가 현재 장면으로 미끄러지듯 이동한다.
const SPACING = 30;
const ORANGE = 0xff8a3d;
const GOLD = 0xffd166;
const SKY = 0x7cc6ff;
const LEAF = 0xff6b35;

export class Stage {
  constructor(canvas) {
    this.renderer = new THREE.WebGLRenderer({ canvas, antialias: true, preserveDrawingBuffer: true });
    this.renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    this.scene = new THREE.Scene();
    this.scene.background = new THREE.Color(0x0b0f1e);
    this.scene.fog = new THREE.Fog(0x0b0f1e, 30, 90);
    this.camera = new THREE.PerspectiveCamera(50, 1, 0.1, 300);
    this.camera.position.set(0, 7, 18);

    this.scene.add(new THREE.HemisphereLight(0xbfd7ff, 0x2a1a10, 1.2));
    const sun = new THREE.DirectionalLight(0xffffff, 2.2);
    sun.position.set(10, 20, 10);
    this.scene.add(sun);

    this.groups = [];
    this.focus = 0;        // 지금 카메라가 향하는 장면 (소수 가능)
    this.cameraX = 0;
    this.clock = new THREE.Clock();
    this.reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    this.leaves = this.#makeLeaves();
    this.scene.add(this.leaves);
    this.#makeIdle();

    window.addEventListener('resize', () => this.#resize());
    this.#resize();
    this.renderer.setAnimationLoop(() => this.#tick());
  }

  /** 장면 목록으로 3D 오브젝트를 다시 만든다. */
  build(chapters) {
    for (const g of this.groups) this.scene.remove(g);
    this.groups = chapters.map((ch, i) => {
      const group = new THREE.Group();
      group.position.x = i * SPACING;
      const builder = BUILDERS[ch.kind] ?? BUILDERS.intro;
      builder(group, ch);
      group.scale.setScalar(0.001);
      this.scene.add(group);
      return group;
    });
    if (this.idle) this.idle.visible = false;
  }

  clear() {
    for (const g of this.groups) this.scene.remove(g);
    this.groups = [];
    this.focus = 0;
    if (this.idle) this.idle.visible = true;
  }

  setFocus(value) {
    this.focus = value;
  }

  #resize() {
    const w = window.innerWidth;
    const h = window.innerHeight;
    this.renderer.setSize(w, h, false);
    this.camera.aspect = w / h;
    // 세로 화면에서는 조금 더 뒤로 물러나 오브젝트가 잘리지 않게 한다
    this.camera.userData.distance = w < h ? 26 : 18;
    this.camera.updateProjectionMatrix();
  }

  #tick() {
    const dt = Math.min(this.clock.getDelta(), 0.05);
    const t = this.clock.elapsedTime;
    const ease = this.reducedMotion ? 1 : 1 - Math.pow(0.0015, dt);

    const targetX = this.focus * SPACING;
    this.cameraX += (targetX - this.cameraX) * ease;
    const dist = this.camera.userData.distance ?? 18;
    this.camera.position.set(this.cameraX + Math.sin(t * 0.2) * 1.5, 7, dist);
    this.camera.lookAt(this.cameraX, 3, 0);

    this.groups.forEach((g, i) => {
      const near = Math.abs(i - this.focus) < 0.75;
      const target = near ? 1 : 0.001;
      const s = g.scale.x + (target - g.scale.x) * ease;
      g.scale.setScalar(s);
      if (!this.reducedMotion) {
        g.rotation.y = Math.sin(t * 0.3 + i) * 0.15;
        g.children.forEach((c) => c.userData.spin && (c.rotation.y += c.userData.spin * dt));
        g.userData.orbit?.(t);
      }
    });

    if (this.idle?.visible && !this.reducedMotion) this.idle.rotation.y += dt * 0.4;

    // 낙엽은 카메라를 따라다니며 천천히 떨어진다
    const pos = this.leaves.geometry.attributes.position;
    for (let i = 0; i < pos.count; i++) {
      let y = pos.getY(i) - dt * (0.6 + (i % 5) * 0.15);
      if (y < -4) y = 22;
      pos.setY(i, y);
    }
    pos.needsUpdate = true;
    this.leaves.position.x = this.cameraX;

    this.renderer.render(this.scene, this.camera);
  }

  #makeLeaves() {
    const count = 400;
    const positions = new Float32Array(count * 3);
    for (let i = 0; i < count; i++) {
      positions[i * 3] = (Math.random() - 0.5) * 70;
      positions[i * 3 + 1] = Math.random() * 26 - 4;
      positions[i * 3 + 2] = (Math.random() - 0.5) * 40 - 5;
    }
    const geo = new THREE.BufferGeometry();
    geo.setAttribute('position', new THREE.BufferAttribute(positions, 3));
    return new THREE.Points(geo, new THREE.PointsMaterial({ color: LEAF, size: 0.25, transparent: true, opacity: 0.8 }));
  }

  #makeIdle() {
    this.idle = gem(3, ORANGE);
    this.idle.position.set(0, 4, 0);
    this.scene.add(this.idle);
  }
}

// --- 오브젝트 도우미 ---

function mat(color, emissive = 0.15) {
  return new THREE.MeshStandardMaterial({ color, roughness: 0.35, metalness: 0.25, emissive: color, emissiveIntensity: emissive });
}

function box(w, h, d, color, emissive) {
  const m = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), mat(color, emissive));
  return m;
}

function gem(size, color) {
  const m = new THREE.Mesh(new THREE.OctahedronGeometry(size, 0), mat(color, 0.35));
  m.userData.spin = 0.6;
  return m;
}

function floor(group, width = 16) {
  const f = new THREE.Mesh(new THREE.CircleGeometry(width / 2, 48), new THREE.MeshStandardMaterial({ color: 0x151a33, roughness: 0.9 }));
  f.rotation.x = -Math.PI / 2;
  f.position.y = -0.01;
  group.add(f);
}

function stairs(group, monthly, best) {
  floor(group);
  if (!monthly?.length) return;
  const progress = monthly.map((p) => p.level + p.expRate / 100);
  const min = Math.min(...progress);
  const max = Math.max(...progress);
  const span = Math.max(max - min, 0.01);
  const n = monthly.length;
  monthly.forEach((p, i) => {
    const h = 1 + ((progress[i] - min) / span) * 8;
    const highlight = best === p.month;
    const b = box(1.1, h, 1.1, highlight ? GOLD : (i % 2 ? SKY : ORANGE), highlight ? 0.6 : 0.12);
    b.position.set((i - (n - 1) / 2) * 1.5, h / 2, 0);
    group.add(b);
  });
}

const BUILDERS = {
  intro(group) {
    floor(group);
    const g = gem(2.6, ORANGE);
    g.position.y = 4;
    group.add(g);
    const ring = new THREE.Mesh(new THREE.TorusGeometry(4.5, 0.08, 8, 96), mat(GOLD, 0.5));
    ring.rotation.x = Math.PI / 2.3;
    ring.position.y = 4;
    ring.userData.spin = 0.3;
    group.add(ring);
  },

  growth(group, ch) {
    stairs(group, ch.monthly, null);
  },

  best(group, ch) {
    stairs(group, ch.monthly, ch.best);
    const star = gem(0.7, GOLD);
    const idx = ch.monthly.findIndex((p) => p.month === ch.best);
    const bar = group.children[idx + 1]; // 0번은 바닥
    const top = bar ? bar.position.y * 2 : 9;
    star.position.set((idx - (ch.monthly.length - 1) / 2) * 1.5, top + 1.5, 0);
    group.add(star);
  },

  power(group, ch) {
    floor(group);
    const ratio = Math.min(Math.max(ch.ratio, 1), 4);
    const before = new THREE.Mesh(new THREE.CylinderGeometry(1.2, 1.2, 2.5, 6), mat(SKY));
    before.position.set(-3, 1.25, 0);
    const afterH = 2.5 * ratio;
    const after = new THREE.Mesh(new THREE.CylinderGeometry(1.6, 1.6, afterH, 6), mat(ORANGE, 0.3));
    after.position.set(3, afterH / 2, 0);
    const crown = gem(1.2, GOLD);
    crown.position.set(3, afterH + 1.6, 0);
    group.add(before, after, crown);
  },

  equipment(group, ch) {
    floor(group);
    const n = Math.max(1, Math.min(ch.value || 1, 24));
    const ring = new THREE.Group();
    for (let i = 0; i < n; i++) {
      const a = (i / n) * Math.PI * 2;
      const b = box(1, 1, 1, i % 3 === 0 ? GOLD : ORANGE, 0.25);
      b.position.set(Math.cos(a) * 5, 3 + Math.sin(i) * 0.5, Math.sin(a) * 5);
      b.rotation.set(a, a, 0);
      ring.add(b);
    }
    ring.userData.spin = 0.25;
    group.add(ring);
  },

  symbols(group, ch) {
    floor(group);
    const core = new THREE.Mesh(new THREE.SphereGeometry(1.6, 32, 16), mat(SKY, 0.5));
    core.position.y = 4;
    group.add(core);
    const n = Math.max(6, Math.min(Math.round((ch.value || 0) / 3), 36));
    const orbiters = [];
    for (let i = 0; i < n; i++) {
      const s = new THREE.Mesh(new THREE.SphereGeometry(0.25, 12, 8), mat(i % 2 ? GOLD : ORANGE, 0.5));
      s.userData.r = 3 + (i % 3) * 1.2;
      s.userData.phase = (i / n) * Math.PI * 2;
      s.userData.tilt = (i % 4) * 0.4;
      orbiters.push(s);
      group.add(s);
    }
    group.userData.orbit = (t) => {
      for (const s of orbiters) {
        const a = t * 0.6 + s.userData.phase;
        s.position.set(Math.cos(a) * s.userData.r, 4 + Math.sin(a + s.userData.tilt) * 1.5, Math.sin(a) * s.userData.r);
      }
    };
  },

  union(group, ch) {
    floor(group, 18);
    const n = Math.max(9, Math.min(Math.round((ch.value || 0) / 140), 64));
    const side = Math.ceil(Math.sqrt(n));
    for (let i = 0; i < n; i++) {
      const x = (i % side) - (side - 1) / 2;
      const z = Math.floor(i / side) - (side - 1) / 2;
      const h = 0.4 + ((i * 7919) % 13) / 4;
      const b = box(0.9, h, 0.9, (i % 5 === 0) ? GOLD : SKY, 0.15);
      b.position.set(x * 1.05, h / 2, z * 1.05);
      group.add(b);
    }
  },

  champions(group, ch) {
    floor(group);
    const list = ch.champions.slice(0, 6);
    list.forEach((c, i) => {
      const h = 1 + Math.max(0, (c.end?.level ?? 200) - 200) / 12;
      const p = new THREE.Mesh(new THREE.CylinderGeometry(1, 1.2, h, 24), mat(i % 2 ? SKY : ORANGE, 0.2));
      const x = (i - (list.length - 1) / 2) * 3;
      p.position.set(x, h / 2, 0);
      const top = gem(0.6, GOLD);
      top.position.set(x, h + 1, 0);
      group.add(p, top);
    });
  },

  dojang(group, ch) {
    floor(group);
    const floors = Math.max(5, Math.min(Math.round((ch.value || 0) / 2), 45));
    for (let i = 0; i < floors; i++) {
      const w = 3.2 - i * 0.04;
      const b = box(w, 0.22, w, i === floors - 1 ? GOLD : (i % 2 ? 0x8a5a44 : 0xa86b4d), i === floors - 1 ? 0.6 : 0.05);
      b.position.y = 0.11 + i * 0.26;
      b.rotation.y = i * 0.08;
      group.add(b);
    }
  },

  ranking(group) {
    floor(group);
    [[0, 6, GOLD], [-3, 4, SKY], [3, 3, ORANGE]].forEach(([x, h, c]) => {
      const b = box(2.6, h, 2.6, c, 0.2);
      b.position.set(x, h / 2, 0);
      group.add(b);
    });
    const crown = gem(0.9, GOLD);
    crown.position.set(0, 7.5, 0);
    group.add(crown);
  },

  starforce(group, ch) {
    floor(group);
    const n = Math.max(20, Math.min(Math.round((ch.value || 0) / 15), 140));
    const destroyedRatio = ch.value ? (ch.destroyed || 0) / ch.value : 0;
    const spiral = new THREE.Group();
    for (let i = 0; i < n; i++) {
      const a = i * 0.45;
      const broken = i / n < destroyedRatio;
      const s = new THREE.Mesh(new THREE.OctahedronGeometry(0.28, 0), mat(broken ? 0xff4d4d : GOLD, 0.6));
      s.position.set(Math.cos(a) * (1 + i * 0.03), 0.5 + i * 0.07, Math.sin(a) * (1 + i * 0.03));
      spiral.add(s);
    }
    spiral.userData.spin = 0.5;
    group.add(spiral);
  },

  cube(group, ch) {
    floor(group);
    const n = Math.max(20, Math.min(Math.round((ch.value || 0) / 40), 160));
    const cubes = [];
    for (let i = 0; i < n; i++) {
      const c = box(0.4, 0.4, 0.4, [ORANGE, SKY, GOLD, 0xb388ff][i % 4], 0.35);
      c.userData.r = 1.5 + Math.random() * 4;
      c.userData.y = Math.random() * 8;
      c.userData.phase = Math.random() * Math.PI * 2;
      cubes.push(c);
      group.add(c);
    }
    group.userData.orbit = (t) => {
      for (const c of cubes) {
        const a = t * (0.4 + c.userData.r * 0.05) + c.userData.phase;
        c.position.set(Math.cos(a) * c.userData.r, c.userData.y, Math.sin(a) * c.userData.r);
        c.rotation.x = a * 2;
      }
    };
  },

  busiest(group) {
    floor(group);
    for (let i = 0; i < 35; i++) {
      const hot = i === 17;
      const b = box(0.9, hot ? 2.5 : 0.3, 0.9, hot ? GOLD : 0x2b3157, hot ? 0.7 : 0.05);
      b.position.set((i % 7 - 3) * 1.1, (hot ? 2.5 : 0.3) / 2, (Math.floor(i / 7) - 2) * 1.1);
      group.add(b);
    }
  },

  outro(group) {
    BUILDERS.intro(group);
    for (let i = 0; i < 12; i++) {
      const a = (i / 12) * Math.PI * 2;
      const s = gem(0.4, i % 2 ? GOLD : ORANGE);
      s.position.set(Math.cos(a) * 6, 2 + (i % 3), Math.sin(a) * 6);
      group.add(s);
    }
  },
};
