import axios, { type AxiosError, type AxiosRequestConfig } from 'axios';
import {ROUTES} from "@/data/routes.ts";

// Custom event name for when authentication tokens change, allowing components to listen for updates to authentication state
export const AUTH_TOKENS_CHANGED_EVENT = "authTokensChanged";

const ACCESS_TOKEN_KEY = 'clubmanager.accessToken';
const REFRESH_TOKEN_KEY = 'clubmanager.refreshToken';
const API_BASE_URL = getEnvBaseUrl();
const JWT_SKEW_SECONDS = 15;
const UNAUTHORIZED_STATUS = 401;

export interface AuthTokens {
    accessToken: string;
    refreshToken: string;
}

type RetryableRequest = AxiosRequestConfig & { _retry?: boolean };

function getEnvBaseUrl(): string | undefined {
    try {
        return import.meta.env?.VITE_API_BASE_URL;
    } catch {
        return undefined;
    }
}

function isTokenExpired(token: string): boolean {
    try {
        const { exp } = decodeToken(token) as { exp?: number };

        if (typeof exp !== 'number'){
            return true;
        }

        const nowSeconds = Math.floor(Date.now() / 1000);
        return exp <= nowSeconds + JWT_SKEW_SECONDS;
    } catch {
        return true;
    }
}

function decodeToken(token: string): Record<string, unknown> | null {
    try {
        const payload = token.split('.')[1];
        const base64 = payload.replaceAll('-', '+').replaceAll('_', '/');
        return JSON.parse(atob(base64)) as Record<string, unknown>;
    } catch {
        return null;
    }
}


// --- Token Management ---
export const tokenStorage = {
    get accessToken() { return localStorage.getItem(ACCESS_TOKEN_KEY); },
    get refreshToken() { return localStorage.getItem(REFRESH_TOKEN_KEY); },

    set(tokens: AuthTokens) {
        localStorage.setItem(ACCESS_TOKEN_KEY, tokens.accessToken);
        localStorage.setItem(REFRESH_TOKEN_KEY, tokens.refreshToken);
        if (globalThis.window !== undefined) {
            globalThis.window.dispatchEvent(new Event(AUTH_TOKENS_CHANGED_EVENT));
        }
    },

    clear() {
        localStorage.removeItem(ACCESS_TOKEN_KEY);
        localStorage.removeItem(REFRESH_TOKEN_KEY);
        if (globalThis.window !== undefined) {
            globalThis.window.dispatchEvent(new Event(AUTH_TOKENS_CHANGED_EVENT));
        }
    },
};

export const setAuthTokens = (tokens: AuthTokens) => tokenStorage.set(tokens);
export const getAccessToken = () => tokenStorage.accessToken;
export const getRefreshToken = () => tokenStorage.refreshToken;
export const clearAuthTokens = () => tokenStorage.clear();
export const isAccessTokenExpired = isTokenExpired;

export interface CurrentUser {
    userFullName?: string;
    sub?: string;
    [key: string]: unknown;
}

export const getCurrentUser = (): CurrentUser | null => {
    const token = tokenStorage.accessToken;
    if (!token) {
        return null;
    }

    const decoded = decodeToken(token);
    if (!decoded){
        return null;
    }

    return decoded as CurrentUser;
};

// ─── Token Refresh ────────────────────────────────────────────────────────────
export async function refreshAuthTokens(): Promise<boolean> {
    const refreshToken = tokenStorage.refreshToken;
    if (!refreshToken){
        return false;
    }

    try {
        const { data } = await axios.post<AuthTokens>(
            '/refresh/',
            { refreshToken },
            { baseURL: API_BASE_URL, timeout: 10_000 }
        );

        if (!data.accessToken || !data.refreshToken){
            return false;
        }

        tokenStorage.set(data);
        return true;
    } catch {
        return false;
    }
}

// ─── Axios Instance ───────────────────────────────────────────────────────────
// --- Configuration ---
const axiosInstance = axios.create({
    baseURL: API_BASE_URL,
    timeout: 10_000,
});

// Attach access token to every outgoing request
axiosInstance.interceptors.request.use((config) => {
    const token = tokenStorage.accessToken;
    const isRefreshRequest = config.url?.includes('/refresh/');
    if (token && !isRefreshRequest) {
        config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
});

// Handle 401s: attempt token refresh once, then redirect to login
axiosInstance.interceptors.response.use(
    (response) => response,
    async (error: AxiosError) => {
        const originalRequest = error.config as RetryableRequest | undefined;
        const isUnauthorized = error.response?.status === UNAUTHORIZED_STATUS;
        const isLoginRequest = originalRequest?.url?.includes(ROUTES.LOGIN);
        const isPasswordResetRequest = originalRequest?.url?.includes(ROUTES.RESET_PASSWORD);
        const isRetry = originalRequest?._retry;

        if (!isUnauthorized || isLoginRequest || isRetry || !originalRequest || isPasswordResetRequest) {
            throw error;
        }

        originalRequest._retry = true;

        const refreshed = await refreshAuthTokens();
        if (refreshed) {
            originalRequest.headers = {
                ...originalRequest.headers,
                Authorization: `Bearer ${tokenStorage.accessToken}`,
            };
            return axiosInstance(originalRequest);
        }

        tokenStorage.clear();
        if (location.pathname !== ROUTES.LOGIN){
            location.href = ROUTES.LOGIN;
        }

        throw error;
    }
);

// This is what orval calls, must match the `name` in orval.config.ts!!!
export const customAxios = <T>(url: string, options?: RequestInit): Promise<T> => {
    return axiosInstance.request<T>({
        url,
        method: options?.method,
        headers: options?.headers as Record<string, string> | undefined,
        data: options?.body,
        signal: options?.signal ?? undefined,
    }).then((res) => res.data);
};

export default axiosInstance;
