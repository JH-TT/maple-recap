import * as THREE from 'three';

// 2D 그림 도우미. 넥슨 API 이미지는 서버 프록시(/api/images)로 받아 WebGL 텍스처로 쓴다.
// 데모처럼 이미지가 없을 때는 캔버스로 그린 대체 그림을 쓴다.

const loader = new THREE.TextureLoader();
const cache = new Map();

export function proxied(url) {
  return `/api/images?url=${encodeURIComponent(url)}`;
}

/** 캐릭터 이미지 URL에 동작과 표정을 붙인다. 예: A06 점프, E02 미소, E09 환호 */
export function look(url, action = 'A00', emotion = 'E00') {
  if (!url) return null;
  try {
    const u = new URL(url);
    if (action !== 'A00') u.searchParams.set('action', action);
    if (emotion !== 'E00') u.searchParams.set('emotion', emotion);
    return u.toString();
  } catch {
    return url;
  }
}

function pixelTexture(tex) {
  tex.colorSpace = THREE.SRGBColorSpace;
  tex.magFilter = THREE.NearestFilter;
  tex.minFilter = THREE.LinearMipmapLinearFilter;
  return tex;
}

/** URL이 있으면 프록시로 받고, 없거나 실패하면 fallback 캔버스를 쓴다. */
export function texture(url, fallback) {
  const key = url ?? `fallback:${fallback.key}`;
  if (cache.has(key)) return cache.get(key);
  let tex;
  if (url) {
    tex = pixelTexture(loader.load(proxied(url), undefined, undefined, () => {
      const fb = fallback.draw();
      tex.image = fb;
      tex.needsUpdate = true;
    }));
  } else {
    tex = pixelTexture(new THREE.CanvasTexture(fallback.draw()));
  }
  cache.set(key, tex);
  return tex;
}

/** 항상 카메라를 보는 2D 그림. 아래쪽 가운데를 기준점으로 세운다. */
export function standee(tex, height, { opacity = 1, anchorY = 0 } = {}) {
  const mat = new THREE.SpriteMaterial({ map: tex, transparent: true, opacity, alphaTest: 0.05, depthWrite: false });
  const s = new THREE.Sprite(mat);
  s.center.set(0.5, anchorY);
  s.scale.set(height, height, 1);
  return s;
}

function canvas(w, h, draw) {
  const c = document.createElement('canvas');
  c.width = w;
  c.height = h;
  draw(c.getContext('2d'), w, h);
  return c;
}

/** 이름표. 어두운 둥근 상자에 흰 글씨. */
export function label(text, { color = '#ffffff', bg = 'rgba(20,24,48,0.85)', size = 28 } = {}) {
  const font = `700 ${size}px "Pretendard","Noto Sans KR",sans-serif`;
  const measure = canvas(1, 1, () => {}).getContext('2d');
  measure.font = font;
  const w = Math.ceil(measure.measureText(text).width) + size;
  const h = Math.ceil(size * 1.6);
  const c = canvas(w, h, (g) => {
    g.fillStyle = bg;
    g.beginPath();
    g.roundRect(0, 0, w, h, h / 2.6);
    g.fill();
    g.font = font;
    g.fillStyle = color;
    g.textAlign = 'center';
    g.textBaseline = 'middle';
    g.fillText(text, w / 2, h / 2 + 1);
  });
  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  // 이름표는 발판에 가려지지 않게 항상 위에 그린다
  const s = new THREE.Sprite(new THREE.SpriteMaterial({ map: tex, transparent: true, depthWrite: false, depthTest: false }));
  s.renderOrder = 10;
  const scale = 0.022;
  s.scale.set(w * scale, h * scale, 1);
  s.center.set(0.5, 0);
  return s;
}

// --- 대체 그림 (데모, 이미지 실패 시) ---

const PALETTE = ['#ff8a3d', '#7cc6ff', '#ffd166', '#b388ff', '#6ee7b7', '#f472b6'];

/** 간단한 2등신 인형. 색으로 캐릭터를 구분한다. */
export function dollFallback(seed = 0, pose = 'stand') {
  return {
    key: `doll:${seed}:${pose}`,
    draw: () => canvas(96, 96, (g) => {
      const c = PALETTE[Math.abs(seed) % PALETTE.length];
      const jump = pose === 'jump' ? -8 : 0;
      g.fillStyle = 'rgba(0,0,0,0.25)';
      g.beginPath(); g.ellipse(48, 88, 16, 4, 0, 0, Math.PI * 2); g.fill();
      g.fillStyle = c; // 몸
      g.fillRect(36, 54 + jump, 24, 24);
      g.fillStyle = '#ffe2c7'; // 얼굴
      g.beginPath(); g.arc(48, 40 + jump, 18, 0, Math.PI * 2); g.fill();
      g.fillStyle = c; // 머리카락
      g.beginPath(); g.arc(48, 34 + jump, 19, Math.PI, Math.PI * 2); g.fill();
      g.fillStyle = '#222';
      g.fillRect(40, 40 + jump, 4, 5); g.fillRect(52, 40 + jump, 4, 5);
      g.fillStyle = '#5b3a29';
      g.fillRect(38, 78 + jump, 8, 6); g.fillRect(50, 78 + jump, 8, 6);
    }),
  };
}

