import { Animator } from './sprite.js';
import { buildSlides } from './slides.js';
import { sampleRecap, sampleHistory } from './sample.js';

const $ = (id) => document.getElementById(id);
const animator = new Animator();
const state = { slides: [], index: 0, elapsed: 0, paused: false, last: 0, holding: false };

// 연도 선택지: 2024년부터 올해까지
const thisYear = new Date().getFullYear();
for (let y = thisYear; y >= 2024; y--) $('year').append(new Option(`${y}년`, y));

$('search').addEventListener('submit', async (e) => {
  e.preventDefault();
  const nickname = $('nickname').value.trim();
  if (nickname) await load(nickname, Number($('year').value), $('userKey').value.trim());
});
$('demo').addEventListener('click', () => show(sampleRecap, sampleHistory));
$('restart').addEventListener('click', reset);
$('pause').addEventListener('click', () => setPaused(!state.paused));
const tap = (delta) => () => {
  if (state.justHeld) { state.justHeld = false; return; }
  go(state.index + delta);
};
$('tapPrev').addEventListener('click', tap(-1));
$('tapNext').addEventListener('click', tap(1));

// 꾹 누르고 있으면 잠깐 멈춘다 (스토리 앱처럼)
const frame = $('frame');
frame.addEventListener('pointerdown', () => { state.holdTimer = setTimeout(() => { state.holding = true; setPaused(true); }, 250); });
frame.addEventListener('pointerup', (e) => {
  clearTimeout(state.holdTimer);
  if (state.holding) {
    state.holding = false;
    state.justHeld = true;
    setPaused(false);
  }
});

document.addEventListener('keydown', (e) => {
  if ($('player').hidden) return;
  if (e.key === 'ArrowRight') go(state.index + 1);
  if (e.key === 'ArrowLeft') go(state.index - 1);
  if (e.key === ' ') { e.preventDefault(); setPaused(!state.paused); }
});

async function load(nickname, year, userKey) {
  const status = $('status');
  status.textContent = userKey
    ? '캐릭터와 강화 기록을 모으는 중이에요. 1~3분 걸릴 수 있어요.'
    : '1년치 데이터를 모으는 중이에요. 처음 조회는 2~3분 걸려요.';
  try {
    const [recap, history] = await Promise.all([
      fetchJson(`/api/recaps/${encodeURIComponent(nickname)}?year=${year}`),
      userKey ? fetchJson(`/api/history?year=${year}`, { method: 'POST', headers: { 'X-Nexon-Api-Key': userKey } }) : null,
    ]);
    $('userKey').value = '';
    const url = new URL(location.href);
    url.searchParams.set('nickname', nickname);
    url.searchParams.set('year', year);
    window.history.replaceState(null, '', url);
    show(recap, history);
    status.textContent = '';
  } catch (err) {
    status.textContent = err.message;
  }
}

async function fetchJson(url, options) {
  const res = await fetch(url, options);
  if (!res.ok) {
    let detail = `요청에 실패했어요 (${res.status})`;
    try { detail = (await res.json()).detail ?? detail; } catch { /* 본문 없음 */ }
    throw new Error(detail);
  }
  return res.json();
}

export function show(recap, history) {
  state.slides = buildSlides(recap, history);
  $('slides').innerHTML = state.slides.map((s, i) => `<section class="slide" data-index="${i}">${s.html}</section>`).join('');
  $('bars').innerHTML = state.slides.map(() => '<i><b></b></i>').join('');
  $('start').hidden = true;
  $('player').hidden = false;
  setPaused(false);
  go(0);
}

function reset() {
  setPaused(true);
  animator.detach();
  $('player').hidden = true;
  $('start').hidden = false;
}

function go(i) {
  if (i >= state.slides.length) { setPaused(true); return; }
  state.index = Math.max(0, i);
  state.elapsed = 0;
  const slides = [...document.querySelectorAll('.slide')];
  slides.forEach((el, j) => {
    el.classList.toggle('active', false);
    if (j === state.index) {
      void el.offsetWidth; // 애니메이션을 처음부터 다시 재생
      el.classList.add('active');
      restartAnimations(el);
      animator.attach(el);
      countUp(el);
    }
  });
  document.querySelectorAll('#bars i').forEach((b, j) => {
    b.classList.toggle('done', j < state.index);
    b.querySelector('b').style.width = j < state.index ? '100%' : '0';
  });
}

function restartAnimations(el) {
  for (const a of el.getAnimations({ subtree: true })) {
    a.cancel();
    a.play();
  }
}

function setPaused(p) {
  state.paused = p;
  animator.paused = p;
  frame.classList.toggle('paused', p);
  $('pause').textContent = p ? '▶' : '❚❚';
  $('pause').setAttribute('aria-label', p ? '재생' : '일시정지');
}

// 숫자 차오르기
function countUp(el) {
  for (const n of el.querySelectorAll('[data-count]')) {
    const to = Number(n.dataset.count);
    const from = Number(n.dataset.from || 0);
    const dec = Number(n.dataset.decimals || 0);
    const start = performance.now() + 400;
    const dur = 1400;
    const tick = (now) => {
      const t = Math.min(Math.max((now - start) / dur, 0), 1);
      const eased = 1 - Math.pow(1 - t, 3);
      const v = from + (to - from) * eased;
      n.textContent = `${n.dataset.prefix}${v.toLocaleString('ko-KR', { minimumFractionDigits: dec, maximumFractionDigits: dec })}${n.dataset.suffix}`;
      if (t < 1 && n.isConnected) requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  }
}

// 진행 막대와 자동 넘김
function loop(now) {
  const dt = state.last ? now - state.last : 0;
  state.last = now;
  if (!state.paused && !$('player').hidden && state.slides.length) {
    state.elapsed += dt;
    const ms = state.slides[state.index].ms;
    const bar = document.querySelectorAll('#bars i b')[state.index];
    if (bar) bar.style.width = `${Math.min(state.elapsed / ms, 1) * 100}%`;
    if (state.elapsed >= ms) go(state.index + 1);
  }
  requestAnimationFrame(loop);
}
requestAnimationFrame(loop);

// 바로 보기 링크: ?demo=1 또는 ?nickname=...&year=...
// 공유용 단일 페이지는 window.RECAP_DATA에 리캡을 구워 둔다.
const params = new URLSearchParams(location.search);
if (globalThis.RECAP_DATA) {
  show(globalThis.RECAP_DATA.recap, globalThis.RECAP_DATA.history);
} else if (params.get('demo')) {
  show(sampleRecap, sampleHistory);
} else if (params.get('nickname')) {
  $('nickname').value = params.get('nickname');
  if (params.get('year')) $('year').value = params.get('year');
  load(params.get('nickname'), Number($('year').value), '');
}

// 화면 점검 스크립트용
globalThis.__go = go;
