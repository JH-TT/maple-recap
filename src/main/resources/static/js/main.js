import { Stage } from './stage.js';
import { buildChapters } from './chapters.js';
import { sampleRecap, sampleHistory } from './sample.js';

const $ = (id) => document.getElementById(id);
const stage = new Stage($('stage'));

const state = { chapters: [], index: 0, story: false, observer: null };

// 연도 선택지: 2024년부터 올해까지
const thisYear = new Date().getFullYear();
for (let y = thisYear; y >= 2024; y--) {
  $('year').append(new Option(`${y}년`, y));
}

$('search').addEventListener('submit', async (e) => {
  e.preventDefault();
  const nickname = $('nickname').value.trim();
  const year = Number($('year').value);
  const userKey = $('userKey').value.trim();
  if (!nickname) return;
  await load(nickname, year, userKey);
});

$('demo').addEventListener('click', () => show(sampleRecap, sampleHistory));
$('restart').addEventListener('click', reset);
$('modeToggle').addEventListener('click', () => setStory(!state.story));
$('prev').addEventListener('click', () => go(state.index - 1));
$('next').addEventListener('click', () => go(state.index + 1));

document.addEventListener('keydown', (e) => {
  if (!state.story || $('recap').hidden) return;
  if (e.key === 'ArrowRight' || e.key === ' ') { e.preventDefault(); go(state.index + 1); }
  if (e.key === 'ArrowLeft') go(state.index - 1);
});

// 스토리 모드에서 좌우로 밀어 넘기기
let touchX = null;
document.addEventListener('touchstart', (e) => { touchX = e.touches[0].clientX; }, { passive: true });
document.addEventListener('touchend', (e) => {
  if (!state.story || touchX == null) return;
  const dx = e.changedTouches[0].clientX - touchX;
  if (Math.abs(dx) > 50) go(state.index + (dx < 0 ? 1 : -1));
  touchX = null;
});

async function load(nickname, year, userKey) {
  const status = $('status');
  status.textContent = userKey
    ? '캐릭터와 강화 기록을 모으는 중이에요. 1~3분 걸릴 수 있어요.'
    : '1년치 데이터를 모으는 중이에요. 처음 조회는 30초쯤 걸려요.';
  try {
    const recapReq = fetchJson(`/api/recaps/${encodeURIComponent(nickname)}?year=${year}`);
    const historyReq = userKey
      ? fetchJson(`/api/history?year=${year}`, { method: 'POST', headers: { 'X-Nexon-Api-Key': userKey } })
      : Promise.resolve(null);
    const [recap, history] = await Promise.all([recapReq, historyReq]);
    $('userKey').value = '';
    history_replace(nickname, year);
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
    try {
      const body = await res.json();
      if (body.detail) detail = body.detail;
    } catch { /* 본문 없음 */ }
    throw new Error(detail);
  }
  return res.json();
}

function history_replace(nickname, year) {
  const url = new URL(location.href);
  url.searchParams.set('nickname', nickname);
  url.searchParams.set('year', year);
  window.history.replaceState(null, '', url);
}

function show(recap, history) {
  state.chapters = buildChapters(recap, history);
  const root = $('chapters');
  root.innerHTML = '';
  state.chapters.forEach((ch, i) => {
    const sec = document.createElement('section');
    sec.className = 'chapter';
    sec.dataset.index = i;
    sec.innerHTML = `<article class="card">${ch.html}</article>`;
    root.append(sec);
  });
  $('dots').innerHTML = state.chapters.map(() => '<i></i>').join('');

  stage.build(state.chapters);
  $('start').hidden = true;
  $('recap').hidden = false;
  window.scrollTo(0, 0);
  observe();
  go(0);
}

function reset() {
  setStory(false);
  state.observer?.disconnect();
  stage.clear();
  $('recap').hidden = true;
  $('start').hidden = false;
  window.scrollTo(0, 0);
}

// 스크롤 모드: 화면 가운데에 온 장면을 활성화하고, 카메라는 스크롤 위치를 따라 부드럽게 움직인다
function observe() {
  state.observer?.disconnect();
  state.observer = new IntersectionObserver((entries) => {
    if (state.story) return;
    for (const entry of entries) {
      if (entry.isIntersecting) activate(Number(entry.target.dataset.index));
    }
  }, { rootMargin: '-45% 0px -45% 0px' });
  document.querySelectorAll('.chapter').forEach((el) => state.observer.observe(el));
}

window.addEventListener('scroll', () => {
  if (state.story || $('recap').hidden) return;
  const max = state.chapters.length - 1;
  const focus = Math.min(Math.max(window.scrollY / window.innerHeight, 0), max);
  stage.setFocus(focus);
  updateOffset(Math.round(focus));
}, { passive: true });

// 넓은 화면에서는 카드 반대쪽으로 무대를 밀어 캐릭터가 카드에 가리지 않게 한다.
// 스토리 모드 카드는 항상 왼쪽, 스크롤 모드 카드는 장면마다 왼쪽과 오른쪽을 오간다.
function updateOffset(index) {
  const wide = window.innerWidth > 900;
  if (!wide) return stage.setOffset(0);
  const cardLeft = state.story || index % 2 === 0;
  stage.setOffset(cardLeft ? -6 : 6);
}
window.addEventListener('resize', () => updateOffset(state.index));

function activate(i) {
  state.index = i;
  updateOffset(i);
  document.querySelectorAll('.chapter').forEach((el, j) => el.classList.toggle('active', j === i));
  document.querySelectorAll('#dots i').forEach((el, j) => el.classList.toggle('on', j === i));
}

function go(i) {
  const clamped = Math.max(0, Math.min(i, state.chapters.length - 1));
  activate(clamped);
  if (state.story) {
    stage.setFocus(clamped);
  } else {
    document.querySelector(`.chapter[data-index="${clamped}"]`)?.scrollIntoView({ behavior: 'smooth' });
  }
}

function setStory(on) {
  state.story = on;
  document.body.classList.toggle('story', on);
  $('storyNav').hidden = !on;
  $('modeToggle').textContent = on ? '스크롤 모드' : '스토리 모드';
  if (on) {
    window.scrollTo(0, 0);
    stage.setFocus(state.index);
    activate(state.index);
  } else {
    go(state.index);
  }
}

// 공유 링크로 들어오면 바로 조회한다 (?nickname=...&year=..., 데모는 ?demo=1)
const params = new URLSearchParams(location.search);
if (params.get('demo')) {
  show(sampleRecap, sampleHistory);
  if (params.get('story')) setStory(true);
} else if (params.get('nickname')) {
  $('nickname').value = params.get('nickname');
  if (params.get('year')) $('year').value = params.get('year');
  load(params.get('nickname'), Number($('year').value), '');
}
