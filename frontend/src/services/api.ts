import AsyncStorage from '@react-native-async-storage/async-storage';

import {API_BASE_URL} from '../config/constants';

// 1. Нормализуем API_BASE_URL (убираем возможный завершающий слэш)
const CLEAN_API_URL = (API_BASE_URL || '').trim().replace(/\/+$/, '');

// 2. Вычисляем базовый хост сервера (убираем /api/v1 или /api), чтобы статика /uploads/... открывалась корректно
export const SERVER_BASE_URL = CLEAN_API_URL.replace(/\/api(\/v\d+)?\/?$/, '');

/**
 * Преобразует относительный путь медиафайла (/uploads/...) в полный URL
 */
export function getFullImageUrl(path?: string | null): string | null {
  if (!path) return null;
  if (path.startsWith('http://') || path.startsWith('https://')) {
    return path;
  }
  const normalizedPath = path.startsWith('/') ? path : `/${path}`;
  return `${SERVER_BASE_URL}${normalizedPath}`;
}

/**
 * Формирование заголовков запроса
 */
async function getHeaders(): Promise<Record<string, string>> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  };
  try {
    const token = await AsyncStorage.getItem('token');
    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }
  } catch (e) {
    console.warn('[API] Failed to get token from AsyncStorage', e);
  }
  return headers;
}

/**
 * Базовая функция выполнения запросов с безопасной обработкой ошибок
 */
async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = await getHeaders();

  // Аккуратная склейка URL без двойных слэшей
  const cleanPath = path.startsWith('/') ? path : `/${path}`;
  const fullUrl = `${CLEAN_API_URL}${cleanPath}`;

  let res: Response;
  try {
    res = await fetch(fullUrl, {
      ...options,
      headers: {...headers, ...(options.headers as Record<string, string>)},
    });
  } catch (networkError: any) {
    console.error(`[API Network Error] URL: ${fullUrl}`, networkError);
    throw new Error(
      `Ошибка сети при обращении к ${fullUrl}: ${networkError?.message || 'Сервер недоступен'}`,
    );
  }

  // Если сервер вернул 204 No Content
  if (res.status === 204) {
    return {} as T;
  }

  // Безопасное чтение ответа (может быть JSON, а может быть HTML/Text)
  const contentType = res.headers.get('content-type') || '';
  let data: any;

  if (contentType.includes('application/json')) {
    try {
      data = await res.json();
    } catch {
      data = await res.text();
    }
  } else {
    data = await res.text();
  }

  // Обработка ошибок бэкенда (Spring Boot format: message, error, errors)
  if (!res.ok) {
    let errorMessage = `HTTP ${res.status}`;

    if (typeof data === 'object' && data !== null) {
      if (Array.isArray(data.errors) && data.errors.length > 0) {
        errorMessage = data.errors.map((e: any) => e.defaultMessage || e).join(', ');
      } else {
        errorMessage = data.message || data.error || errorMessage;
      }
    } else if (typeof data === 'string' && data.trim().length > 0) {
      errorMessage = data.length > 200 ? `HTTP ${res.status} Error` : data;
    }

    throw new Error(errorMessage);
  }

  return data as T;
}

// ==========================================
// ===== 1. Аутентификация (Auth) =====
// ==========================================

export interface AuthResponse {
  token: string;
  id: number;
  phone: string;
  firstName?: string;
  lastName?: string;
  email?: string;
}

export function login(phone: string, password: string) {
  return request<AuthResponse>('/clients/login', {
    method: 'POST',
    body: JSON.stringify({phone, password}),
  });
}

export function register(data: {
  phone: string;
  password: string;
  firstName?: string;
  lastName?: string;
  email?: string;
}) {
  return request<AuthResponse>('/clients', {
    method: 'POST',
    body: JSON.stringify(data),
  });
}

export function updateProfile(data: {
  firstName?: string;
  lastName?: string;
  middleName?: string;
  email?: string;
}) {
  return request<AuthResponse>('/clients/profile', {
    method: 'PUT',
    body: JSON.stringify(data),
  });
}

// ==========================================
// ===== 2. Профиль клиента =====
// ==========================================

export interface ClientProfile {
  id: number;
  phone: string;
  firstName?: string;
  lastName?: string;
  middleName?: string;
  email?: string;
}

export function getMe() {
  return request<ClientProfile>('/clients/me');
}

// ==========================================
// ===== 3. Медиа / Фотографии =====
// ==========================================

export interface MediaItem {
  id?: number;
  fileUrl: string;
}

// ==========================================
// ===== 4. Склады и Адреса =====
// ==========================================

export interface Address {
  id: number;
  city: string;
  street: string;
  block: string | null;
  stroenie: string | null;
  media?: MediaItem[];
}

export interface StorageUnit {
  id: number;
  address: Address;
  number: string;
  area: number;
  isPublished: boolean;
  media?: MediaItem[];
}

export function getAvailableUnits() {
  return request<StorageUnit[]>('/storage/available');
}

export function getStorageUnit(id: number) {
  return request<StorageUnit>(`/storage/units/${id}`);
}

// ==========================================
// ===== 5. Заявки / Бронирования =====
// ==========================================

export interface CreateRentalRequestPayload {
  unitId: number;
  months: number;
  paymentType: 'UPFRONT' | 'MONTHLY';
}

export function createBookingRequest(payload: CreateRentalRequestPayload) {
  return request<{id: number}>('/storage/requests', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export interface MyRequest {
  id: number;
  statusCode: string | null;
  statusName: string | null;
  createdAt: string;
  unitId: number | null;
  unitNumber: string | null;
  unitArea: number | null;
  addressCity: string | null;
  addressStreet: string | null;
  addressBlock: string | null;
  addressStroenie: string | null;
  unitMedia?: MediaItem[];
  addressMedia?: MediaItem[];
  imageUrl?: string;
  totalAmount?: string | null;
  months?: number | null;
}

export function getMyRequests() {
  return request<MyRequest[]>('/storage/my-requests');
}
