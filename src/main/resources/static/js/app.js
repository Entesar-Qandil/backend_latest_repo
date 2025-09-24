import {listFavorites, createFavorite, deleteFavorite, login, signup, logout, me} from './api.js';

const API_LIST = 'https://cataas.com/api/cats';
const API_IMG = id => `https://cataas.com/cat/${id}`;

const viewEl = document.getElementById('view');
const gridEl = viewEl.querySelector('.grid');
const prevBtn = document.getElementById('prev');
const nextBtn = document.getElementById('next');
const linkBrowse = document.getElementById('link-browse');
const linkFav = document.getElementById('link-fav');

const emailEl = document.getElementById('email');
const passEl = document.getElementById('password');
const btnLogin = document.getElementById('btn-login');
const btnSignup = document.getElementById('btn-signup');
const btnLogout = document.getElementById('btn-logout');
const authMsg = document.getElementById('auth-msg');

const state = {
    route: routeFromHash(location.hash),
    page: 1,
    favPage: 1,
    hasNext: true,
    loading: false,
    reqId: 0,
    lastSize: 0,
    favSet: new Set(),
    favMap: new Map()
};

const sessionKey = 'catalog.pages.v1';
const sessionCache = JSON.parse(sessionStorage.getItem(sessionKey) || '{}');
let controller = null;

const BREAKPOINTS = {'': 0, sm: 576, md: 768, lg: 992, xl: 1200, xxl: 1400};

window.addEventListener('hashchange', () => {
    state.route = routeFromHash(location.hash);
    if (state.route === 'browse') state.page = 1; else state.favPage = 1;
    render();
});

function routeFromHash(h) {
    return h.startsWith('#/favorites') ? 'favorites' : 'browse';
}

function setActiveLink() {
    if (state.route === 'browse') {
        linkBrowse.setAttribute('aria-current', 'page');
        linkFav.removeAttribute('aria-current');
    } else {
        linkFav.setAttribute('aria-current', 'page');
        linkBrowse.removeAttribute('aria-current');
    }
}

function getColumnsFromGrid(el) {
    let bestCols = 1, bestMin = -1, w = window.innerWidth;
    el.classList.forEach(cls => {
        const m = cls.match(/^row-cols(?:-([a-z]{2,3}))?-(\d+)$/);
        if (!m) return;
        const bp = m[1] || '';
        const cols = parseInt(m[2], 10);
        const min = BREAKPOINTS[bp] ?? 0;
        if (w >= min && min > bestMin) {
            bestMin = min;
            bestCols = cols;
        }
    });
    return bestCols;
}

function getRowsPerPage() {
    return parseInt(gridEl.getAttribute('data-rows'), 10) || 2;
}

function getPageSize() {
    return getColumnsFromGrid(gridEl) * getRowsPerPage();
}

async function fetchPageIds(page) {
    const size = getPageSize();
    const key = `${page}:${size}`;
    if (sessionCache[key]) return sessionCache[key];
    if (controller) controller.abort();
    controller = new AbortController();
    const skip = (page - 1) * size;
    const url = `${API_LIST}?skip=${skip}&limit=${size}`;
    const res = await fetch(url, {signal: controller.signal});
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const data = await res.json();
    const ids = data.map(c => c.id || c._id).filter(Boolean);
    sessionCache[key] = ids;
    sessionStorage.setItem(sessionKey, JSON.stringify(sessionCache));
    return ids;
}

function skeletonCards(n) {
    const col = () => `<div class="col"><article class="card h-100" aria-busy="true"><figure class="card__media mb-0"></figure></article></div>`;
    return Array.from({length: n}, col).join('');
}

function emptyState(message, withRetry) {
    const cta = withRetry ? `<button class="pager__btn" id="retry">Retry</button>` : '';
    return `<div class="col"><div class="p-4 text-center border rounded-3 bg-white"><div class="mb-2" aria-hidden="true" style="font-size:40px">🐾</div><p class="mb-0">${message}</p>${cta ? `<div class="text-center mt-2">${cta}</div>` : ''}</div></div>`;
}

function cardHTML(id) {
    const active = state.favSet.has(id);
    return `<div class="col"><article class="card h-100"><figure class="card__media mb-0"><img loading="lazy" src="${API_IMG(id)}" alt="Cute cat ${id}"></figure><button class="fav" type="button" data-id="${id}" aria-pressed="${active ? 'true' : 'false'}">${active ? '★' : '☆'}</button></article></div>`;
}

function bindGridEvents() {
    gridEl.addEventListener('click', async (e) => {
        const btn = e.target.closest('.fav');
        if (!btn) return;
        try {
            const id = btn.dataset.id;
            const active = state.favSet.has(id);
            if (active) {
                const favId = state.favMap.get(id);
                if (!favId) return;
                await deleteFavorite(favId);
                state.favSet.delete(id);
                state.favMap.delete(id);
                btn.setAttribute('aria-pressed', 'false');
                btn.textContent = '☆';
                if (state.route === 'favorites') {
                    btn.closest('.col')?.remove();
                    if (!gridEl.children.length) renderFavorites();
                }
            } else {
                const res = await createFavorite(id);
                state.favSet.add(id);
                state.favMap.set(id, res.id);
                btn.setAttribute('aria-pressed', 'true');
                btn.textContent = '★';
            }
        } catch (err) {
            authMsg.textContent = 'Please login first';
            setTimeout(() => authMsg.textContent = '', 2500);
        }
    });

    gridEl.addEventListener('click', (e) => {
        const retry = e.target.closest('#retry');
        if (!retry) return;
        renderBrowse();
    });

    btnLogin.addEventListener('click', async () => {
        try {
            await login(emailEl.value, passEl.value);
            authState(true);
            render();
        } catch (e) {
            authMsg.textContent = 'Wrong email or password';
            setTimeout(() => authMsg.textContent = '', 2500);
        }
    });

    btnSignup.addEventListener('click', async () => {
        try {
            await signup(emailEl.value, passEl.value);
            authState(true);
            render();
        } catch (e) {
            authMsg.textContent = 'Signup failed';
            setTimeout(() => authMsg.textContent = '', 2500);
        }
    });

    btnLogout.addEventListener('click', () => {
        logout();
        authState(false);
        state.favSet.clear();
        state.favMap.clear();
        render();
    });
}

