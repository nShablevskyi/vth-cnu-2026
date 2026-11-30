import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { renderRosterUI, isValidMatchResult, resolveHalUrl, transferCaptain } from './main.js';

describe('HATEOAS UI Contract Tests (ua.cdu.edu.fotius.fspm.valorant)', () => {
    beforeEach(() => {
        document.body.innerHTML = `
            <div id="auth-box"></div>
            <div id="user-select"></div>
            <div id="roster-header"></div>
            <div id="agents-grid"></div>
            <div id="hateoas-actions"></div>
        `;
    });

    it('GIVEN Roster response WITH _links.lock_in THEN renders Lock In button in DOM', () => {
        const mockRoster = {
            id: "r-101", mapName: "Ascent", status: "DRAFT", members: [],
            _links: { lock_in: { href: "/api/v1/rosters/r-101/lock", method: "POST" } }
        };
        renderRosterUI(mockRoster);
        const lockBtn = document.getElementById('lock-btn');
        expect(lockBtn).not.toBeNull();
        expect(lockBtn.textContent).toBe('LOCK IN ROSTER');
    });

    it("GIVEN null roster with reason 'unauthenticated' THEN shows Not Logged In prompt and pulses auth-box", () => {
        renderRosterUI(null, 'unauthenticated');
        const header = document.getElementById('roster-header');
        expect(header.textContent).toMatch(/Not Logged In/i);
        const gotoBtn = document.getElementById('goto-login-btn');
        expect(gotoBtn).not.toBeNull();
        expect(document.getElementById('auth-box').className).toMatch(/animate-pulse/);
    });

    it("GIVEN null roster with reason 'error' THEN clears any pulse and shows no login prompt", () => {
        renderRosterUI(null, 'error');
        const header = document.getElementById('roster-header');
        expect(header.innerHTML).toBe('');
        expect(document.getElementById('auth-box').className).not.toMatch(/animate-pulse/);
    });

    it('GIVEN authenticated roster THEN clears auth-box pulse left over from a prior prompt', () => {
        renderRosterUI(null, 'unauthenticated');
        expect(document.getElementById('auth-box').className).toMatch(/animate-pulse/);
        const mockRoster = {
            id: "r-101", mapName: "Ascent", status: "DRAFT", members: [],
            _links: {}
        };
        renderRosterUI(mockRoster);
        expect(document.getElementById('auth-box').className).not.toMatch(/animate-pulse/);
    });

    it('GIVEN ARCHIVED roster THEN renders UNARCHIVE ROSTER button', () => {
        const mockRoster = {
            id: "r-101", mapName: "Ascent", status: "ARCHIVED", members: [],
            _links: { unarchive: { href: "/api/v1/rosters/r-101/unarchive", method: "POST" } }
        };
        renderRosterUI(mockRoster);
        const unarchiveBtn = Array.from(document.querySelectorAll('button')).find(b => b.textContent === 'UNARCHIVE ROSTER');
        expect(unarchiveBtn).not.toBeNull();
        expect(unarchiveBtn.className).toContain('bg-blue-600');
    });

    it('GIVEN DRAFT roster THEN does NOT render UNARCHIVE ROSTER button', () => {
        const mockRoster = {
            id: "r-101", mapName: "Ascent", status: "DRAFT", members: [],
            _links: {}
        };
        renderRosterUI(mockRoster);
        const unarchiveBtn = Array.from(document.querySelectorAll('button')).find(b => b.textContent === 'UNARCHIVE ROSTER');
        expect(unarchiveBtn).toBeUndefined();
    });

    it('GIVEN empty DRAFT roster (members: []) THEN renders 5 EMPTY slot placeholders', () => {
        const mockRoster = {
            id: "r-101", mapName: "Ascent", status: "DRAFT", members: [],
            _links: { self: { href: "/api/v1/rosters/r-101", method: "GET" } }
        };
        renderRosterUI(mockRoster);
        const grid = document.getElementById('agents-grid');
        expect(grid.innerHTML).toContain('SLOT #1 EMPTY');
        expect(grid.innerHTML).toContain('SLOT #5 EMPTY');
    });

    it('GIVEN roster response with MISSING members field (malformed) THEN does not crash and renders empty slots', () => {
        const malformedRoster = {
            id: "r-101", mapName: "Ascent", status: "DRAFT",
            _links: { self: { href: "/api/v1/rosters/r-101", method: "GET" } }
        };
        expect(() => renderRosterUI(malformedRoster)).not.toThrow();
        expect(document.getElementById('agents-grid').innerHTML).toContain('SLOT #1 EMPTY');
    });
});

