'use strict';

const state = {
  session: { authenticated: false, role: null },
  lookups: { categories: [], routes: [], storages: [] },
  dashboard: null,
  view: 'search',
  filters: { q: '', categoryId: '', routeId: '', storageId: '', mode: '', status: '보관중', from: '', to: '', page: 0, size: 12 },
  selectedItem: null,
  adminTab: 'database',
  queryNumber: 1,
  queryParams: {},
  requestNumber: 0
};

const $ = (selector, root = document) => root.querySelector(selector);
const esc = value => String(value ?? '').replace(/[&<>"']/g, character => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[character]));
const num = value => Number(value || 0).toLocaleString('ko-KR');
const date = value => value ? String(value).slice(0, 10).replaceAll('-', '.') : '—';
const dateTime = value => value ? String(value).slice(0, 16).replace('T', ' ').replaceAll('-', '.') : '—';
const today = () => new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Seoul' });
const isAdmin = () => state.session.role === 'ADMIN';
const iconPaths = {
  search: '<circle cx="10.8" cy="10.8" r="6.7"/><path d="m16 16 4.5 4.5"/>',
  report: '<path d="M14 3H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V9z"/><path d="M14 3v6h6M8 13h8M8 17h5"/>',
  match: '<path d="M8 5H4v14h4M16 5h4v14h-4M8 12h8m-3-3 3 3-3 3"/>',
  storage: '<path d="m3 9 9-6 9 6v12H3zM8 21v-8h8v8M7 9h10"/>',
  user: '<circle cx="12" cy="8" r="4"/><path d="M4 21v-2a8 8 0 0 1 16 0v2"/>',
  admin: '<path d="m12 3 8 3v6c0 5-8 9-8 9s-8-4-8-9V6zM8 12l3 3 5-6"/>',
  box: '<path d="m3 7 9-4 9 4-9 5zM3 7v11l9 4 9-4V7M12 12v10M7 5l10 5"/>',
  check: '<path d="m5 12 4 4L19 6"/><circle cx="12" cy="12" r="9"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v6l4 2"/>',
  chart: '<path d="M4 3v18h17M8 17v-5M13 17V7M18 17V4"/>',
  pin: '<path d="M20 10c0 6-8 12-8 12S4 16 4 10a8 8 0 1 1 16 0z"/><circle cx="12" cy="10" r="2.5"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  refresh: '<path d="M20 6v5h-5M4 18v-5h5M6 7a7 7 0 0 1 12-1l2 5M4 13l2 5a7 7 0 0 0 12-1"/>',
  arrow: '<path d="M4 12h16m-6-6 6 6-6 6"/>',
  bus: '<rect x="5" y="3" width="14" height="16" rx="3"/><path d="M5 10h14M8 19v2m8-2v2M9 15h.01M15 15h.01"/>',
  database: '<ellipse cx="12" cy="5" rx="8" ry="3"/><path d="M4 5v14c0 4 16 4 16 0V5M4 12c0 4 16 4 16 0"/>',
  logout: '<path d="M9 4H4v16h5M12 12h9m-4-4 4 4-4 4"/>',
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7h.01"/>'
};
function icon(name, extra = '') { return `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" ${extra}>${iconPaths[name] || iconPaths.box}</svg>`; }

function artwork(item, hero = false) {
  const minor = `${item.minor || ''} ${item.title || ''}`;
  let shape;
  if (/스마트폰|휴대폰|핸드폰/.test(minor)) shape = '<g transform="translate(60 10) rotate(12 35 55)"><rect width="65" height="108" rx="12" fill="#62796e"/><rect x="4" y="4" width="57" height="100" rx="9" fill="#a8b8a0"/><rect x="9" y="9" width="23" height="27" rx="7" fill="#8fa48e"/><circle cx="16" cy="17" r="4.5" fill="#4b6258"/><circle cx="25" cy="27" r="4.5" fill="#4b6258"/><circle cx="24" cy="16" r="2.4" fill="#e3e9c8"/><circle cx="33" cy="61" r="9" fill="#bac9ad" opacity=".65"/><path d="M17 92h31" stroke="#849b83" stroke-width="2" stroke-linecap="round"/></g>';
  else if (/이어폰/.test(minor)) shape = '<g transform="translate(39 18) rotate(-10 52 45)"><path d="M9 46h90v27c0 21-90 21-90 0z" fill="#bec8be"/><rect x="9" y="32" width="90" height="43" rx="18" fill="#f9fbef"/><path d="M10 52h88" stroke="#d4ddce" stroke-width="2"/><circle cx="55" cy="65" r="2" fill="#a4b48f"/><path d="M30 5c-12 0-14 18-3 22v16h9V18c0-7-1-13-6-13z" fill="#fdfdf4" stroke="#d4ddce" stroke-width="1.5"/><path d="M76 0c12 0 14 18 3 22v16h-9V13c0-7 1-13 6-13z" fill="#fdfdf4" stroke="#d4ddce" stroke-width="1.5"/></g>';
  else if (/지갑/.test(minor)) shape = '<g transform="translate(32 31) rotate(-11 58 35)"><path d="M9 0h96a10 10 0 0 1 10 10v61H9a9 9 0 0 1-9-9V10A10 10 0 0 1 9 0" fill="#8c614c"/><path d="M9 8h96v57H9a5 5 0 0 1-5-5V14a6 6 0 0 1 5-6" fill="#b88b64"/><path d="M13 13h88v47H13" fill="none" stroke="#d2ad84" stroke-dasharray="3 3"/><path d="M83 23h35v28H83a8 8 0 0 1-8-8V31a8 8 0 0 1 8-8" fill="#a17354"/><circle cx="87" cy="37" r="4" fill="#d4b881"/></g>';
  else if (/가방/.test(minor)) shape = '<g transform="translate(39 8) rotate(-8 52 55)"><path d="M34 21V11c0-15 35-15 35 0v10" fill="none" stroke="#6a795e" stroke-width="7"/><path d="M22 29 11 38 6 91l15 9M83 29l14 13 3 48-14 11" fill="#9fa98a"/><rect x="16" y="18" width="74" height="94" rx="20" fill="#b6bd98"/><path d="M26 38h54" stroke="#879473" stroke-width="2.5"/><rect x="25" y="62" width="56" height="37" rx="9" fill="#97a57c"/><path d="M30 72h45" stroke="#788c65" stroke-width="2"/><path d="M76 39v10" stroke="#e6ddbb" stroke-width="3" stroke-linecap="round"/><rect x="45" y="46" width="16" height="8" rx="2" fill="#d3d7b7"/></g>';
  else if (/우산/.test(minor)) shape = '<g transform="translate(40 3) rotate(20 55 55)"><path d="M54 48v53c0 23 29 22 29 1" fill="none" stroke="#627d75" stroke-width="6" stroke-linecap="round"/><path d="M6 58c0-65 96-65 96 0-16-13-16-13-32 0-16-13-16-13-32 0C22 45 22 45 6 58" fill="#c4cf93"/><path d="M54 13C37 25 36 44 38 58M54 13c17 12 17 31 16 45M54 6v8" stroke="#96ac77" stroke-width="2" fill="none"/></g>';
  else if (/의류|옷|자켓|재킷|카디건|후드|목도리/.test(minor)) shape = '<g transform="translate(35 15) rotate(8 55 45)"><path d="m36 2-22 8L0 35l23 13 7-12v66h55V36l7 12 22-13-15-25L78 2C68 18 46 18 36 2" fill="#a6b7bf"/><path d="M36 2c3 23 38 23 42 0" stroke="#819ba7" stroke-width="4" fill="none"/><path d="M36 37v56M78 37v56" stroke="#94aab5" stroke-width="2"/></g>';
  else shape = '<g transform="translate(39 22) rotate(-8 50 40)"><path d="m0 19 49-19 52 19-51 21z" fill="#dcc29b"/><path d="M0 19v60l50 21V40z" fill="#c5a47d"/><path d="M50 40v60l51-21V19z" fill="#b99770"/><path d="m22 9 53 21v20l-13 5V35L10 14" fill="#e8d5b6"/><path d="M67 76 87 68" stroke="#8d7657" stroke-width="3"/></g>';
  return `<svg viewBox="0 0 180 130" aria-hidden="true" ${hero ? 'class="artwork"' : ''}>${shape}</svg>`;
}
function heroArtwork() {
  return `<div class="hero-art"><div class="orb"></div><svg viewBox="0 0 290 250" aria-hidden="true"><path d="M34 196c20-56 83-56 131-94S260 67 252 24" fill="none" stroke="#557568" stroke-width="1" stroke-dasharray="4 6"/><path d="m19 101 27-8-5 23-6-10z" fill="#d7e5ab"/><g transform="translate(106 34) rotate(14 45 47)"><path d="M23 20V9c0-18 36-18 36 0v11" fill="none" stroke="#a5b88b" stroke-width="7"/><path d="M5 19h76l8 110H0z" fill="#bccd96"/><path d="M22 19v28m38-28v28" stroke="#8fa778" stroke-width="3"/><rect x="28" y="66" width="28" height="26" rx="4" fill="#8da87c"/><path d="m35 80 6 5 8-12" fill="none" stroke="#d8e8af" stroke-width="2"/></g><g transform="translate(40 127) rotate(-16 40 35)"><rect width="74" height="80" rx="9" fill="#dfab8d"/><path d="M6 8h62v64H6z" fill="#eac1a2"/><path d="M6 41h62" stroke="#ca9377" stroke-width="2"/><rect x="24" y="29" width="51" height="24" rx="5" fill="#d29a7d"/><circle cx="36" cy="41" r="3.5" fill="#f1d7ac"/></g><circle cx="224" cy="155" r="28" fill="#35584b"/><path d="m212 154 9 9 15-20" fill="none" stroke="#d8ee9d" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/><path d="M63 46h12m-6-6v12M228 208h10m-5-5v10" stroke="#8fa875" stroke-width="2"/><circle cx="229" cy="87" r="3" fill="#c1d395"/></svg><span class="hero-note">LOST<br>AND<br>CONNECTED</span></div>`;
}

async function api(path, options = {}) {
  const headers = new Headers(options.headers || {});
  const method = options.method || 'GET';
  if (method !== 'GET') headers.set('X-CSRF-TOKEN', state.session.csrfToken || '');
  if (options.body && !(options.body instanceof URLSearchParams)) headers.set('Content-Type', 'application/json');
  const response = await fetch(`/api${path}`, { credentials: 'same-origin', ...options, headers });
  const text = await response.text();
  let data = {};
  try { data = text ? JSON.parse(text) : {}; } catch { data = { message: '서버 응답을 읽을 수 없습니다.' }; }
  if (!response.ok) {
    const error = new Error(data.message || (response.status === 401 ? '로그인이 필요합니다.' : response.status === 403 ? '접근 권한이 없거나 로그인이 만료되었습니다. 새로 로그인해 주세요.' : '요청을 처리하지 못했습니다.'));
    error.status = response.status;
    throw error;
  }
  return data;
}
const post = (path, data = {}) => api(path, { method: 'POST', body: JSON.stringify(data) });
function toast(message, error = false) {
  const element = document.createElement('div');
  element.className = `toast${error ? ' error' : ''}`;
  element.textContent = message;
  $('#toasts').appendChild(element);
  setTimeout(() => element.remove(), 5500);
}
function connection(ok) {
  const element = $('#connection');
  element.className = `connection ${ok ? 'ok' : 'error'}`;
  element.innerHTML = `<i></i><span>${ok ? 'Oracle DB 연결됨' : '서버 연결 확인 필요'}</span>`;
}
function pageTitle(eyebrow, title, description) { return `<div class="page-title"><div class="eyebrow">${esc(eyebrow)}</div><h1>${title}</h1><p>${description}</p></div>`; }
function empty(title, description, action = '') { return `<div class="empty-state"><div class="empty-icon">${icon('search')}</div><h3>${esc(title)}</h3><p>${esc(description)}</p>${action}</div>`; }
function skeleton() { return '<div class="item-grid"><div class="skeleton-card"></div><div class="skeleton-card"></div><div class="skeleton-card"></div></div>'; }
function option(value, label, current) { return `<option value="${esc(value)}"${String(value) === String(current) ? ' selected' : ''}>${esc(label)}</option>`; }
function categoryOptions(current, all = true) { return `${all ? option('', '모든 물품', current) : '<option value="">물품 종류 선택</option>'}${state.lookups.categories.map(c => option(c.id, `${c.major} · ${c.minor}`, current)).join('')}`; }
function routeOptions(current, all = true) { return `${option('', all ? '모든 노선' : '노선 미상', current)}${state.lookups.routes.map(r => option(r.id, `${r.mode} ${r.number}`, current)).join('')}`; }
function storageOptions(current, all = true) { return `${all ? option('', '모든 보관소', current) : '<option value="">보관소 선택</option>'}${state.lookups.storages.map(s => option(s.id, s.name, current)).join('')}`; }
function statusPill(status) { return `<span class="pill ${status === '반환완료' || status === '매칭완료' ? 'gray' : status === '폐기' || status === '취소' ? 'orange' : ''}">${esc(status)}</span>`; }

const navItems = [
  ['search', 'search', '습득물 찾기'],
  ['report', 'report', '분실 · 습득 신고'],
  ['matches', 'match', '내 물건 매칭'],
  ['storages', 'storage', '보관소 안내'],
  ['mypage', 'user', '마이페이지']
];
function renderNav() {
  $('#navigation').innerHTML = navItems.map(([id, image, label]) => `<a class="nav-link ${state.view === id ? 'active' : ''}" href="#${id}">${icon(image)}<span>${label}</span>${state.view === id ? '<i class="nav-dot"></i>' : ''}</a>`).join('') + (isAdmin() ? `<div class="nav-divider"></div><div class="nav-caption">관리자 전용</div><a class="nav-link ${state.view === 'admin' ? 'active' : ''}" href="#admin">${icon('admin')}<span>운영 · DB 검증</span>${state.view === 'admin' ? '<i class="nav-dot"></i>' : ''}</a>` : '');
  $('#account-button').innerHTML = state.session.authenticated ? `${esc(state.session.displayName || state.session.username)}님 <span>↗</span>` : '로그인 <span>↗</span>';
  $('#breadcrumb-page').textContent = [...navItems, ['admin', '', '운영 · DB 검증']].find(item => item[0] === state.view)?.[2] || '습득물 찾기';
}
function closeMenu() { $('#sidebar').classList.remove('open'); $('.mobile-overlay')?.remove(); $('#menu-button').setAttribute('aria-expanded', 'false'); }
function requireLogin(message = '로그인하면 내 신고와 매칭 후보를 확인할 수 있어요.') {
  return `<div class="login-required">${empty('나의 분실물 여정을 이어가세요', message, '<button class="primary-button" data-action="login">로그인하기 →</button>')}<div class="notice mt-20">이 서비스는 과제 시연용입니다. 실제 기관에 신고가 접수되거나 문자·이메일이 발송되지는 않습니다.</div></div>`;
}
async function renderView() {
  const request = ++state.requestNumber;
  const hash = location.hash.slice(1).split('?')[0];
  state.view = [...navItems.map(item => item[0]), 'admin'].includes(hash) ? hash : 'search';
  renderNav();
  closeMenu();
  const main = $('#main');
  try {
    if (state.view === 'search') await renderSearch(request);
    else if (state.view === 'report') renderReport();
    else if (state.view === 'storages') await renderStorages(request);
    else if (state.view === 'matches') await renderMatches(request);
    else if (state.view === 'mypage') await renderMyPage(request);
    else if (state.view === 'admin') await renderAdmin(request);
  } catch (error) {
    if (request !== state.requestNumber) return;
    main.innerHTML = `${pageTitle('WE WILL BE BACK', '잠시 연결을 확인해 주세요', '실제 서버의 응답을 받지 못했습니다.')}<div class="notice error mb-20">${esc(error.message)}</div>${empty('정보를 불러오지 못했어요', '서버와 Oracle DB가 실행 중인지 확인한 뒤 다시 시도해 주세요.', '<button class="primary-button" data-action="refresh">다시 불러오기</button>')}`;
    connection(false);
  }
}

function statCards(d) {
  const stats = [['box', '주인을 기다리는 물건', d.stored, '개'], ['check', '다시 만난 물건', d.returned, '개'], ['chart', '누적 습득물 접수', d.total, '건'], ['clock', '180일 이상 보관', d.longTerm, '개']];
  return `<div class="stats-grid">${stats.map(([image, label, value, unit]) => `<div class="stat-card"><div><div class="stat-label">${label}</div><div class="stat-number">${num(value)}<small>${unit}</small></div></div><div class="stat-icon">${icon(image)}</div></div>`).join('')}</div>`;
}
function itemCard(item, index = 0) {
  return `<button class="item-card" data-action="item" data-id="${esc(item.id)}" aria-label="${esc(item.title)} 상세 보기"><div class="item-picture palette-${index % 6}"><span class="status-badge ${item.status !== '보관중' ? 'returned' : ''}">${esc(item.status)}</span><span class="item-code">${esc(item.id)}</span>${artwork(item)}</div><div class="item-body"><div class="item-meta"><span>${esc(item.minor)}</span><i></i><span>${esc(item.mode || '노선 미상')} ${esc(item.routeNumber || '')}</span></div><h3>${esc(item.title)}</h3><div class="item-location">${icon('pin')} ${esc(item.storageName)}</div><div class="item-date"><span>습득일 ${date(item.foundDate)}</span><span>자세히 보기 ↗</span></div></div></button>`;
}
async function renderSearch(request) {
  const f = state.filters;
  const main = $('#main');
  main.innerHTML = `<section class="hero"><div class="hero-content"><div class="eyebrow">EVERY LOST THING HAS A WAY HOME</div><h1>잃어버린 일상,<br><span>다시 연결합니다.</span></h1><p>버스에서, 지하철에서 두고 내린 소중한 물건.<br>흩어져 있던 분실물 정보를 한 곳에서 만나보세요.</p></div>${heroArtwork()}<span class="hero-label">BUSAN INTEGRATED LOST & FOUND CENTER</span></section><div id="dashboard-stats">${state.dashboard ? statCards(state.dashboard) : '<div class="loading-line"></div>'}</div><section aria-labelledby="search-heading"><div class="section-heading"><div><h2 id="search-heading">어떤 물건을 찾으세요?<small>작은 단서로 시작해 보세요.</small></h2></div><button class="secondary-button" data-action="navigate" data-view="report">${icon('plus')} 분실물 신고</button></div><form id="search-form" class="search-panel"><div class="search-main"><div class="search-input-wrap">${icon('search')}<input type="search" name="q" aria-label="물품 이름 또는 특징 검색" placeholder="물품 이름이나 특징을 입력하세요. 예) 검정 지갑" maxlength="100" value="${esc(f.q)}"></div><button class="primary-button" type="submit">찾아보기</button></div><div class="filters"><select name="categoryId" aria-label="물품 종류">${categoryOptions(f.categoryId)}</select><select name="routeId" aria-label="교통 노선">${routeOptions(f.routeId)}</select><select name="storageId" aria-label="보관소">${storageOptions(f.storageId)}</select><select name="status" aria-label="처리 상태">${['', '보관중', '반환완료', '폐기', '이관중'].map(s => option(s, s || '모든 상태', f.status)).join('')}</select><span class="filter-divider"></span><span class="filter-label">습득일</span><input type="date" name="from" aria-label="습득 시작일" value="${esc(f.from)}" max="${today()}"><span class="filter-label">—</span><input type="date" name="to" aria-label="습득 종료일" value="${esc(f.to)}" max="${today()}"><button type="button" class="reset-button" data-action="reset-search">${icon('refresh')} 초기화</button></div></form><div class="category-tabs">${[['', '전체 물품'], ...state.lookups.categories.map(c => [c.id, c.minor])].map(([id, label]) => `<button class="category-tab ${f.categoryId === id ? 'active' : ''}" data-action="category" data-id="${esc(id)}">${esc(label)}</button>`).join('')}</div><div id="search-results">${skeleton()}</div></section>`;
  const params = new URLSearchParams(Object.entries(f).filter(([, value]) => value !== ''));
  const [result, dashboard] = await Promise.all([api(`/items?${params}`), api('/dashboard')]);
  if (request !== state.requestNumber) return;
  state.dashboard = dashboard;
  connection(true);
  $('#dashboard-stats').innerHTML = statCards(dashboard);
  const pages = Math.ceil(result.total / result.size);
  $('#search-results').innerHTML = `<div class="results-toolbar"><span>검색 결과 <strong>${num(result.total)}</strong>건</span><span>최신 습득일순 ↓ · 그림은 이해를 돕기 위한 예시입니다</span></div>${result.items.length ? `<div class="item-grid">${result.items.map(itemCard).join('')}</div>${pages > 1 ? `<div class="pagination"><button data-action="page" data-page="${result.page - 1}" ${result.page === 0 ? 'disabled' : ''} aria-label="이전 페이지">‹</button>${Array.from({ length: Math.min(pages, 7) }, (_, n) => { const p = Math.min(Math.max(result.page - 3, 0), Math.max(pages - 7, 0)) + n; return `<button class="${result.page === p ? 'current' : ''}" data-action="page" data-page="${p}" ${result.page === p ? 'aria-current="page"' : ''}>${p + 1}</button>`; }).join('')}<button data-action="page" data-page="${result.page + 1}" ${result.page >= pages - 1 ? 'disabled' : ''} aria-label="다음 페이지">›</button></div>` : ''}` : empty('아직 일치하는 물건이 없어요', '검색어를 줄이거나 날짜와 노선 조건을 넓혀 보세요. 분실 신고를 남기면 매칭 후보를 확인할 수 있어요.', '<button class="secondary-button" data-action="reset-search">검색 조건 초기화</button>')}`;
}

function reportFields(kind, item = {}) {
  const found = kind === 'found';
  return `<div class="form-grid"><label class="field full"><span>물품 이름 *</span><input name="title" required maxlength="100" placeholder="예) 갈색 반지갑" value="${esc(item.title)}"></label><label class="field"><span>물품 종류 *</span><select name="categoryId" required>${categoryOptions(item.categoryId, false)}</select></label><label class="field"><span>${found ? '습득' : '분실'} 날짜 *</span><input type="date" name="${found ? 'foundDate' : 'lostDate'}" required max="${today()}" value="${esc(item.foundDate || item.lostDate || today())}"></label><label class="field ${found ? '' : 'full'}"><span>${found ? '발견' : '예상'} 노선</span><select name="routeId">${routeOptions(item.routeId, false)}</select></label>${found ? `<label class="field"><span>색상</span><input name="color" maxlength="30" placeholder="예) 갈색" value="${esc(item.color)}"></label>${item.id ? '' : `<label class="field full"><span>접수 보관소 *</span><select name="storageId" required>${storageOptions(item.storageId, false)}</select><small>실물 전달 여부는 보관소에 별도로 확인해 주세요.</small></label>`}` : ''}<label class="field full"><span>상세 특징 *</span><textarea name="description" required maxlength="900" placeholder="색상, 브랜드, 잃어버린 장소 등 물품을 구분할 수 있는 특징을 적어주세요.">${esc(item.description)}</textarea><small>주민등록번호, 비밀번호, 카드번호 등 민감한 정보는 입력하지 마세요.</small></label></div>`;
}
function renderReport() {
  $('#main').innerHTML = `${pageTitle('A LITTLE CLUE, A NEW CONNECTION', '다시 만나는 첫걸음, 신고하기', '잃어버린 물건도, 주인을 기다리는 물건도 이곳에서 연결해요.')}<div class="notice mb-20">이곳은 교육용 시연 서비스입니다. 등록한 내용은 이 시스템의 Oracle DB에 저장되며, 실제 경찰청·교통기관에 전송되지는 않습니다.</div>${!state.session.authenticated ? requireLogin('분실 신고와 습득물 접수는 로그인 후 이용할 수 있어요.') : `<div class="section-tabs"><button class="query-button active" data-action="report-kind" data-kind="lost">분실했어요</button><button class="query-button" data-action="report-kind" data-kind="found">습득했어요</button></div><div class="panel"><div class="section-heading"><div><h2 id="report-form-title">분실 신고 등록</h2><p id="report-form-description">기억나는 특징을 자세히 남겨주세요. 매칭 후보를 찾는 데 도움이 됩니다.</p></div>${icon('report')}</div><form id="report-form" data-kind="lost">${reportFields('lost')}<div class="form-actions"><button type="reset" class="secondary-button">다시 작성</button><button type="submit" class="primary-button">분실 신고 등록 →</button></div></form></div>`}`;
}

async function renderStorages(request) {
  $('#main').innerHTML = `${pageTitle('A SAFE PLACE FOR YOUR THINGS', '물건이 기다리는 곳', '가까운 보관소의 위치와 연락처, 현재 보관 현황을 확인하세요.')}<div id="storage-results">${skeleton()}</div>`;
  const result = await api('/storages');
  if (request !== state.requestNumber) return;
  connection(true);
  $('#storage-results').innerHTML = `<div class="storage-grid">${result.items.map(s => `<article class="storage-card"><div class="row between"><span class="storage-icon">${icon('storage')}</span><span class="label">${esc(s.id)}</span></div><h3>${esc(s.name)}</h3><p>${esc(s.address)}</p><p>문의 ${esc(s.phone || '등록된 연락처 없음')}</p><div class="storage-count"><span>현재 보관 중</span><strong>${num(s.storedCount)}<small>개</small></strong></div><div class="row between mt-20"><span class="muted" style="font-size:9px">반환 완료 ${num(s.returnedCount)}건</span><button class="text-button" data-action="storage-search" data-id="${esc(s.id)}">보관 물품 보기 ↗</button></div></article>`).join('')}</div><div class="notice mt-20">보관소 이름과 연락처는 과제용 예시입니다. 실제 방문 전 해당 교통기관의 공식 안내를 확인해 주세요. 물품 수령 시에는 소유 여부 확인이 필요합니다.</div>`;
}

async function renderMatches(request) {
  $('#main').innerHTML = `${pageTitle('MAYBE, YOURS', '내 물건일지도 몰라요', '분실 신고의 물품 종류와 날짜를 바탕으로 습득물을 함께 살펴보세요.')}${!state.session.authenticated ? requireLogin() : '<div class="notice mb-20">매칭 결과는 카테고리와 날짜가 일치하는 <strong>후보</strong>입니다. 실제 소유권 확인과 반환 승인은 관리자가 진행합니다.</div><div id="match-results"><div class="loading-line"></div></div>'}`;
  if (!state.session.authenticated) return;
  const result = await api('/matches');
  if (request !== state.requestNumber) return;
  $('#match-results').innerHTML = result.items.length ? `<div class="results-toolbar"><span>매칭 후보 <strong>${num(result.items.length)}</strong>건</span><span>분실일 ≤ 습득일 · 같은 카테고리</span></div>${result.items.map(m => `<article class="match-card"><div><span class="match-tag">분실 신고 · ${esc(m.reportId)}</span><h3>${esc(m.reportTitle)}</h3><p>${date(m.lostDate)} 분실 · ${esc(m.minor)}</p></div>${icon('match')}<div><span class="match-tag">습득물 · ${esc(m.itemId)}</span><h3>${esc(m.itemTitle)}</h3><p>${date(m.foundDate)} 습득 · ${esc(m.storageName)}</p><button class="text-button" data-action="item" data-id="${esc(m.itemId)}">물품 자세히 보기 ↗</button>${isAdmin() ? ` <button class="text-button" data-action="return-direct" data-id="${esc(m.itemId)}" data-report="${esc(m.reportId)}">반환 승인</button>` : ''}</div></article>`).join('')}` : empty('아직 연결된 후보가 없어요', '분실 신고를 남기면 같은 종류의 물품 중 분실일 이후에 습득된 물건을 안내해 드려요.', '<button class="primary-button" data-action="navigate" data-view="report">분실 신고 남기기 →</button>');
}

function reportTable(reports) {
  return reports.length ? `<div class="table-wrap"><table><thead><tr><th>신고 번호</th><th>물품 이름</th><th>분실일</th><th>상태</th><th>관리</th></tr></thead><tbody>${reports.map(r => `<tr><td>${esc(r.id)}</td><td title="${esc(r.description)}">${esc(r.title)}</td><td>${date(r.lostDate)}</td><td>${statusPill(r.status)}</td><td>${r.status === '찾는중' ? `<button class="text-button" data-action="cancel-report" data-id="${esc(r.id)}">신고 취소</button>` : '—'}</td></tr>`).join('')}</tbody></table></div>` : empty('등록한 분실 신고가 없어요', '잃어버린 물건의 특징을 등록하고 매칭 후보를 살펴보세요.');
}
async function renderMyPage(request) {
  $('#main').innerHTML = `${pageTitle('MY LOST & FOUND JOURNEY', '나의 분실물 여정', '내가 등록한 신고와 습득물의 진행 상황을 한눈에 확인하세요.')}${!state.session.authenticated ? requireLogin() : '<div id="my-results"><div class="loading-line"></div></div>'}`;
  if (!state.session.authenticated) return;
  const result = await api('/me');
  if (request !== state.requestNumber) return;
  $('#my-results').innerHTML = `<div class="panel"><div class="row between"><div class="user-summary"><span class="avatar">${esc(result.member.name?.slice(0, 1) || '나')}</span><div><h2>${esc(result.member.name)}님, 안녕하세요.</h2><p>${esc(result.member.id)} · ${esc(result.member.grade)} · 노쇼 ${num(result.member.noShowCount)}회</p></div></div><button class="secondary-button small-button" data-action="logout">로그아웃</button></div><div class="mini-stats"><div class="mini-stat"><strong>${num(result.lostCount)}</strong><span>나의 분실 신고</span></div><div class="mini-stat"><strong>${num(result.foundCount)}</strong><span>나의 습득물 접수</span></div></div></div><div class="section-heading"><h2>분실 신고 내역</h2><button class="text-button" data-action="navigate" data-view="matches">매칭 후보 확인 ↗</button></div>${reportTable(result.reports)}<div class="section-heading mt-20"><h2>습득물 접수 내역</h2></div>${result.foundItems.length ? `<div class="item-grid">${result.foundItems.map(itemCard).join('')}</div>` : empty('접수한 습득물이 없어요', '누군가의 소중한 물건을 발견했다면 습득물 접수를 남겨주세요.')}`;
}

const queryTitles = ['노선 · 기간 검색', '보관소 재고 통계', '장기 미수령 물품', '카테고리 복합 검색', '회원별 신고 이력', '노쇼 회원 신고', '분실 · 습득 매칭', '교통수단별 통계', '보관소 이관 이력'];
const queryDescriptions = ['노선과 날짜 조건을 결합하고 물품 · 카테고리 · 보관소를 JOIN하여 보관 중인 물건을 검색합니다.', 'GROUP BY와 HAVING으로 설정한 수량 이상 보관 중인 보관소를 찾습니다.', 'Oracle의 현재 날짜에서 180일 이상 지난 보관 중인 물품을 조회합니다. 폐기는 별도의 관리자 승인으로만 실행됩니다.', '대분류와 보관소 주소를 함께 필터링하는 복합 JOIN 검색입니다.', '스칼라 서브쿼리로 회원별 분실 신고 수와 습득물 접수 수를 각각 집계합니다.', '노쇼 횟수가 1회 이상인 모든 회원을 조회합니다. 주의 등급과 경고 등급을 모두 포함합니다.', '같은 카테고리이고 분실일보다 늦게 습득된 보관 물품을 후보로 연결합니다. 소유권 확정 결과는 아닙니다.', '버스 · 지하철 등 교통수단별 습득물 접수 건수를 집계합니다.', '같은 보관소 테이블을 출발지와 도착지 역할로 각각 JOIN해 물품의 이동 이력을 보여줍니다.'];
async function renderAdmin(request) {
  $('#main').innerHTML = `${pageTitle('OPERATIONS & DATABASE', '연결을 관리하는 공간', 'Oracle 저장 프로시저, 자동 트리거, 검색 질의를 실제 데이터로 확인하세요.')}${!isAdmin() ? empty('관리자 전용 공간입니다', '관리자 계정으로 로그인하면 운영 기능과 DB 검증 결과를 확인할 수 있어요.', '<button class="primary-button" data-action="login">로그인하기</button>') : `<div class="section-tabs">${[['database', 'DB 상태 · 프로시저'], ['queries', '9가지 SQL 검색'], ['audit', '트리거 실행 기록'], ['reports', '전체 분실 신고']].map(([id, name]) => `<button class="query-button ${state.adminTab === id ? 'active' : ''}" data-action="admin-tab" data-tab="${id}">${name}</button>`).join('')}</div><div id="admin-content"><div class="loading-line"></div></div>`}`;
  if (!isAdmin()) return;
  if (state.adminTab === 'queries') return renderQueries(request);
  if (state.adminTab === 'audit') {
    const data = await api('/admin/audit');
    if (request !== state.requestNumber) return;
    $('#admin-content').innerHTML = `<div class="notice mb-20">습득물 등록 · 변경 · 삭제가 일어나면 Oracle 트리거가 감사 이력과 보관 수량을 자동 반영합니다. 삭제된 물품의 감사 기록도 남습니다.</div><div class="section-heading"><h2>최근 트리거 실행 기록<small>최대 100건</small></h2><button class="secondary-button small-button" data-action="refresh">새로고침</button></div>${auditTable(data.items)}`;
  } else if (state.adminTab === 'reports') {
    const data = await api('/reports');
    if (request !== state.requestNumber) return;
    $('#admin-content').innerHTML = `<div class="section-heading"><h2>전체 분실 신고<small>${num(data.items.length)}건</small></h2></div>${reportTable(data.items)}`;
  } else {
    const data = await api('/admin/database');
    if (request !== state.requestNumber) return;
    connection(true);
    $('#admin-content').innerHTML = `<div class="panel"><div class="section-heading"><div><h2>실제 Oracle 연결 확인</h2><p>서버가 JDBC 메타데이터와 Oracle 카탈로그를 직접 조회한 결과입니다.</p></div><span class="pill">${esc(data.databaseProduct)}</span></div><div class="notice ${data.errors.length ? 'error' : ''}">스키마 <strong>${esc(data.schema)}</strong> · ${esc(data.databaseVersion)}<br>보관 수량 일치: <strong>${data.inventoryConsistent ? '정상' : '불일치 — 재계산 필요'}</strong> · PL/SQL 컴파일 오류: <strong>${num(data.errors.length)}건</strong></div></div><div class="two-column"><div class="panel"><div class="section-heading"><h2>릴레이션 인스턴스</h2></div><div class="table-wrap"><table><thead><tr><th>테이블</th><th>행 수</th></tr></thead><tbody>${data.tables.map(t => `<tr><td>${esc(t.name)}</td><td>${num(t.count)}</td></tr>`).join('')}</tbody></table></div></div><div class="panel"><div class="section-heading"><h2>프로시저 · 트리거</h2></div><div class="table-wrap"><table><thead><tr><th>객체</th><th>종류</th><th>상태</th></tr></thead><tbody>${data.objects.map(o => `<tr><td>${esc(o.name)}</td><td>${esc(o.type)}</td><td><span class="pill ${o.status !== 'VALID' ? 'orange' : ''}">${esc(o.status)}</span></td></tr>`).join('')}</tbody></table></div></div></div>${data.errors.length ? `<div class="panel"><h3>컴파일 오류</h3><pre class="code-block">${esc(JSON.stringify(data.errors, null, 2))}</pre></div>` : ''}<div class="two-column"><div class="panel"><div class="section-heading"><h2>보관 재고 재계산</h2>${icon('database')}</div><p class="query-explanation">저장 프로시저 <span class="inline-code">SP_REBUILD_INVENTORY</span>를 CallableStatement로 실행하여 모든 보관소의 수량을 실제 보관 물품 수와 맞춥니다.</p><button class="primary-button" data-action="rebuild">프로시저 실행 →</button></div><div class="panel"><div class="section-heading"><h2>노쇼 기록</h2>${icon('user')}</div><p class="query-explanation"><span class="inline-code">SP_RECORD_NOSHOW</span>가 횟수를 증가시키면 회원 등급 트리거가 주의 · 경고 등급을 자동 반영합니다.</p><form id="no-show-form" class="row"><input name="memberId" required maxlength="30" placeholder="회원 ID · 예) user02" aria-label="노쇼 회원 ID"><button class="secondary-button" type="submit">1회 기록</button></form></div></div><div class="notice">물품 이관 · 반환 · 폐기는 습득물 상세 화면에서 실행할 수 있습니다. 각 작업은 저장 프로시저 호출과 트랜잭션으로 처리되며, 감사 기록에서 자동 트리거 결과를 확인할 수 있습니다.</div>`;
  }
}
function auditTable(items) {
  return items.length ? `<div class="table-wrap"><table><thead><tr><th>감사 번호</th><th>물품</th><th>연산</th><th>처리 상태</th><th>보관소</th><th>수행자</th><th>실행 시각</th></tr></thead><tbody>${items.map(a => `<tr><td>${esc(a.id)}</td><td>${esc(a.itemId)}</td><td><span class="pill ${a.operation === 'DELETE' ? 'orange' : ''}">${esc(a.operation)}</span></td><td>${esc(a.oldStatus || '—')} → ${esc(a.newStatus || '—')}</td><td>${esc(a.oldStorageId || '—')} → ${esc(a.newStorageId || '—')}</td><td>${esc(a.actorId || '—')}</td><td>${dateTime(a.changedAt)}</td></tr>`).join('')}</tbody></table></div>` : empty('아직 실행 기록이 없어요', '습득물을 등록하거나 수정하면 트리거가 감사 기록을 자동 생성합니다.');
}
function queryFields(number) {
  const p = state.queryParams;
  if (number === 1) return `<label class="field"><span>노선</span><select name="routeId">${routeOptions(p.routeId || 'B110', false)}</select></label><label class="field"><span>시작일</span><input type="date" name="from" value="${esc(p.from || '2026-05-01')}"></label><label class="field"><span>종료일</span><input type="date" name="to" value="${esc(p.to || '2026-05-31')}"></label>`;
  if (number === 2) return `<label class="field"><span>최소 보관 개수</span><input type="number" min="0" max="10000" name="minimum" value="${esc(p.minimum || 2)}"></label>`;
  if (number === 4) return `<label class="field"><span>물품 대분류</span><input name="major" value="${esc(p.major || '전자기기')}" maxlength="60"></label><label class="field"><span>보관소 주소</span><input name="address" value="${esc(p.address || '부산진구')}" maxlength="100"></label>`;
  if (number === 5) return `<label class="field"><span>회원 ID</span><input name="memberId" value="${esc(p.memberId || 'user01')}" maxlength="30"></label>`;
  if (number === 9) return `<label class="field"><span>물품 ID</span><input name="itemId" value="${esc(p.itemId || 'F1003')}" maxlength="30"></label>`;
  return '';
}
async function renderQueries(request) {
  const n = state.queryNumber;
  $('#admin-content').innerHTML = `<div class="section-tabs">${queryTitles.map((t, i) => `<button class="query-button ${n === i + 1 ? 'active' : ''}" data-action="query" data-number="${i + 1}">${String(i + 1).padStart(2, '0')}. ${t}</button>`).join('')}</div><div class="panel"><div class="section-heading"><h2>${String(n).padStart(2, '0')}. ${queryTitles[n - 1]}</h2><span class="label">LIVE ORACLE QUERY</span></div><p class="query-explanation">${queryDescriptions[n - 1]}</p><form id="query-form" class="query-form">${queryFields(n)}<button class="primary-button small-button" type="submit">질의 실행 →</button></form><div id="query-result"><div class="loading-line"></div></div></div>`;
  const data = await api(`/admin/queries/${n}?${new URLSearchParams(state.queryParams)}`);
  if (request !== state.requestNumber || state.adminTab !== 'queries' || state.queryNumber !== n) return;
  $('#query-result').innerHTML = `<div class="results-toolbar"><span>실행 결과 <strong>${num(data.rows.length)}</strong>건</span><span>PreparedStatement · 실제 DB 결과</span></div>${data.rows.length ? `<div class="table-wrap"><table><thead><tr>${data.columns.map(c => `<th>${esc(c)}</th>`).join('')}</tr></thead><tbody>${data.rows.map(row => `<tr>${data.columns.map(c => `<td>${esc(row[c] ?? '—')}</td>`).join('')}</tr>`).join('')}</tbody></table></div>` : empty('조회 결과가 없습니다', '입력 조건을 바꾸거나 예시 데이터의 상태를 확인해 주세요.')}<details class="mt-20"><summary class="text-button">실제 실행 SQL 보기</summary><pre class="code-block">${esc(data.sql)}</pre></details>`;
}

function openModal(title, subtitle, content) {
  $('#modal-content').innerHTML = `<div class="modal-header"><div><h2 id="modal-title">${esc(title)}</h2>${subtitle ? `<p>${esc(subtitle)}</p>` : ''}</div><button class="icon-button" data-action="close-modal" aria-label="닫기">×</button></div><div class="modal-body">${content}</div>`;
  if (!$('#modal').open) $('#modal').showModal();
}
function closeModal() { $('#modal').close(); }
function showLogin() {
  openModal('다시 만나는 길에 함께해요', '로그인하고 나의 신고 내역과 매칭 후보를 확인하세요.', `<form id="login-form"><div class="form-grid"><label class="field full"><span>아이디</span><input name="username" required autocomplete="username" maxlength="30" placeholder="아이디를 입력하세요"></label><label class="field full"><span>비밀번호</span><input name="password" type="password" required autocomplete="current-password" placeholder="비밀번호를 입력하세요"></label></div><div id="login-error"></div><div class="form-actions"><button class="primary-button" type="submit">로그인 →</button></div></form><div class="login-note"><strong>과제 시연용 계정</strong><br>일반 회원 <button data-action="fill-login" data-kind="user">user01 / User2026!</button><br>관리자 <button data-action="fill-login" data-kind="admin">admin / Admin2026!</button><br>공개된 예시 계정입니다. 실제 개인정보는 입력하지 마세요.</div>`);
}
async function showAccount() {
  if (!state.session.authenticated) return showLogin();
  openModal(`${state.session.displayName || state.session.username}님, 반가워요`, `${state.session.username} · ${isAdmin() ? '관리자' : '일반 회원'}`, `<div class="notice mb-20">나의 신고 내역과 매칭 후보를 확인하고 분실물 여정을 이어가세요.</div><div class="form-actions"><button class="secondary-button" data-action="logout">로그아웃</button><button class="primary-button" data-action="account-page">마이페이지 →</button></div>`);
}
function guide() {
  openModal('조금 더 가까이, 다시 만남', '대중교통 통합 분실물센터 이용 안내', `<div class="guide-step"><span>01</span><div><h3>기억나는 단서로 검색해요</h3><p>물품 종류, 탑승 노선, 습득 날짜를 조합해 찾아보세요. 물품 그림은 실제 사진이 아닌 예시 일러스트입니다.</p></div></div><div class="guide-step"><span>02</span><div><h3>분실 신고를 남겨주세요</h3><p>로그인 후 물품의 특징과 분실 날짜를 등록하면 같은 종류의 습득물에서 매칭 후보를 찾을 수 있어요.</p></div></div><div class="guide-step"><span>03</span><div><h3>특징을 확인하고 연결해요</h3><p>매칭은 소유권을 확정하지 않습니다. 실제 반환 전 물품의 상세 특징과 신고 내용을 확인해야 해요.</p></div></div><div class="guide-step"><span>04</span><div><h3>관리자가 반환을 승인해요</h3><p>이관과 반환 과정은 Oracle 저장 프로시저로 처리되며, 트리거가 수량과 이력을 자동으로 기록합니다.</p></div></div><div class="notice">이 웹사이트는 Oracle + Spring 과제 시연용입니다. 실제 교통기관 조회, 신고 전송, 문자·이메일 발송과 연결되어 있지 않습니다.</div>`);
}
async function showItem(id) {
  openModal('물품 정보를 불러오고 있어요', id, '<div class="loading-line"></div>');
  try {
    const data = await api(`/items/${encodeURIComponent(id)}`);
    state.selectedItem = data.item;
    const item = data.item;
    openModal(item.title, `${item.id} · ${item.major} / ${item.minor}`, `<div class="details-columns"><div class="detail-art">${artwork(item)}</div><div class="detail-info"><dl><dt>처리 상태</dt><dd>${statusPill(item.status)}</dd><dt>습득 날짜</dt><dd>${date(item.foundDate)}</dd><dt>발견 노선</dt><dd>${esc(item.mode || '미상')} ${esc(item.routeNumber || '')}</dd><dt>색상</dt><dd>${esc(item.color || '등록되지 않음')}</dd><dt>현재 보관소</dt><dd>${esc(item.storageName)}</dd><dt>연락처</dt><dd>${esc(item.storagePhone || '등록되지 않음')}</dd></dl></div></div><div class="detail-description">${esc(item.description)}</div><p class="muted" style="font-size:10px">${esc(item.storageAddress)} · 그림은 물품 종류를 표현한 예시입니다.</p><div class="detail-section"><h3>물품의 이동 기록</h3>${data.transfers.length ? `<ol class="timeline">${data.transfers.map(t => `<li><b>${esc(t.fromStorage)} → ${esc(t.toStorage)}</b>${esc(t.reason)}<time>${dateTime(t.transferredAt)}${t.actorId ? ` · ${esc(t.actorId)}` : ''}</time></li>`).join('')}</ol>` : '<p class="muted" style="font-size:11px">보관소 이관 기록이 없습니다.</p>'}</div>${!state.session.authenticated ? '<div class="notice mt-20">내 물건과 비슷하다면 로그인 후 분실 신고를 등록하고 특징을 비교해 보세요.</div>' : !isAdmin() ? '<div class="notice mt-20">매칭 후보는 소유권 확인 결과가 아닙니다. 반환은 관리자의 확인과 승인이 필요합니다.</div>' : ''}${isAdmin() ? `<div class="detail-actions">${item.status === '보관중' ? `<button class="primary-button small-button" data-action="return-item" data-id="${esc(id)}">반환 승인</button><button class="secondary-button small-button" data-action="transfer-item" data-id="${esc(id)}">보관소 이관</button><button class="secondary-button small-button" data-action="edit-item" data-id="${esc(id)}">정보 수정</button><button class="danger-button small-button" data-action="dispose-item" data-id="${esc(id)}">장기 물품 폐기</button><button class="danger-button small-button" data-action="delete-item" data-id="${esc(id)}">접수 삭제</button>` : '<span class="muted" style="font-size:11px">처리가 완료된 물품은 변경할 수 없습니다.</span>'}</div><div class="detail-section"><h3>자동 트리거 감사 기록</h3>${auditTable(data.audit)}</div>` : ''}`);
  } catch (error) { openModal('정보를 불러오지 못했어요', id, `<div class="notice error">${esc(error.message)}</div>`); }
}
async function transferItem(id) {
  const item = state.selectedItem;
  openModal('보관소 이관', `${item?.title || id} · SP_TRANSFER_ITEM`, `<div class="notice mb-20">물품을 다른 보관소로 이동합니다. 이관 이력과 각 보관소의 수량이 한 트랜잭션으로 반영됩니다.</div><form id="transfer-form" data-id="${esc(id)}"><div class="form-grid"><label class="field full"><span>도착 보관소 *</span><select name="toStorageId" required><option value="">도착 보관소 선택</option>${state.lookups.storages.filter(s => s.id !== item?.storageId).map(s => option(s.id, s.name, '')).join('')}</select></label><label class="field full"><span>이관 사유 *</span><textarea name="reason" required maxlength="300" placeholder="예) 장기 보관에 따른 통합 센터 이관"></textarea></label></div><div class="form-actions"><button class="secondary-button" type="button" data-action="item" data-id="${esc(id)}">뒤로</button><button class="primary-button" type="submit">이관 실행 →</button></div></form>`);
}
async function returnItem(id, selectedReport = '') {
  openModal('반환할 분실 신고를 확인해요', 'SP_RETURN_ITEM · 소유권 확인 후 승인', '<div class="loading-line"></div>');
  try {
    const [detail, result] = await Promise.all([api(`/items/${encodeURIComponent(id)}`), api('/reports')]);
    const item = detail.item;
    state.selectedItem = item;
    const reports = result.items.filter(r => r.status === '찾는중' && r.categoryId === item.categoryId && r.lostDate <= item.foundDate);
    openModal('물품 반환 승인', `${item.title} · ${id}`, `<div class="notice warn mb-20">실제 물품 특징과 신고 내용을 비교해 소유권을 확인한 뒤 승인하세요. 승인하면 습득물은 ‘반환완료’, 분실 신고는 ‘매칭완료’로 함께 변경됩니다.</div>${reports.length ? `<form id="return-form" data-id="${esc(id)}"><label class="field"><span>연결할 분실 신고 *</span><select name="reportId" required><option value="">분실 신고 선택</option>${reports.map(r => option(r.id, `${r.id} · ${r.memberName || r.memberId} · ${r.title} (${date(r.lostDate)})`, selectedReport)).join('')}</select></label><div class="form-actions"><button type="button" class="secondary-button" data-action="item" data-id="${esc(id)}">뒤로</button><button type="submit" class="primary-button">반환 승인 →</button></div></form>` : empty('반환할 수 있는 신고가 없어요', '같은 카테고리이며 분실일이 습득일보다 늦지 않은 ‘찾는중’ 신고가 필요합니다.')}`);
  } catch (error) { openModal('반환 정보를 확인하지 못했어요', id, `<div class="notice error">${esc(error.message)}</div>`); }
}
function editItem(id) {
  openModal('습득물 정보 수정', `${id} · 수정 결과는 트리거 감사 기록에 남습니다.`, `<form id="edit-form" data-id="${esc(id)}">${reportFields('found', state.selectedItem)}<div class="form-actions"><button class="secondary-button" type="button" data-action="item" data-id="${esc(id)}">뒤로</button><button class="primary-button" type="submit">수정 저장 →</button></div></form>`);
}
function confirmAction(kind, id) {
  const descriptions = {
    dispose: ['장기 보관 물품 폐기', '습득일로부터 180일 이상 지난 보관 중인 물품만 폐기할 수 있습니다. 물품 상태가 ‘폐기’로 변경되고 재고 수량과 감사 이력이 자동 반영됩니다.', '폐기 실행'],
    delete: ['습득물 접수 삭제', '입력 오류 접수를 삭제합니다. 이관 또는 반환 이력이 있는 물품은 삭제할 수 없습니다. 물품 정보가 삭제되어도 트리거 감사 기록은 유지됩니다.', '접수 삭제'],
    cancel: ['분실 신고 취소', '이 분실 신고를 취소하면 매칭 후보에서 제외됩니다. 이미 매칭이 완료된 신고는 취소할 수 없습니다.', '신고 취소']
  };
  const [title, description, action] = descriptions[kind];
  openModal(title, id, `<div class="notice warn">${description}</div><div class="form-actions"><button class="secondary-button" data-action="close-modal">닫기</button><button class="danger-button" data-action="confirm-mutation" data-kind="${kind}" data-id="${esc(id)}">${action}</button></div>`);
}

async function refreshSession() { state.session = await api('/session'); renderNav(); }
async function runMutation(button, work, after) {
  if (button?.disabled) return;
  if (button) button.disabled = true;
  try { const data = await work(); toast(data.message || '처리했습니다.'); if (after) await after(data); }
  catch (error) { toast(error.message, true); }
  finally { if (button?.isConnected) button.disabled = false; }
}
function formObject(form) { return Object.fromEntries(new FormData(form).entries()); }
async function submitForm(event) {
  const form = event.target;
  if (!(form instanceof HTMLFormElement)) return;
  event.preventDefault();
  const data = formObject(form);
  const button = $('button[type="submit"]', form);
  if (form.id === 'search-form') {
    if (data.from && data.to && data.from > data.to) return toast('시작일이 종료일보다 늦습니다.', true);
    Object.assign(state.filters, data, { page: 0 });
    return renderView();
  }
  if (form.id === 'login-form') {
    button.disabled = true;
    $('#login-error').innerHTML = '';
    try {
      await api('/login', { method: 'POST', body: new URLSearchParams(data) });
      await refreshSession();
      closeModal();
      toast(`${state.session.displayName || state.session.username}님, 반가워요.`);
      await renderView();
    } catch (error) { $('#login-error').innerHTML = `<div class="notice error mt-20">${esc(error.message)}</div>`; }
    finally { if (button.isConnected) button.disabled = false; }
    return;
  }
  if (form.id === 'report-form') {
    const found = form.dataset.kind === 'found';
    if (!data.routeId) data.routeId = null;
    return runMutation(button, () => post(found ? '/items' : '/reports', data), async result => { toast(`접수 번호: ${result.id}`); if (found) { location.hash = 'search'; await showItem(result.id); } else location.hash = 'mypage'; });
  }
  if (form.id === 'transfer-form') return runMutation(button, () => post(`/items/${encodeURIComponent(form.dataset.id)}/transfer`, data), async () => { await showItem(form.dataset.id); await refreshData(); });
  if (form.id === 'return-form') return runMutation(button, () => post(`/items/${encodeURIComponent(form.dataset.id)}/return`, data), async () => { await showItem(form.dataset.id); await refreshData(); });
  if (form.id === 'edit-form') {
    if (!data.routeId) data.routeId = null;
    return runMutation(button, () => api(`/items/${encodeURIComponent(form.dataset.id)}`, { method: 'PUT', body: JSON.stringify(data) }), async () => { await showItem(form.dataset.id); await refreshData(); });
  }
  if (form.id === 'no-show-form') return runMutation(button, () => post(`/admin/members/${encodeURIComponent(data.memberId.trim())}/no-show`), async () => { await renderView(); });
  if (form.id === 'query-form') { state.queryParams = data; return renderView(); }
}
async function refreshData() {
  try { state.lookups = await api('/lookups'); await renderView(); }
  catch (error) { toast(error.message, true); }
}

async function handleAction(event) {
  const button = event.target.closest('[data-action]');
  if (!button || button.disabled) return;
  const action = button.dataset.action;
  const id = button.dataset.id;
  if (action === 'navigate') { location.hash = button.dataset.view; return; }
  if (action === 'login') return showLogin();
  if (action === 'close-modal') return closeModal();
  if (action === 'refresh') return renderView();
  if (action === 'account-page') { closeModal(); location.hash = 'mypage'; return; }
  if (action === 'fill-login') { const admin = button.dataset.kind === 'admin'; $('#login-form [name="username"]').value = admin ? 'admin' : 'user01'; $('#login-form [name="password"]').value = admin ? 'Admin2026!' : 'User2026!'; return; }
  if (action === 'logout') return runMutation(button, () => post('/logout'), async () => { await refreshSession(); closeModal(); location.hash = 'search'; await renderView(); });
  if (action === 'category') { state.filters.categoryId = id; state.filters.page = 0; return renderView(); }
  if (action === 'reset-search') { state.filters = { q: '', categoryId: '', routeId: '', storageId: '', mode: '', status: '보관중', from: '', to: '', page: 0, size: 12 }; return renderView(); }
  if (action === 'page') { state.filters.page = Number(button.dataset.page); await renderView(); $('#search-heading')?.scrollIntoView({ behavior: 'smooth', block: 'start' }); return; }
  if (action === 'storage-search') { state.filters.storageId = id; state.filters.page = 0; location.hash = 'search'; return; }
  if (action === 'item') return showItem(id);
  if (action === 'report-kind') {
    const kind = button.dataset.kind;
    document.querySelectorAll('[data-action="report-kind"]').forEach(b => b.classList.toggle('active', b === button));
    $('#report-form').dataset.kind = kind;
    $('#report-form').innerHTML = `${reportFields(kind)}<div class="form-actions"><button type="reset" class="secondary-button">다시 작성</button><button type="submit" class="primary-button">${kind === 'found' ? '습득물 접수' : '분실 신고 등록'} →</button></div>`;
    $('#report-form-title').textContent = kind === 'found' ? '습득물 접수' : '분실 신고 등록';
    $('#report-form-description').textContent = kind === 'found' ? '발견한 물품의 특징과 접수 보관소를 남겨주세요.' : '기억나는 특징을 자세히 남겨주세요. 매칭 후보를 찾는 데 도움이 됩니다.';
    return;
  }
  if (action === 'admin-tab') { state.adminTab = button.dataset.tab; return renderView(); }
  if (action === 'query') { state.queryNumber = Number(button.dataset.number); state.queryParams = {}; return renderView(); }
  if (action === 'rebuild') return runMutation(button, () => post('/admin/rebuild-inventory'), async data => { toast(`재계산한 보관소: ${num(data.changed)}개`); await refreshData(); });
  if (action === 'transfer-item') return transferItem(id);
  if (action === 'return-item') return returnItem(id);
  if (action === 'return-direct') return returnItem(id, button.dataset.report);
  if (action === 'edit-item') return editItem(id);
  if (action === 'dispose-item') return confirmAction('dispose', id);
  if (action === 'delete-item') return confirmAction('delete', id);
  if (action === 'cancel-report') return confirmAction('cancel', id);
  if (action === 'confirm-mutation') {
    const kind = button.dataset.kind;
    return runMutation(button, () => kind === 'delete' ? api(`/items/${encodeURIComponent(id)}`, { method: 'DELETE' }) : post(kind === 'cancel' ? `/reports/${encodeURIComponent(id)}/cancel` : `/items/${encodeURIComponent(id)}/dispose`), async () => { closeModal(); await refreshData(); });
  }
}

document.addEventListener('click', event => { handleAction(event).catch(error => toast(error.message, true)); });
document.addEventListener('submit', event => { submitForm(event).catch(error => toast(error.message, true)); });
window.addEventListener('hashchange', () => { renderView(); window.scrollTo({ top: 0, behavior: 'instant' }); });
$('#account-button').addEventListener('click', showAccount);
$('#guide-button').addEventListener('click', guide);
$('#menu-button').addEventListener('click', () => { if ($('#sidebar').classList.contains('open')) return closeMenu(); $('#sidebar').classList.add('open'); $('#menu-button').setAttribute('aria-expanded', 'true'); const overlay = document.createElement('div'); overlay.className = 'mobile-overlay'; overlay.addEventListener('click', closeMenu); document.body.appendChild(overlay); });
$('#modal').addEventListener('click', event => { if (event.target === $('#modal')) { const rect = $('#modal').getBoundingClientRect(); if (event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom) closeModal(); } });

async function init() {
  try {
    const [session, lookups] = await Promise.all([api('/session'), api('/lookups')]);
    state.session = session;
    state.lookups = lookups;
    connection(true);
    await renderView();
  } catch (error) {
    connection(false);
    renderNav();
    $('#main').innerHTML = `${pageTitle('WAITING FOR A CONNECTION', '연결을 준비하고 있어요', 'Spring 서버와 Oracle DB의 실행 상태를 확인해 주세요.')}<div class="notice error mb-20">${esc(error.message)}</div>${empty('서버에 연결할 수 없어요', '실제 데이터에 연결한 뒤에만 분실물 목록을 표시합니다.', '<button class="primary-button" data-action="reload">다시 연결</button>')}`;
    document.querySelector('[data-action="reload"]').addEventListener('click', () => location.reload());
  }
}
init();