function authState(isLogged) {
    btnLogout.classList.toggle('d-none', !isLogged);
    btnLogin.classList.toggle('d-none', isLogged);
    btnSignup.classList.toggle('d-none', isLogged);
    emailEl.classList.toggle('d-none', isLogged);
    passEl.classList.toggle('d-none', isLogged);
}

async function loadFavoritesToState() {
    const list = await listFavorites();
    state.favSet = new Set(list.map(x => x.catId));
    state.favMap = new Map(list.map(x => [x.catId, x.id]));
}

async function renderBrowse() {
    const reqId = ++state.reqId;
    setActiveLink();
    const size = getPageSize();
    gridEl.innerHTML = skeletonCards(size);
    prevBtn.hidden = false;
    nextBtn.hidden = false;
    state.loading = true;
    updatePager();
    try {
        try {
            await me();
            authState(true);
            await loadFavoritesToState();
        } catch {
            authState(false);
            state.favSet.clear();
            state.favMap.clear();
        }
        const ids = await fetchPageIds(state.page);
        if (reqId !== state.reqId) return;
        state.hasNext = ids.length === size;
        gridEl.innerHTML = ids.length ? ids.map(cardHTML).join('') : emptyState('No cats found, try again.', true);
    } catch {
        if (reqId !== state.reqId) return;
        gridEl.innerHTML = emptyState('Failed to load cats.', true);
        state.hasNext = false;
    } finally {
        if (reqId !== state.reqId) return;
        state.loading = false;
        updatePager();
    }
}

async function renderFavorites() {
    setActiveLink();
    try {
        await me();
        authState(true);
    } catch {
        authState(false);
    }
    if (btnLogin.classList.contains('d-none') === false) {
        gridEl.innerHTML = emptyState('Login to see your favorites.', false);
        prevBtn.hidden = nextBtn.hidden = true;
        updatePager();
        return;
    }
    const list = await listFavorites();
    if (!list.length) {
        prevBtn.hidden = true;
        nextBtn.hidden = true;
        updatePager();
        gridEl.innerHTML = `<div class="col"><div class="p-4 text-center border rounded-3 bg-white"><div class="mb-2" aria-hidden="true" style="font-size:40px">🐾</div><p class="mb-0">No favorites yet.</p><div class="text-center mt-2"><a href="#/browse" class="pager__btn">Browse cats</a></div></div></div>`;
        return;
    }
    prevBtn.hidden = false;
    nextBtn.hidden = false;
    const size = getPageSize();
    const start = (state.favPage - 1) * size;
    const slice = list.slice(start, start + size);
    state.hasNext = start + size < list.length;
    state.favSet = new Set(list.map(x => x.catId));
    state.favMap = new Map(list.map(x => [x.catId, x.id]));
    gridEl.innerHTML = slice.map(x => cardHTML(x.catId)).join('');
    updatePager();
}

function render() {
    if (state.route === 'favorites') renderFavorites(); else renderBrowse();
}

function updatePager() {
    const pageNum = state.route === 'browse' ? state.page : state.favPage;
    prevBtn.disabled = pageNum <= 1 || state.loading;
    nextBtn.disabled = !state.hasNext || state.loading;
}

function debounce(fn, ms) {
    let t;
    return (...args) => {
        clearTimeout(t);
        t = setTimeout(() => fn.apply(null, args), ms);
    };
}

const handleResize = debounce(() => {
    const size = getPageSize();
    if (size !== state.lastSize) {
        state.lastSize = size;
        state.page = 1;
        state.favPage = 1;
        for (const k in sessionCache) delete sessionCache[k];
        sessionStorage.removeItem(sessionKey);
        render();
    }
}, 150);
window.addEventListener('resize', handleResize);

prevBtn.addEventListener('click', () => {
    if (state.loading) return;
    if (state.route === 'browse') {
        if (state.page > 1) {
            state.page--;
            renderBrowse();
        }
    } else {
        if (state.favPage > 1) {
            state.favPage--;
            renderFavorites();
        }
    }
    window.scrollTo({top: 0, behavior: 'smooth'});
});
nextBtn.addEventListener('click', () => {
    if (state.loading) return;
    if (state.route === 'browse') {
        if (state.hasNext) {
            state.page++;
            renderBrowse();
        }
    } else {
        if (state.hasNext) {
            state.favPage++;
            renderFavorites();
        }
    }
    window.scrollTo({top: 0, behavior: 'smooth'});
});

bindGridEvents();
if (!location.hash) location.hash = '#/browse';
state.lastSize = getPageSize();
render();
