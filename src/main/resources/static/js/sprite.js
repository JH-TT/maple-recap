// 넥슨 캐릭터 이미지로 2D 도트 애니메이션을 만든다.
// 캐릭터 이미지 URL에 action=A02.1 처럼 동작 코드와 프레임 번호를 붙이면 그 프레임이 온다.
//   A00 서 있기(0~2), A02 걷기(0~3), A06 점프, A07 앉기
// 표정은 emotion=E02(미소), E09(환호) 같은 코드를 붙인다.

const POSES = {
  stand: { frames: ['A00.0', 'A00.1', 'A00.2', 'A00.1'], ms: 480 },
  walk: { frames: ['A02.0', 'A02.1', 'A02.2', 'A02.3'], ms: 150 },
  jump: { frames: ['A06'], ms: 1000 },
  sit: { frames: ['A07'], ms: 1000 },
};

/** 미리 구워 둔 이미지(공유용 단일 페이지)가 있으면 그걸 쓴다. */
const baked = () => globalThis.RECAP_IMAGES ?? {};

export function frameUrl(base, action, emotion) {
  if (!base) return null;
  const u = new URL(base);
  u.searchParams.set('action', action);
  if (emotion) u.searchParams.set('emotion', emotion);
  const url = u.toString();
  return baked()[url] ?? url;
}

export function iconUrl(url) {
  if (!url) return null;
  return baked()[url] ?? url;
}

export function poseFrames(pose) {
  return (POSES[pose] ?? POSES.stand).frames;
}

// 이미지가 없을 때(데모) 쓰는 단순한 2등신 인형
const DOLL_COLORS = ['#ff8a3d', '#5bb8ff', '#ffcf4a', '#b388ff', '#4ade80', '#f472b6'];
function dollSvg(seed, frame) {
  const c = DOLL_COLORS[Math.abs(seed) % DOLL_COLORS.length];
  const leg = frame % 2 ? 2 : -2;
  return 'data:image/svg+xml,' + encodeURIComponent(
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 30" shape-rendering="crispEdges">
      <rect x="${8 + leg}" y="24" width="3" height="5" fill="#5b3a29"/><rect x="${13 - leg}" y="24" width="3" height="5" fill="#5b3a29"/>
      <rect x="7" y="15" width="10" height="10" fill="${c}"/>
      <rect x="4" y="2" width="16" height="14" rx="5" fill="#ffe2c7"/>
      <rect x="4" y="1" width="16" height="6" rx="3" fill="${c}"/>
      <rect x="8" y="9" width="2" height="3" fill="#222"/><rect x="14" y="9" width="2" height="3" fill="#222"/>
    </svg>`);
}

/**
 * 캐릭터 HTML. data-* 로 자세를 적어 두면 Animator가 프레임을 넘긴다.
 * then/after: after ms 뒤에 then 자세로 바꾼다 (예: 걸어 들어온 뒤 서기). thenCls는 그때 붙일 움직임 클래스.
 */
export function charHtml(base, { x = 50, y = 82, size = 60, pose = 'stand', emotion = '', cls = '', delay = 0, then = '', thenCls = '', after = 0, flip = false, seed = 0, style = '' } = {}) {
  const first = base ? frameUrl(base, poseFrames(pose)[0], emotion) : dollSvg(seed, 0);
  return `<div class="char ${cls} ${flip ? 'flip' : ''}" style="left:${x}cqw;top:${y}cqh;--s:${size}cqw;--d:${delay}s;${style}"
      data-base="${base ?? ''}" data-pose="${pose}" data-emotion="${emotion}" data-then="${then}" data-then-cls="${thenCls}" data-after="${after}" data-seed="${seed}">
      <img src="${first}" alt="" draggable="false"></div>`;
}

/** 보이는 장면의 캐릭터 프레임을 넘긴다. */
export class Animator {
  constructor() {
    this.items = [];
    this.timers = [];
    this.paused = false;
    this.last = performance.now();
    const loop = (now) => {
      const dt = now - this.last;
      this.last = now;
      if (!this.paused) this.#step(dt);
      requestAnimationFrame(loop);
    };
    requestAnimationFrame(loop);
  }

  attach(root) {
    this.detach();
    this.items = [...root.querySelectorAll('.char')].map((el) => ({
      el,
      img: el.querySelector('img'),
      base: el.dataset.base || null,
      emotion: el.dataset.emotion || '',
      seed: Number(el.dataset.seed || 0),
      pose: el.dataset.pose,
      frame: 0,
      acc: 0,
    }));
    for (const it of this.items) {
      this.#preload(it);
      const then = it.el.dataset.then;
      const after = Number(it.el.dataset.after || 0);
      const thenCls = it.el.dataset.thenCls;
      if ((then || thenCls) && after) {
        this.timers.push(setTimeout(() => {
          if (then) this.setPose(it, then);
          if (thenCls) it.el.classList.add(...thenCls.split(' '));
        }, after));
      }
      this.#render(it);
    }
  }

  detach() {
    this.timers.forEach(clearTimeout);
    this.timers = [];
    this.items = [];
  }

  setPose(it, pose) {
    it.pose = pose;
    it.frame = 0;
    it.acc = 0;
    this.#preload(it);
    this.#render(it);
  }

  #preload(it) {
    if (!it.base) return;
    for (const f of poseFrames(it.pose)) {
      const img = new Image();
      img.src = frameUrl(it.base, f, it.emotion);
    }
  }

  #step(dt) {
    for (const it of this.items) {
      const pose = POSES[it.pose] ?? POSES.stand;
      it.acc += dt;
      if (it.acc >= pose.ms) {
        it.acc = 0;
        it.frame = (it.frame + 1) % pose.frames.length;
        this.#render(it);
      }
    }
  }

  #render(it) {
    const frames = poseFrames(it.pose);
    const src = it.base ? frameUrl(it.base, frames[it.frame % frames.length], it.emotion) : dollSvg(it.seed, it.pose === 'walk' ? it.frame : 0);
    if (it.img.getAttribute('src') !== src) it.img.setAttribute('src', src);
  }
}