/** 아이템 아이콘 대체: 색 테두리 상자에 첫 글자 */
export function iconFallback(name = '?', seed = 0) {
  return {
    key: `icon:${name}:${seed}`,
    draw: () => canvas(64, 64, (g) => {
      g.fillStyle = '#1b2140';
      g.beginPath(); g.roundRect(4, 4, 56, 56, 10); g.fill();
      g.strokeStyle = PALETTE[Math.abs(seed) % PALETTE.length];
      g.lineWidth = 4;
      g.stroke();
      g.fillStyle = '#fff';
      g.font = '700 28px sans-serif';
      g.textAlign = 'center';
      g.textBaseline = 'middle';
      g.fillText(name.slice(0, 1), 32, 34);
    }),
  };
}

export const starArt = (color = '#ffd166') => ({
  key: `star:${color}`,
  draw: () => canvas(64, 64, (g) => {
    g.fillStyle = color;
    g.strokeStyle = '#7a4b00';
    g.lineWidth = 3;
    g.beginPath();
    for (let i = 0; i < 10; i++) {
      const r = i % 2 ? 12 : 28;
      const a = -Math.PI / 2 + (i * Math.PI) / 5;
      g.lineTo(32 + Math.cos(a) * r, 34 + Math.sin(a) * r);
    }
    g.closePath();
    g.fill();
    g.stroke();
  }),
});

export const cubeArt = (color = '#b388ff') => ({
  key: `cube:${color}`,
  draw: () => canvas(64, 64, (g) => {
    const top = [[32, 8], [56, 20], [32, 32], [8, 20]];
    const left = [[8, 20], [32, 32], [32, 58], [8, 46]];
    const right = [[56, 20], [32, 32], [32, 58], [56, 46]];
    const poly = (pts, fill) => { g.fillStyle = fill; g.beginPath(); pts.forEach(([x, y]) => g.lineTo(x, y)); g.closePath(); g.fill(); };
    poly(top, '#ffffff');
    poly(left, color);
    poly(right, '#6b4fbf');
    g.strokeStyle = '#2a1f4f'; g.lineWidth = 2;
    [top, left, right].forEach((pts) => { g.beginPath(); pts.forEach(([x, y]) => g.lineTo(x, y)); g.closePath(); g.stroke(); });
  }),
});

export const leafArt = () => ({
  key: 'leaf',
  draw: () => canvas(64, 64, (g) => {
    // 다섯 갈래 잎 (일반적인 단풍잎 모양)
    g.translate(32, 34);
    g.fillStyle = '#ff7a2f';
    for (let i = 0; i < 5; i++) {
      g.save();
      g.rotate(-Math.PI / 2 + (i - 2) * 0.62);
      g.beginPath();
      g.moveTo(0, 0);
      g.quadraticCurveTo(8, -10, 0, -26);
      g.quadraticCurveTo(-8, -10, 0, 0);
      g.fill();
      g.restore();
    }
    g.strokeStyle = '#a33b0c'; g.lineWidth = 2;
    g.beginPath(); g.moveTo(0, 0); g.lineTo(0, 20); g.stroke();
  }),
});

/** 먼 배경용 언덕과 구름 띠 */
export function backdropArt(kind) {
  return {
    key: `backdrop:${kind}`,
    // 별은 정사각형 타일로 그려 늘어나 보이지 않게 한다
    draw: () => canvas(kind === 'stars' ? 256 : 1024, 256, (g, w, h) => {
      if (kind === 'hills') {
        g.fillStyle = '#1d2a4a';
        g.beginPath(); g.moveTo(0, h);
        for (let x = 0; x <= w; x += 16) g.lineTo(x, h * 0.55 + Math.sin(x / 90) * 28 + Math.sin(x / 37) * 10);
        g.lineTo(w, h); g.fill();
        g.fillStyle = '#16213d';
        g.beginPath(); g.moveTo(0, h);
        for (let x = 0; x <= w; x += 16) g.lineTo(x, h * 0.72 + Math.sin(x / 60 + 1) * 18);
        g.lineTo(w, h); g.fill();
      } else {
        // 밤하늘 별
        for (let i = 0; i < 40; i++) {
          const x = (i * 97) % w;
          const y = (i * 61 + (i % 3) * 37) % h;
          const r = (i % 7 === 0) ? 2.2 : 1.1;
          g.fillStyle = `rgba(255,255,255,${0.25 + (i % 5) * 0.12})`;
          g.beginPath(); g.arc(x, y, r, 0, Math.PI * 2); g.fill();
        }
      }
    }),
  };
}
