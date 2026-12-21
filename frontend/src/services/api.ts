import AsyncStorage from '@react-native-async-storage/async-storage';

import {API_BASE_URL} from '../config/constants';

// Вычисляем базовый хост сервера (убираем префикс /api/v1), чтобы статика /uploads/... открывалась корректно
export const SERVER_BASE_URL = API_BASE_URL.replace(/\/api(\/v\d+)?\/?$/, '');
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

async function getHeaders(): Promise<Record<string, string>> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
  };
  const token = await AsyncStorage.getItem('token');
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  return headers;
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = await getHeaders();
  const res = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers: {...headers, ...(options.headers as Record<string, string>)},
  });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data.error ?? `HTTP ${res.status}`);
  }
  return data as T;
}

// ===== Auth =====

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

// ===== Профиль =====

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

// ===== Медиа =====

export interface MediaItem {
  id?: number;
  fileUrl: string;
}

// ===== Склад и Адреса =====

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

// ===== Заявки / Бронирования =====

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

export function getStorageUnit(id: number) {
  return request<StorageUnit>(`/storage/units/${id}`);
}