describe('Match submission result validation (no false success card)', () => {
    it('GIVEN a well-formed result THEN it is valid', () => {
        expect(isValidMatchResult({ matchId: 'm-1', deltaRR: 17, tierStatus: 'MAINTAINED' })).toBe(true);
    });

    it('GIVEN negative deltaRR THEN still valid', () => {
        expect(isValidMatchResult({ deltaRR: -12, tierStatus: 'DEMOTE' })).toBe(true);
    });

    it('GIVEN error body (no deltaRR/tierStatus) THEN invalid -> must NOT render green', () => {
        const errorBody = { _embedded: { errors: [{ message: 'Roster must be LOCKED' }] } };
        expect(isValidMatchResult(errorBody)).toBe(false);
    });

    it('GIVEN deltaRR missing or non-numeric THEN invalid', () => {
        expect(isValidMatchResult({ tierStatus: 'MAINTAINED' })).toBe(false);
        expect(isValidMatchResult({ deltaRR: 'not-a-number', tierStatus: 'MAINTAINED' })).toBe(false);
        expect(isValidMatchResult({ deltaRR: NaN, tierStatus: 'MAINTAINED' })).toBe(false);
    });

    it('GIVEN null/undefined body THEN invalid', () => {
        expect(isValidMatchResult(null)).toBe(false);
        expect(isValidMatchResult(undefined)).toBe(false);
        expect(isValidMatchResult({})).toBe(false);
    });
});

describe('resolveHalUrl (follow links, never rebuild routes)', () => {
    it('GIVEN an absolute cross-service href THEN used verbatim (frontend need not know the host)', () => {
        expect(resolveHalUrl('http://analytics.internal/api/v1/matches/submit'))
            .toBe('http://analytics.internal/api/v1/matches/submit');
        expect(resolveHalUrl('https://svc.gcp.example/submit'))
            .toBe('https://svc.gcp.example/submit');
    });

    it('GIVEN a service-relative href THEN prefixed with the roster service base', () => {
        const out = resolveHalUrl('/api/v1/rosters/r-101/lock');
        expect(out.endsWith('/api/v1/rosters/r-101/lock')).toBe(true);
        expect(out).not.toBe('/api/v1/rosters/r-101/lock'); // something was prefixed
    });
});

