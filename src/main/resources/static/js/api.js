const API = '/api/favorites';
const USER_ID = 1;

async function req(url, options = {}) {
    const res = await fetch(url, Object.assign({ headers: { 'Content-Type': 'application/json' } }, options));
    if (!res.ok) throw new Error(await res.text() || res.statusText);
    const ct = res.headers.get('content-type') || '';
    return ct.includes('application/json') ? res.json() : res.text();
}

export async function listFavorites() {
    return req(`${API}?userId=${USER_ID}`);
}

export async function createFavorite(catId) {
    return req(API, { method: 'POST', body: JSON.stringify({ catId, userId: USER_ID }) });
}

export async function deleteFavorite(id) {
    return req(`${API}/${id}`, { method: 'DELETE' });
}

export async function updateFavorite(id, catId) {
    return req(`${API}/${id}`, { method: 'PUT', body: JSON.stringify({ catId }) });
}

export const userId = USER_ID;
