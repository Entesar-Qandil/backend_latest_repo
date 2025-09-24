const API = '/api/favorites';

function token() {
    return localStorage.getItem('jwt') || '';
}

async function req(url, options = {}) {
    const headers = Object.assign(
        {'Content-Type': 'application/json'},
        (token() ? {Authorization: `Bearer ${token()}`} : {})
    );
    const res = await fetch(url, Object.assign({headers}, options));
    if (!res.ok) {
        const msg = (await res.text()) || res.statusText;
        throw new Error(msg);
    }
    const ct = res.headers.get('content-type') || '';
    return ct.includes('application/json') ? res.json() : res.text();
}

export async function login(email, password) {
    const r = await req('/auth/login', {method: 'POST', body: JSON.stringify({email, password})});
    localStorage.setItem('jwt', r.token);
    return r;
}

export async function signup(email, password) {
    const r = await req('/auth/signup', {method: 'POST', body: JSON.stringify({email, password})});
    localStorage.setItem('jwt', r.token);
    return r;
}

export function logout() {
    localStorage.removeItem('jwt');
}

export async function me() {
    if (!token()) throw new Error('no token');
    return req('/auth/me');
}

export async function listFavorites() {
    return req(API);
}

export async function createFavorite(catId) {
    return req(API, {method: 'POST', body: JSON.stringify({catId})});
}

export async function deleteFavorite(id) {
    return req(`${API}/${id}`, {method: 'DELETE'});
}

export async function updateFavorite(id, catId) {
    return req(`${API}/${id}`, {method: 'PUT', body: JSON.stringify({catId})});
}