describe('Transfer captain (HATEOAS: _links.transfer_captain, PUT /rosters/{id}/captain)', () => {
    const draftRoster = () => ({
        id: 'r-101', captainId: 'p-001', mapName: 'Ascent', status: 'DRAFT',
        members: [
            { slot: 1, playerId: 'p-001', playerTag: 'ProGamer#EUW', agentKey: 'jett', roleType: 'CAPTAIN' },
            { slot: 2, playerId: 'p-002', playerTag: 'Player#002', agentKey: 'omen', roleType: 'PLAYER' }
        ],
        _links: {
            self: { href: '/api/v1/rosters/r-101', method: 'GET' },
            transfer_captain: { href: '/api/v1/rosters/r-101/captain', method: 'PUT' }
        }
    });

    const jsonResponse = (status, body) =>
        new Response(body === undefined ? null : JSON.stringify(body), {
            status, headers: { 'Content-Type': 'application/json' }
        });

    beforeEach(() => {
        document.body.innerHTML = `
            <div id="auth-box"></div>
            <div id="user-select"></div>
            <div id="roster-header"></div>
            <div id="agents-grid"></div>
            <div id="hateoas-actions"></div>
        `;
        localStorage.setItem('jwt_token', 'jwt-token-for-ProGamer#EUW');
    });

    afterEach(() => {
        vi.unstubAllGlobals();
        localStorage.clear();
    });

    it('GIVEN DRAFT roster WITH _links.transfer_captain THEN renders MAKE CAPTAIN only for non-captain members', () => {
        renderRosterUI(draftRoster());
        const buttons = document.querySelectorAll('.transfer-captain-btn');
        expect(buttons.length).toBe(1);
        expect(buttons[0].dataset.playerId).toBe('p-002');
    });

    it('GIVEN roster WITHOUT _links.transfer_captain (LOCKED) THEN renders no MAKE CAPTAIN buttons', () => {
        const locked = { ...draftRoster(), status: 'LOCKED', _links: { self: { href: '/api/v1/rosters/r-101', method: 'GET' } } };
        renderRosterUI(locked);
        expect(document.querySelectorAll('.transfer-captain-btn').length).toBe(0);
    });

    it('GIVEN 200 OK THEN sends PUT to the published link and re-fetches the roster (Re-GET)', async () => {
        const updated = draftRoster();
        updated.captainId = 'p-002';
        updated.members[0].roleType = 'PLAYER';
        updated.members[1].roleType = 'CAPTAIN';
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(jsonResponse(200))
            .mockResolvedValueOnce(jsonResponse(200, updated));
        vi.stubGlobal('fetch', fetchMock);

        const ok = await transferCaptain('p-002', draftRoster());

        expect(ok).toBe(true);
        expect(fetchMock).toHaveBeenCalledTimes(2);
        const [putUrl, putOptions] = fetchMock.mock.calls[0];
        expect(putUrl.endsWith('/api/v1/rosters/r-101/captain')).toBe(true);
        expect(putOptions.method).toBe('PUT');
        expect(JSON.parse(putOptions.body)).toEqual({ newCaptainId: 'p-002' });
        expect(putOptions.headers['X-Player-Id']).toBeDefined();
        expect(putOptions.headers['Authorization']).toBe('Bearer jwt-token-for-ProGamer#EUW');

        const [getUrl, getOptions] = fetchMock.mock.calls[1];
        expect(getUrl.endsWith('/api/v1/rosters/r-101')).toBe(true);
        expect(getOptions.method).toBeUndefined(); // plain GET

        // UI rebuilt from the fresh response: p-001 now gets the button, p-002 is captain
        const buttons = document.querySelectorAll('.transfer-captain-btn');
        expect(buttons.length).toBe(1);
        expect(buttons[0].dataset.playerId).toBe('p-001');
    });

    it.each([
        // codes/messages as RosterController / Roster aggregate return them
        [400, 'SELF_CAPTAIN_TRANSFER', 'newCaptainId must differ from the current captain ID'],
        [403, 'FORBIDDEN_NOT_CAPTAIN', 'Only roster captain (p-001) can perform this action'],
        [404, 'NOT_FOUND_MEMBER', 'New captain must be a current member of the roster'],
        // stale UI: roster was locked by another tab after this page rendered the button
        [409, 'ROSTER_NOT_IN_DRAFT', 'Cannot transfer captain when roster status is LOCKED']
    ])('GIVEN %i %s THEN shows the API error and does NOT re-fetch the roster', async (status, code, message) => {
        const fetchMock = vi.fn().mockResolvedValueOnce(jsonResponse(status, { code, message }));
        vi.stubGlobal('fetch', fetchMock);
        renderRosterUI(draftRoster());

        const ok = await transferCaptain('p-009', draftRoster());

        expect(ok).toBe(false);
        expect(fetchMock).toHaveBeenCalledTimes(1);
        const feedback = document.getElementById('roster-feedback');
        expect(feedback).not.toBeNull();
        expect(feedback.textContent).toContain(String(status));
        expect(feedback.textContent).toContain(message);
        // roster on screen is unchanged: p-002 still offered as new captain
        expect(document.querySelector('.transfer-captain-btn').dataset.playerId).toBe('p-002');
    });

    it('GIVEN roster without transfer_captain link THEN does not call the API at all', async () => {
        const fetchMock = vi.fn();
        vi.stubGlobal('fetch', fetchMock);
        const roster = { ...draftRoster(), _links: {} };

        const ok = await transferCaptain('p-002', roster);

        expect(ok).toBe(false);
        expect(fetchMock).not.toHaveBeenCalled();
    });
});
